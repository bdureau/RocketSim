package fr.rocketsim.core.control;

import fr.rocketsim.core.actuator.ControlMode;
import fr.rocketsim.core.env.Atmosphere;
import fr.rocketsim.core.math.Matrix;
import fr.rocketsim.core.motor.Motor;
import fr.rocketsim.core.sim.SimulationConfig;
import fr.rocketsim.core.sim.Vehicle;

import java.util.ArrayList;
import java.util.List;

/**
 * Synthèse automatique de l'asservissement avec séquencement de gains.
 * <ol>
 *   <li>Trajectoire nominale verticale (1-DDL, RK4) : v(t), z(t), q(t), Mach(t).</li>
 *   <li>À chaque point : linéarisation θ̈ = aθ + cθ̇ + bδ (a &gt; 0 = pendule inversé,
 *       CP devant le CG), b = F·L_tvc/I_yy (TVC) et/ou 2·q·A·C_δ·L_fin/I_yy (gouvernes).</li>
 *   <li>Synthèse LQR sur l'état [∫θ, θ, θ̇] (ou placement de pôles) → K = [Ki, Kp, Kd].</li>
 *   <li>Vérification avec latence (Padé 2) + servo du 1er ordre ; si les marges sont
 *       insuffisantes, la pondération de commande R est augmentée (gains plus doux).</li>
 *   <li>Roulis : LQR sur [φ, φ̇] si des gouvernes sont disponibles ; sinon avertissement.</li>
 * </ol>
 */
public final class AutoTuner {
    private final Vehicle vehicle;
    private final TunerConfig cfg;
    private final SimulationConfig sim;
    private final Atmosphere atm;

    public AutoTuner(Vehicle vehicle, TunerConfig cfg, SimulationConfig sim) {
        this.vehicle = vehicle;
        this.cfg = cfg;
        this.sim = sim;
        this.atm = new Atmosphere(sim.siteAltitude, sim.temperatureOffsetK);
    }

    /** Résultat de la synthèse. */
    public record Result(GainSchedule schedule, List<String> warnings, double burnoutTime,
                         double lastControllableTime, double nominalApogee, double nominalApogeeTime,
                         double[] nomT, double[] nomZ, double[] nomV) { }

    public Result tune() {
        List<String> warnings = new ArrayList<>();
        Motor motor = vehicle.getMotor();
        ControlMode mode = vehicle.getMode();
        double tb = motor.getBurnTime();

        // ---------------- 1. trajectoire nominale verticale
        List<double[]> nominal = nominalTrajectory();
        double apogee = 0, tApogee = 0;
        for (double[] p : nominal) if (p[1] > apogee) { apogee = p[1]; tApogee = p[0]; }

        // ---------------- 2-4. points de séquencement
        List<GainPoint> points = new ArrayList<>();
        double ctrlDelay = 0.5 / sim.controlRateHz;
        double nextSample = 0;
        GainPoint lastGood = null;
        double rollAngle = 0, rollRate = 0, prevT = 0;
        for (double[] p : nominal) {
            double t = p[0];
            // intégration grossière de la dérive de roulis (TVC seul) le long de la trajectoire nominale
            Vehicle.OperatingPoint op0 = vehicle.linearize(t, p[2], p[1], atm);
            double dtr = t - prevT;
            prevT = t;
            double mRoll = op0.dynPressure() * vehicle.getAeroModel().getRefArea()
                    * vehicle.getAeroModel().getRefDiameter() * vehicle.getRollAsymmetryCl0()
                    + op0.thrust() * vehicle.getMotorRollArm()
                    + op0.dynPressure() * vehicle.getAeroModel().getRefArea()
                    * vehicle.getAeroModel().rollForcingFromCant(op0.mach());
            rollRate += (mRoll / op0.mass().ixx() + op0.cRoll() * rollRate) * dtr;
            rollAngle += rollRate * dtr;
            if (t + 1e-9 < nextSample) continue;
            nextSample += cfg.sampleInterval;
            if (t > tApogee + 0.01) break;
            GainPoint gp = tunePoint(op0, mode, ctrlDelay, lastGood);
            points.add(gp);
            if (gp.controllable()) lastGood = gp;
            if (Math.abs(t - tb) < cfg.sampleInterval / 2 && mode == ControlMode.TVC) {
                warnings.add(String.format("TVC seul : au burnout (t = %.2f s), dérive de roulis estimée %.0f° " +
                        "(vitesse %.0f°/s) due aux asymétries ; le roulis n'est pas contrôlable avec un seul moteur " +
                        "à cardan. Ajoutez des micro-ailerons, des propulseurs de roulis (gaz froid) ou passez en mode hybride.",
                        t, Math.toDegrees(rollAngle), Math.toDegrees(rollRate)));
            }
        }
        // Point exactement au burnout (discontinuité de b)
        GainSchedule sched = new GainSchedule(points);
        sched.setIndex(sim.scheduleByVelocity ? GainSchedule.Index.VELOCITY : GainSchedule.Index.TIME);

        // ---------------- diagnostics
        double lastCtrl = sched.lastControllableTime();
        if (mode == ControlMode.TVC) {
            warnings.add(String.format("Après l'extinction moteur (t = %.2f s) le TVC n'a plus d'autorité : " +
                    "une fusée sans ailerons (CP devant le CG) va diverger en phase balistique.", tb));
        }
        if (mode == ControlMode.NONE)
            warnings.add("Mode passif : aucun gain calculé, la simulation montre le comportement naturel.");
        boolean anyUnstable = points.stream().anyMatch(g -> g.controllable() && !g.closedLoopStable());
        if (anyUnstable)
            warnings.add("Certains points restent instables en boucle fermée avec la latence configurée : " +
                    "réduisez la latence, augmentez la fréquence de boucle ou le débattement.");
        double minSm = points.stream().mapToDouble(GainPoint::staticMarginCal).min().orElse(0);
        if (minSm < 0)
            warnings.add(String.format("Marge statique minimale %.2f calibres : fusée aérodynamiquement instable " +
                    "(le contrôle actif est indispensable).", minSm));
        for (GainPoint g : points) {
            if (g.controllable() && g.a() > 0 && g.b() * Math.toRadians(maxDeflection(mode, g.thrust() > 0)) < 2 * g.a() * Math.toRadians(5)) {
                warnings.add(String.format("Autorité faible à t = %.2f s (q = %.0f Pa) : le débattement maximal ne " +
                        "compense que %.1f° d'incidence.", g.t(), g.dynPressure(),
                        Math.toDegrees(g.b() * Math.toRadians(maxDeflection(mode, g.thrust() > 0)) / g.a())));
                break;
            }
        }
        double[] nt = new double[nominal.size()], nz = new double[nominal.size()], nv = new double[nominal.size()];
        for (int i = 0; i < nominal.size(); i++) {
            nt[i] = nominal.get(i)[0];
            nz[i] = nominal.get(i)[1];
            nv[i] = nominal.get(i)[2];
        }
        return new Result(sched, warnings, tb, lastCtrl, apogee, tApogee, nt, nz, nv);
    }

    private double maxDeflection(ControlMode mode, boolean thrusting) {
        if (mode == ControlMode.TVC || (mode == ControlMode.HYBRID && thrusting)) return vehicle.getTvc().maxDeflectionDeg;
        return vehicle.getFins().maxDeflectionDeg;
    }

    private GainPoint tunePoint(Vehicle.OperatingPoint op, ControlMode mode, double ctrlDelay, GainPoint prev) {
        boolean thrusting = op.thrust() > 0.05 * vehicle.getMotor().getAverageThrust();
        double b;
        double latency, servoT, umaxDeg;
        if (mode == ControlMode.TVC) {
            b = op.bTvc();
            latency = vehicle.getTvc().latencyS;
            servoT = vehicle.getTvc().servoTimeConstantS;
            umaxDeg = vehicle.getTvc().maxDeflectionDeg;
        } else if (mode == ControlMode.FINS) {
            b = op.bFin();
            latency = vehicle.getFins().latencyS;
            servoT = vehicle.getFins().servoTimeConstantS;
            umaxDeg = vehicle.getFins().maxDeflectionDeg;
        } else if (mode == ControlMode.HYBRID) {
            b = op.bTvc() + op.bFin();
            boolean tvcDominant = op.bTvc() >= op.bFin();
            latency = tvcDominant ? vehicle.getTvc().latencyS : vehicle.getFins().latencyS;
            servoT = tvcDominant ? vehicle.getTvc().servoTimeConstantS : vehicle.getFins().servoTimeConstantS;
            umaxDeg = tvcDominant ? vehicle.getTvc().maxDeflectionDeg : vehicle.getFins().maxDeflectionDeg;
        } else {
            b = 0;
            latency = 0;
            servoT = 0;
            umaxDeg = 1;
        }
        double tau = latency + ctrlDelay;
        double a = op.a(), c = op.c();
        boolean hasAuthority = mode != ControlMode.NONE && b >= cfg.minAuthority;
        boolean controllable = hasAuthority
                && b * Math.toRadians(umaxDeg) >= Math.max(a, 0) * Math.toRadians(cfg.minHoldAngleDeg);

        double kp = 0, ki = 0, kd = 0, wn = 0, zeta = 0;
        LoopAnalysis la = null;
        String note;
        if (!hasAuthority) {
            note = mode == ControlMode.NONE ? "passif"
                    : !thrusting && mode == ControlMode.TVC ? "TVC sans poussée" : "autorité insuffisante";
        } else {
            double[] best = cfg.method == TunerConfig.Method.LQR
                    ? lqrIterate(a, b, c, tau, servoT, umaxDeg) : polePlacementIterate(a, b, c, tau, servoT);
            kp = best[0];
            ki = best[1];
            kd = best[2];
            la = LoopAnalysis.analyze(a, b, c, kp, ki, kd, tau, servoT);
            // Pulsation / amortissement dominants de la boucle idéale : s³ + (bKd - c)s² + (bKp - a)s + bKi
            double a1 = b * kd - c, a2 = b * kp - a;
            wn = Math.sqrt(Math.max(a2, 0));
            zeta = wn > 0 ? a1 / (2 * wn) : 0;
            note = la.stable ? (la.phaseMarginDeg >= cfg.targetPhaseMarginDeg ? "OK" : "marge de phase faible")
                    : "instable (latence)";
            // Gains "au mieux" conservés : le régulateur continue d'agir mais la tenue n'est pas garantie
            if (!controllable) note = "autorité limitée (" + note + ")";
        }

        // ---------------- roulis
        double kpr = 0, kdr = 0;
        boolean rollCtrl = mode.hasFins() && op.bRoll() >= cfg.minAuthority;
        if (rollCtrl) {
            double umax = Math.toRadians(vehicle.getFins().maxDeflectionDeg) * cfg.actuatorUsage;
            Matrix A = new Matrix(new double[][]{{0, 1}, {0, op.cRoll()}});
            Matrix B = Matrix.column(0, op.bRoll());
            Matrix Q = Matrix.diag(1 / sq(Math.toRadians(cfg.rollMaxAngleDeg)), 1 / sq(Math.toRadians(cfg.rollMaxRateDegS)));
            Matrix R = Matrix.diag(1 / (umax * umax));
            try {
                double rScale = 1;
                for (int it = 0; it < cfg.maxIterations; it++) {
                    Matrix K = LqrSolver.gain(A, B, Q, R.scale(rScale));
                    kpr = K.get(0, 0);
                    kdr = K.get(0, 1);
                    LoopAnalysis lr = LoopAnalysis.analyze(0, op.bRoll(), op.cRoll(), kpr, 0, kdr,
                            vehicle.getFins().latencyS + ctrlDelay, vehicle.getFins().servoTimeConstantS);
                    if (lr.stable && (Double.isNaN(lr.phaseMarginDeg) || lr.phaseMarginDeg >= cfg.targetPhaseMarginDeg)) break;
                    rScale *= 2;
                }
            } catch (ArithmeticException e) {
                kpr = 0;
                kdr = 0;
                rollCtrl = false;
            }
        }

        return new GainPoint(op.t(), op.velocity(), op.altitude(), op.mach(), op.dynPressure(), op.thrust(),
                op.mass().mass(), op.mass().iyy(), op.mass().ixx(), op.mass().cgX(), op.cpX(), op.staticMarginCal(),
                a, c, b, op.bRoll(), kp, ki, kd, kpr, kdr, wn, zeta,
                la == null ? Double.NaN : la.phaseMarginDeg, la == null ? Double.NaN : la.gainMarginDb,
                la == null ? 0 : la.delayMarginS * 1000, controllable, rollCtrl, la != null && la.stable, note);
    }

    /**
     * LQR sur [∫θ, θ, θ̇]. La pondération de commande R est balayée sur 6 décades
     * autour de la règle de Bryson : pour un système instable avec retard il existe
     * une bande de gains admissible (trop faible : la fusée diverge ; trop fort :
     * la latence déstabilise). On retient le réglage qui atteint les marges visées
     * en restant le plus proche de Bryson, sinon celui qui maximise la marge de phase.
     */
    private double[] lqrIterate(double a, double b, double c, double tau, double servoT, double umaxDeg) {
        Matrix A = new Matrix(new double[][]{{0, 1, 0}, {0, 0, 1}, {0, a, c}});
        Matrix B = Matrix.column(0, 0, b);
        Matrix Q = Matrix.diag(1 / sq(Math.toRadians(cfg.maxIntegralDegS)), 1 / sq(Math.toRadians(cfg.maxAngleDeg)),
                1 / sq(Math.toRadians(cfg.maxRateDegS)));
        double umax = Math.toRadians(umaxDeg) * cfg.actuatorUsage;
        double r0 = 1 / (umax * umax);
        double[] best = null, bestOk = null;
        double bestScore = Double.NEGATIVE_INFINITY, bestOkDist = Double.MAX_VALUE;
        int n = Math.max(cfg.maxIterations, 10);
        for (int it = 0; it <= n; it++) {
            double logS = -3 + 6.0 * it / n;           // rScale de 1e-3 à 1e3
            double rScale = Math.pow(10, logS);
            double[] k;
            try {
                Matrix K = LqrSolver.gain(A, B, Q, Matrix.diag(r0 * rScale));
                k = new double[]{K.get(0, 1), K.get(0, 0), K.get(0, 2)};
            } catch (ArithmeticException e) {
                continue;
            }
            LoopAnalysis la = LoopAnalysis.analyze(a, b, c, k[0], k[1], k[2], tau, servoT);
            double pm = Double.isNaN(la.phaseMarginDeg) ? 0 : la.phaseMarginDeg;
            double score = (la.stable ? 1000 : 0) + pm + Math.min(la.gainMarginDb, cfg.targetGainMarginDb);
            if (score > bestScore) { bestScore = score; best = k; }
            boolean ok = la.stable && pm >= cfg.targetPhaseMarginDeg && la.gainMarginDb >= cfg.targetGainMarginDb;
            if (ok && Math.abs(logS) < bestOkDist) { bestOkDist = Math.abs(logS); bestOk = k; }
        }
        if (bestOk != null) return bestOk;
        return best != null ? best : polePlacementIterate(a, b, c, tau, servoT);
    }

    /** Placement de pôles analytique : balayage de la pulsation de boucle fermée. */
    private double[] polePlacementIterate(double a, double b, double c, double tau, double servoT) {
        double wMin = 0.8 * Math.sqrt(Math.max(a, 0)) + 0.5;
        double wMax = Math.max(wMin * 1.5, 1 / (1.5 * (tau + servoT + 1e-3)));
        double wNominal = Math.min(Math.max(2.5 * Math.sqrt(Math.max(a, 0)), 6), wMax);
        double[] best = null, bestOk = null;
        double bestScore = Double.NEGATIVE_INFINITY, bestOkDist = Double.MAX_VALUE;
        int n = Math.max(cfg.maxIterations, 10);
        for (int it = 0; it <= n; it++) {
            double w = wMin * Math.pow(wMax / wMin, (double) it / n);
            double z = cfg.damping, p = w * cfg.poleRatio;
            double kd = (2 * z * w + p + c) / b;
            double kp = (w * w + 2 * z * w * p + a) / b;
            double ki = w * w * p / b;
            double[] k = {kp, ki, kd};
            LoopAnalysis la = LoopAnalysis.analyze(a, b, c, kp, ki, kd, tau, servoT);
            double pm = Double.isNaN(la.phaseMarginDeg) ? 0 : la.phaseMarginDeg;
            double score = (la.stable ? 1000 : 0) + pm + Math.min(la.gainMarginDb, cfg.targetGainMarginDb);
            if (score > bestScore) { bestScore = score; best = k; }
            boolean ok = la.stable && pm >= cfg.targetPhaseMarginDeg && la.gainMarginDb >= cfg.targetGainMarginDb;
            double dist = Math.abs(Math.log(w / wNominal));
            if (ok && dist < bestOkDist) { bestOkDist = dist; bestOk = k; }
        }
        return bestOk != null ? bestOk : best;
    }

    /** Trajectoire verticale nominale {t, z, v} (RK4, pas 5 ms) jusqu'à l'apogée. */
    private List<double[]> nominalTrajectory() {
        Motor motor = vehicle.getMotor();
        double dt = 0.005;
        double t = 0, z = 0, v = 0;
        List<double[]> out = new ArrayList<>();
        boolean liftoff = false;
        while (t < sim.maxTime) {
            out.add(new double[]{t, z, v});
            double[] k1 = deriv(t, z, v, motor, liftoff);
            double[] k2 = deriv(t + dt / 2, z + dt / 2 * k1[0], v + dt / 2 * k1[1], motor, liftoff);
            double[] k3 = deriv(t + dt / 2, z + dt / 2 * k2[0], v + dt / 2 * k2[1], motor, liftoff);
            double[] k4 = deriv(t + dt, z + dt * k3[0], v + dt * k3[1], motor, liftoff);
            z += dt / 6 * (k1[0] + 2 * k2[0] + 2 * k3[0] + k4[0]);
            v += dt / 6 * (k1[1] + 2 * k2[1] + 2 * k3[1] + k4[1]);
            t += dt;
            if (!liftoff && v > 0) liftoff = true;
            if (!liftoff) { v = 0; z = 0; }
            if (liftoff && v <= 0 && t > motor.getBurnTime()) { out.add(new double[]{t, z, 0}); break; }
        }
        return out;
    }

    private double[] deriv(double t, double z, double v, Motor motor, boolean liftoff) {
        Atmosphere.State s = atm.at(z);
        double m = vehicle.getMassModel().at(t).mass();
        double mach = Math.abs(v) / s.speedOfSound();
        double F = motor.thrust(t);
        double cd = vehicle.getAeroModel().dragCoefficient(mach, Math.abs(v), s.kinematicViscosity(), F > 0,
                motor.getDiameter() / 2);
        double drag = 0.5 * s.density() * v * Math.abs(v) * vehicle.getAeroModel().getRefArea() * cd;
        double acc = (F - drag) / m - atm.gravity(z);
        if (!liftoff && acc < 0) acc = 0;
        return new double[]{v, acc};
    }

    private static double sq(double x) { return x * x; }
}
