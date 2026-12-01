package fr.rocketsim.core.sim;

import fr.rocketsim.core.aero.AeroModel;
import fr.rocketsim.core.control.GainPoint;
import fr.rocketsim.core.control.GainSchedule;
import fr.rocketsim.core.env.Atmosphere;
import fr.rocketsim.core.env.WindModel;
import fr.rocketsim.core.mass.MassModel;
import fr.rocketsim.core.mass.MassProperties;
import fr.rocketsim.core.math.Quaternion;
import fr.rocketsim.core.math.Vec3;
import fr.rocketsim.core.motor.Motor;

import java.util.ArrayList;
import java.util.List;

/**
 * Simulateur 6 degrés de liberté à pas fixe (RK4).
 * <p>
 * État : position et vitesse (repère inertiel ENU), quaternion d'attitude
 * corps→inertiel, vitesse angulaire corps. Forces : poussée vectorisée
 * (pivot de cardan), portance normale au CP(α, M), traînée axiale, gouvernes
 * actives, gravité. Moments : aérodynamique, TVC, gouvernes, amortissements
 * (aérodynamique linéaire, écoulement transverse, jet), roulis parasite.
 * Les commandes d'actionneurs sont maintenues constantes pendant un pas.
 */
public final class SixDofSimulator {
    private final Vehicle vehicle;
    private final GainSchedule schedule;
    private final SimulationConfig cfg;
    private final List<TelemetryListener> listeners = new ArrayList<>();
    private volatile boolean cancelled;

    // Références rapides
    private final MassModel massModel;
    private final AeroModel aero;
    private final Motor motor;
    private final Atmosphere atm;
    private final WindModel wind;
    private final Vec3 railDir;
    private final Quaternion q0;

    // État de la phase de rampe
    private boolean onRail = true;
    private Vec3 railOrigin = Vec3.ZERO;

    public SixDofSimulator(Vehicle vehicle, GainSchedule schedule, SimulationConfig cfg) {
        this.vehicle = vehicle;
        this.schedule = schedule;
        this.cfg = cfg;
        this.massModel = vehicle.getMassModel();
        this.aero = vehicle.getAeroModel();
        this.motor = vehicle.getMotor();
        this.atm = new Atmosphere(cfg.siteAltitude, cfg.temperatureOffsetK);
        this.wind = new WindModel(cfg.windSpeed, cfg.windFromDeg, cfg.windProfile, cfg.turbulenceSigma,
                cfg.gustAmplitude, cfg.gustStart, cfg.gustDuration, cfg.randomSeed);
        double tilt = Math.toRadians(cfg.railAngleDeg), az = Math.toRadians(cfg.railAzimuthDeg);
        this.railDir = new Vec3(Math.sin(tilt) * Math.sin(az), Math.sin(tilt) * Math.cos(az), Math.cos(tilt));
        // Attitude initiale : axe corps x aligné sur la rampe
        this.q0 = Quaternion.fromTwoVectors(Vec3.X, railDir);
    }

    public void addListener(TelemetryListener l) { listeners.add(l); }
    public void cancel() { cancelled = true; }

    /** Diagnostic des forces au début d'un pas (pour la télémétrie). */
    private static final class Diag {
        Vec3 accel = Vec3.ZERO, thrustB = Vec3.ZERO, normalB = Vec3.ZERO, vAirB = Vec3.ZERO, wind = Vec3.ZERO;
        double airspeed, mach, q, alpha, thrust, cd, cpX;
        MassProperties mp;
    }

    // Indices du vecteur d'état
    private static final int PX = 0, VX = 3, QW = 6, WX = 10, N = 13;

    public SimulationResult run() {
        SimulationResult res = new SimulationResult();
        double dt = cfg.dt;
        double[] y = new double[N];
        y[QW] = q0.w;
        y[QW + 1] = q0.x;
        y[QW + 2] = q0.y;
        y[QW + 3] = q0.z;

        FlightComputer fc = new FlightComputer(vehicle, schedule, cfg, q0);
        int ctrlEvery = Math.max(1, (int) Math.round(1.0 / (cfg.controlRateHz * dt)));
        int telemEvery = Math.max(1, (int) Math.round(1.0 / (cfg.telemetryRateHz * dt)));

        emitEvent(res, new FlightEvent(FlightEvent.Type.IGNITION, 0, 0, 0, motor.getDisplayName()));
        boolean liftoff = false, railExit = false, burnout = false, apogee = false, instab = false;
        double maxQSeen = 0, maxQTime = 0, maxQAlt = 0, maxQSpeed = 0;
        long saturatedSteps = 0, poweredSteps = 0;
        double prevVz = 0;
        double t = 0;
        long step = 0;
        Diag d = new Diag();

        while (t < cfg.maxTime && !cancelled) {
            Quaternion q = quat(y);
            Vec3 omega = new Vec3(y[WX], y[WX + 1], y[WX + 2]);
            Vec3 pos = new Vec3(y[PX], y[PX + 1], y[PX + 2]);
            Vec3 vel = new Vec3(y[VX], y[VX + 1], y[VX + 2]);

            // ---- boucle de contrôle (fréquence de l'ordinateur de bord)
            if (step % ctrlEvery == 0) {
                boolean enable = !cfg.controlOnlyAfterRail || railExit;
                fc.controlTick(t, q, omega, d.airspeed, enable && liftoff, ctrlEvery * dt);
            }
            fc.servoStep(dt);
            wind.step(t, pos.z, d.airspeed);

            // ---- diagnostic + télémétrie
            d = evaluate(t, y, fc, null);
            if (step % telemEvery == 0) {
                TelemetryFrame f = frame(t, y, d, fc, phase(liftoff, railExit, burnout, apogee));
                res.frames.add(f);
                for (TelemetryListener l : listeners) l.onFrame(f);
            }

            // ---- intégration RK4
            double[] k1 = deriv(t, y, fc);
            double[] k2 = deriv(t + dt / 2, axpy(y, k1, dt / 2), fc);
            double[] k3 = deriv(t + dt / 2, axpy(y, k2, dt / 2), fc);
            double[] k4 = deriv(t + dt, axpy(y, k3, dt), fc);
            for (int i = 0; i < N; i++) y[i] += dt / 6 * (k1[i] + 2 * k2[i] + 2 * k3[i] + k4[i]);
            normalizeQuat(y);
            t += dt;
            step++;

            pos = new Vec3(y[PX], y[PX + 1], y[PX + 2]);
            vel = new Vec3(y[VX], y[VX + 1], y[VX + 2]);
            double speed = vel.norm();
            if (!isFinite(y)) {
                res.warnings.add("Divergence numérique à t = " + String.format("%.3f", t) + " s");
                break;
            }

            // ---- événements
            if (!liftoff && speed > 1e-4) {
                liftoff = true;
                emitEvent(res, new FlightEvent(FlightEvent.Type.LIFTOFF, t, pos.z, speed, null));
            }
            if (onRail && liftoff && pos.sub(railOrigin).dot(railDir) >= cfg.railLength) {
                onRail = false;
                railExit = true;
                res.railExitSpeed = speed;
                // Perturbation de "tip-off" à la sortie de rampe
                y[WX + 1] += Math.toRadians(cfg.tipOffRateDegS);
                emitEvent(res, new FlightEvent(FlightEvent.Type.RAIL_EXIT, t, pos.z, speed, null));
                if (speed < 12)
                    res.warnings.add(String.format("Vitesse de sortie de rampe faible (%.1f m/s) : typique d'un " +
                            "moteur Long Burn, le contrôle actif est alors indispensable.", speed));
            }
            if (!burnout && t >= motor.getBurnTime()) {
                burnout = true;
                res.burnoutTime = t;
                res.burnoutAltitude = pos.z;
                res.burnoutSpeed = speed;
                emitEvent(res, new FlightEvent(FlightEvent.Type.BURNOUT, t, pos.z, speed, null));
            }
            if (d.q > maxQSeen) { maxQSeen = d.q; maxQTime = t; maxQAlt = pos.z; maxQSpeed = speed; }
            res.maxSpeed = Math.max(res.maxSpeed, speed);
            res.maxMach = Math.max(res.maxMach, d.mach);
            res.maxAcceleration = Math.max(res.maxAcceleration, d.accel.norm());
            if (pos.z > res.apogee) { res.apogee = pos.z; res.apogeeTime = t; }

            double tilt = Math.toDegrees(Math.acos(clamp(q.rotate(Vec3.X).dot(Vec3.Z))));
            if (!burnout && railExit) {
                res.maxTiltPoweredDeg = Math.max(res.maxTiltPoweredDeg, tilt);
                poweredSteps++;
                if (fc.tvcSaturated() && vehicle.getMode().hasTvc()) saturatedSteps++;
                res.maxTvcDeflectionDeg = Math.max(res.maxTvcDeflectionDeg,
                        Math.toDegrees(Math.max(Math.abs(fc.tvcPitchAngle()), Math.abs(fc.tvcYawAngle()))));
            }
            // Critère de perte de stabilité (avant l'apogée)
            if (!instab && railExit && !apogee) {
                String cause = null;
                double rate = Math.hypot(y[WX + 1], y[WX + 2]);
                if (tilt > cfg.instabilityTiltDeg) cause = String.format("inclinaison %.1f° > %.0f°", tilt, cfg.instabilityTiltDeg);
                else if (d.airspeed > cfg.instabilityMinSpeed && Math.toDegrees(d.alpha) > cfg.instabilityAlphaDeg)
                    cause = String.format("incidence %.1f° > %.0f°", Math.toDegrees(d.alpha), cfg.instabilityAlphaDeg);
                else if (Math.toDegrees(rate) > cfg.instabilityRateDegS)
                    cause = String.format("vitesse angulaire %.0f°/s divergente", Math.toDegrees(rate));
                if (cause != null) {
                    instab = true;
                    res.instabilityTime = t;
                    res.instabilityAltitude = pos.z;
                    res.instabilityCause = cause + (burnout ? String.format(", %.2f s après l'extinction", t - res.burnoutTime)
                            : " (phase propulsée)");
                    emitEvent(res, new FlightEvent(FlightEvent.Type.INSTABILITY, t, pos.z, speed, cause));
                }
            }
            if (!apogee && liftoff && burnout && prevVz > 0 && vel.z <= 0) {
                apogee = true;
                emitEvent(res, new FlightEvent(FlightEvent.Type.APOGEE, t, pos.z, speed, null));
                if (cfg.stopAtApogee) break;
            }
            prevVz = vel.z;
            if (liftoff && pos.z < 0 && t > 0.5 && vel.z < 0) {
                emitEvent(res, new FlightEvent(FlightEvent.Type.GROUND_HIT, t, 0, speed, null));
                break;
            }
        }
        if (t >= cfg.maxTime) emitEvent(res, new FlightEvent(FlightEvent.Type.TIMEOUT, t, y[PX + 2], 0, null));
        if (maxQSeen > 0) {
            res.maxQ = maxQSeen;
            res.events.add(new FlightEvent(FlightEvent.Type.MAX_Q, maxQTime, maxQAlt, maxQSpeed,
                    String.format("%.0f Pa", maxQSeen)));
            res.events.sort((a, b) -> Double.compare(a.t(), b.t()));
        }
        res.flightTime = t;
        res.landingDistance = Math.hypot(y[PX], y[PX + 1]);
        res.tvcSaturationFraction = poweredSteps > 0 ? (double) saturatedSteps / poweredSteps : 0;
        res.cancelled = cancelled;
        if (res.maxMach > 0.8) res.warnings.add(String.format("Mach max %.2f : le modèle transsonique est approximatif.", res.maxMach));
        if (res.tvcSaturationFraction > 0.2)
            res.warnings.add(String.format("TVC saturé %.0f %% du temps propulsé : augmenter le débattement ou réduire les gains.",
                    res.tvcSaturationFraction * 100));
        for (TelemetryListener l : listeners) l.onFinished(res);
        return res;
    }

    private void emitEvent(SimulationResult r, FlightEvent e) {
        r.events.add(e);
        for (TelemetryListener l : listeners) l.onEvent(e);
    }

    // ---------------------------------------------------------------- dynamique

    private double[] deriv(double t, double[] y, FlightComputer fc) {
        double[] dy = new double[N];
        evaluate(t, y, fc, dy);
        return dy;
    }

    /**
     * Calcul des forces et moments. Si {@code dy} n'est pas nul, y écrit la dérivée de l'état.
     */
    private Diag evaluate(double t, double[] y, FlightComputer fc, double[] dy) {
        Diag d = new Diag();
        Quaternion q = quat(y).normalized();
        Vec3 pos = new Vec3(y[PX], y[PX + 1], y[PX + 2]);
        Vec3 vel = new Vec3(y[VX], y[VX + 1], y[VX + 2]);
        Vec3 w = new Vec3(y[WX], y[WX + 1], y[WX + 2]);

        MassProperties mp = massModel.at(t);
        d.mp = mp;
        double z = Math.max(pos.z, 0);
        Atmosphere.State air = atm.at(z);
        Vec3 windV = wind.at(t, z);
        d.wind = windV;
        Vec3 vAirI = vel.sub(windV);
        Vec3 vAirB = q.rotateInverse(vAirI);
        double V = vAirB.norm();
        d.vAirB = vAirB;
        d.airspeed = V;
        double mach = V / air.speedOfSound();
        double qd = 0.5 * air.density() * V * V;
        d.mach = mach;
        d.q = qd;
        double aref = aero.getRefArea();
        double xcg = mp.cgX();

        // ---- aérodynamique
        Vec3 forceB = Vec3.ZERO, momentB = Vec3.ZERO;
        double lat = Math.hypot(vAirB.y, vAirB.z);
        double alpha = V > 1e-6 ? Math.atan2(lat, vAirB.x) : 0;
        d.alpha = alpha;
        AeroModel.Coefficients co = aero.coefficients(alpha, mach);
        d.cpX = co.xcpAlpha0();
        if (V > 1e-3) {
            boolean thrusting = motor.thrust(t) > 0;
            double cd = aero.dragCoefficient(mach, V, air.kinematicViscosity(), thrusting, motor.getDiameter() / 2);
            d.cd = cd;
            Vec3 axial = new Vec3(-qd * aref * cd * vAirB.x / V, 0, 0);
            Vec3 normal = Vec3.ZERO;
            if (lat > 1e-9) {
                double fn = qd * aref * co.cn();
                normal = new Vec3(0, -fn * vAirB.y / lat, -fn * vAirB.z / lat);
                Vec3 rcp = new Vec3(xcg - co.xcp(), 0, 0);
                momentB = momentB.add(rcp.cross(normal));
                if (V > 5) d.cpX = co.xcp();   // CP à forte incidence (portance du corps) seulement en vol
            }
            d.normalB = normal;
            forceB = forceB.add(axial).add(normal);

            // Amortissement de tangage / lacet (linéaire + écoulement transverse)
            double cDamp = 0.5 * air.density() * V * aref * aero.pitchDampingSum(xcg, mach);
            double cross = 0.5 * air.density() * aero.bodyCrossflowDamping(xcg);
            momentB = momentB.add(new Vec3(0, -cDamp * w.y - cross * w.y * Math.abs(w.y),
                    -cDamp * w.z - cross * w.z * Math.abs(w.z)));
            // Roulis : amortissement + couples parasites (calage, asymétries)
            double rollDamp = 0.5 * air.density() * V * aref * aero.rollDampingSum(mach);
            double rollForce = qd * aref * (aero.rollForcingFromCant(mach)
                    + aero.getRefDiameter() * vehicle.getRollAsymmetryCl0());
            momentB = momentB.add(new Vec3(rollForce - rollDamp * w.x, 0, 0));

            // ---- gouvernes actives
            if (aero.hasActiveFins() && vehicle.getMode().hasFins()) {
                double k = qd * aref * aero.activeFinForcePerRad(mach);
                double R = aero.activeFinRollArm();
                double rx = xcg - aero.activeFinCpX();
                // Décrochage : efficacité nulle au-delà de ~20° d'incidence locale
                double stall = Math.toDegrees(alpha) > 20 ? 0.3 : 1.0;
                double f1 = k * stall * fc.finAngle(0), f2 = k * stall * fc.finAngle(1);
                double f3 = k * stall * fc.finAngle(2), f4 = k * stall * fc.finAngle(3);
                Vec3[] r = {new Vec3(rx, R, 0), new Vec3(rx, 0, R), new Vec3(rx, -R, 0), new Vec3(rx, 0, -R)};
                Vec3[] f = {new Vec3(0, 0, f1), new Vec3(0, -f2, 0), new Vec3(0, 0, f3), new Vec3(0, -f4, 0)};
                for (int i = 0; i < 4; i++) {
                    forceB = forceB.add(f[i]);
                    momentB = momentB.add(r[i].cross(f[i]));
                }
            }
        }

        // ---- poussée vectorisée
        double F = motor.thrust(t);
        d.thrust = F;
        Vec3 thrustB = Vec3.ZERO;
        if (F > 0) {
            double dp = fc.tvcPitchAngle(), dyw = fc.tvcYawAngle();
            if (!vehicle.getMode().hasTvc()) { dp = vehicle.getTvc().misalignmentPitchDeg * Math.PI / 180; dyw = vehicle.getTvc().misalignmentYawDeg * Math.PI / 180; }
            Vec3 dir = new Vec3(Math.cos(dp) * Math.cos(dyw), -Math.sin(dyw), Math.sin(dp) * Math.cos(dyw));
            thrustB = dir.mul(F);
            Vec3 rp = new Vec3(xcg - vehicle.pivotX(), 0, 0);
            forceB = forceB.add(thrustB);
            momentB = momentB.add(rp.cross(thrustB));
            momentB = momentB.add(new Vec3(F * vehicle.getMotorRollArm(), 0, 0));
            // Amortissement du jet (jet damping)
            double jd = motor.massFlow(t) * Math.pow(massModel.getMotorAftX() - xcg, 2);
            momentB = momentB.add(new Vec3(0, -jd * w.y, -jd * w.z));
        }
        d.thrustB = thrustB;

        // ---- translation
        double g = atm.gravity(z);
        Vec3 forceI = q.rotate(forceB);
        Vec3 acc = forceI.mul(1.0 / mp.mass()).add(new Vec3(0, 0, -g));

        Vec3 wDot;
        Vec3 qdotOmega = w;
        if (onRail) {
            // Mouvement contraint le long de la rampe, rotation bloquée
            double along = acc.dot(railDir);
            double vAlong = vel.dot(railDir);
            if (vAlong <= 0 && along < 0) along = 0; // posé sur la rampe
            acc = railDir.mul(along);
            wDot = Vec3.ZERO;
            qdotOmega = Vec3.ZERO;
        } else {
            Vec3 I = new Vec3(mp.ixx(), mp.iyy(), mp.izz());
            Vec3 Iw = w.hadamard(I);
            Vec3 rhs = momentB.sub(w.cross(Iw));
            wDot = new Vec3(rhs.x / I.x, rhs.y / I.y, rhs.z / I.z);
        }
        // Sol : pas de pénétration avant le décollage
        if (pos.z <= 0 && vel.z <= 0 && acc.z < 0 && t < motor.getBurnTime() + 1 && onRail) acc = Vec3.ZERO;
        d.accel = acc;

        if (dy != null) {
            dy[PX] = vel.x;
            dy[PX + 1] = vel.y;
            dy[PX + 2] = vel.z;
            dy[VX] = acc.x;
            dy[VX + 1] = acc.y;
            dy[VX + 2] = acc.z;
            Quaternion qd2 = q.derivative(qdotOmega);
            dy[QW] = qd2.w;
            dy[QW + 1] = qd2.x;
            dy[QW + 2] = qd2.y;
            dy[QW + 3] = qd2.z;
            dy[WX] = wDot.x;
            dy[WX + 1] = wDot.y;
            dy[WX + 2] = wDot.z;
        }
        return d;
    }

    // ---------------------------------------------------------------- télémétrie

    private TelemetryFrame frame(double t, double[] y, Diag d, FlightComputer fc, String phase) {
        Quaternion q = quat(y);
        Vec3 axis = q.rotate(Vec3.X);
        double pitch = Math.toDegrees(Math.atan2(axis.x, axis.z));   // inclinaison vers l'Est
        double yaw = Math.toDegrees(Math.atan2(axis.y, axis.z));     // inclinaison vers le Nord
        double roll = Math.toDegrees(fc.rollAngle(q));
        double tilt = Math.toDegrees(Math.acos(clamp(axis.dot(Vec3.Z))));
        GainPoint g = fc.currentGains();
        double ref = aero.getRefDiameter();
        double[] fins = {Math.toDegrees(fc.finAngle(0)), Math.toDegrees(fc.finAngle(1)),
                Math.toDegrees(fc.finAngle(2)), Math.toDegrees(fc.finAngle(3))};
        return new TelemetryFrame(t,
                new Vec3(y[PX], y[PX + 1], y[PX + 2]), new Vec3(y[VX], y[VX + 1], y[VX + 2]), d.accel,
                q, new Vec3(y[WX], y[WX + 1], y[WX + 2]),
                pitch, yaw, roll, tilt,
                d.airspeed, d.mach, d.q, Math.toDegrees(d.alpha),
                d.thrust, d.mp.mass(), d.mp.cgX(), d.cpX, (d.cpX - d.mp.cgX()) / ref, d.cd,
                Math.toDegrees(fc.tvcCmdPitch()), Math.toDegrees(fc.tvcCmdYaw()),
                Math.toDegrees(fc.tvcPitchAngle()), Math.toDegrees(fc.tvcYawAngle()), fc.tvcSaturated(),
                fins, fc.finSaturated(),
                g == null ? 0 : g.kp(), g == null ? 0 : g.ki(), g == null ? 0 : g.kd(),
                d.thrustB, d.normalB, d.vAirB, d.wind, phase);
    }

    private static String phase(boolean liftoff, boolean rail, boolean burnout, boolean apogee) {
        if (!liftoff) return "Allumage";
        if (!rail) return "Rampe";
        if (!burnout) return "Propulsé";
        if (!apogee) return "Balistique";
        return "Descente";
    }

    // ---------------------------------------------------------------- utilitaires

    private static Quaternion quat(double[] y) {
        return new Quaternion(y[QW], y[QW + 1], y[QW + 2], y[QW + 3]);
    }

    private static void normalizeQuat(double[] y) {
        double n = Math.sqrt(y[QW] * y[QW] + y[QW + 1] * y[QW + 1] + y[QW + 2] * y[QW + 2] + y[QW + 3] * y[QW + 3]);
        for (int i = 0; i < 4; i++) y[QW + i] /= n;
    }

    private static double[] axpy(double[] y, double[] k, double h) {
        double[] r = new double[N];
        for (int i = 0; i < N; i++) r[i] = y[i] + h * k[i];
        return r;
    }

    private static boolean isFinite(double[] y) {
        for (double v : y) if (!Double.isFinite(v)) return false;
        return true;
    }

    private static double clamp(double c) { return Math.max(-1, Math.min(1, c)); }
}
