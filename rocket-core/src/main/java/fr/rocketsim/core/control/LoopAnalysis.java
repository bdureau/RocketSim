package fr.rocketsim.core.control;

import fr.rocketsim.core.math.Complex;

/**
 * Analyse de la boucle de tangage linéarisée :
 * <pre>
 *   G(s) = b / (s² - c·s - a)            (dynamique angulaire)
 *   C(s) = Kp + Ki/s + Kd·s               (PID)
 *   A(s) = e^(-sτ) / (1 + s·T)            (latence + servo)
 * </pre>
 * Fournit les marges de phase / gain / retard et la stabilité en boucle fermée
 * (racines du polynôme caractéristique avec approximation de Padé d'ordre 2 du retard).
 */
public final class LoopAnalysis {
    public final double crossoverRad, phaseMarginDeg, gainMarginDb, delayMarginS, maxRealPole;
    public final boolean stable;

    private LoopAnalysis(double wc, double pm, double gm, double dm, double maxRe, boolean stable) {
        this.crossoverRad = wc;
        this.phaseMarginDeg = pm;
        this.gainMarginDb = gm;
        this.delayMarginS = dm;
        this.maxRealPole = maxRe;
        this.stable = stable;
    }

    public static LoopAnalysis analyze(double a, double b, double c, double kp, double ki, double kd,
                                       double tau, double servoT) {
        // ---- Stabilité : s(s²-cs-a)(1+sT)·Dpadé + b(Kd s²+Kp s+Ki)·Npadé = 0
        // Padé 2 : e^{-sτ} ≈ (1 - sτ/2 + s²τ²/12) / (1 + sτ/2 + s²τ²/12)
        double[] plant = {1, -c, -a, 0};                         // s³ - c s² - a s
        double[] servo = {servoT, 1};
        double[] padeD = {tau * tau / 12, tau / 2, 1};
        double[] padeN = {tau * tau / 12, -tau / 2, 1};
        double[] ctrl = {b * kd, b * kp, b * ki};
        double[] lhs = conv(conv(plant, servo), padeD);
        double[] rhs = conv(ctrl, padeN);
        double[] poly = add(lhs, rhs);
        Complex[] roots = Complex.roots(poly);
        double maxRe = Double.NEGATIVE_INFINITY;
        for (Complex r : roots) maxRe = Math.max(maxRe, r.re);
        boolean stable = maxRe < 0;

        // ---- Marges (balayage fréquentiel avec retard exact)
        double wc = Double.NaN, pm = Double.NaN, gm = Double.POSITIVE_INFINITY;
        int n = 4000;
        double wMin = 0.05, wMax = 2000;
        double prevMag = Double.NaN, prevPhase = Double.NaN, prevW = Double.NaN;
        double unwrap = 0;
        for (int i = 0; i <= n; i++) {
            double w = wMin * Math.pow(wMax / wMin, (double) i / n);
            Complex s = new Complex(0, w);
            Complex L = loop(s, a, b, c, kp, ki, kd, tau, servoT);
            double mag = L.abs();
            double ph = L.arg();
            if (!Double.isNaN(prevPhase)) {
                double d = ph + unwrap - prevPhase;
                while (d > Math.PI) { unwrap -= 2 * Math.PI; d -= 2 * Math.PI; }
                while (d < -Math.PI) { unwrap += 2 * Math.PI; d += 2 * Math.PI; }
            }
            double phase = ph + unwrap;
            if (!Double.isNaN(prevMag)) {
                // Croisement de gain descendant (dernier trouvé = haute fréquence)
                if (prevMag >= 1 && mag < 1) {
                    double u = (1 - prevMag) / (mag - prevMag);
                    wc = prevW + u * (w - prevW);
                    double phc = prevPhase + u * (phase - prevPhase);
                    pm = Math.toDegrees(normalizePhase(phc) + Math.PI);
                }
                // Croisement de phase à -180° (mod 360°) au-dessus du croisement de gain
                if (!Double.isNaN(wc) && w > wc && crossesMinusPi(prevPhase, phase)) {
                    double gmCandidate = -20 * Math.log10(mag);
                    if (gmCandidate < gm) gm = gmCandidate;
                }
            }
            prevMag = mag;
            prevPhase = phase;
            prevW = w;
        }
        double dm = !Double.isNaN(wc) && wc > 0 && !Double.isNaN(pm) ? Math.toRadians(pm) / wc : 0;
        return new LoopAnalysis(wc, pm, gm, dm, maxRe, stable);
    }

    private static boolean crossesMinusPi(double p0, double p1) {
        // Teste si le segment [p0, p1] traverse -π + 2kπ
        double k0 = Math.floor((p0 + Math.PI) / (2 * Math.PI));
        double k1 = Math.floor((p1 + Math.PI) / (2 * Math.PI));
        return k0 != k1;
    }

    /** Ramène une phase dans ]-2π, 0]. */
    private static double normalizePhase(double p) {
        while (p > 0) p -= 2 * Math.PI;
        while (p <= -2 * Math.PI) p += 2 * Math.PI;
        return p;
    }

    static Complex loop(Complex s, double a, double b, double c, double kp, double ki, double kd,
                        double tau, double servoT) {
        Complex C = new Complex(kp, 0).add(new Complex(ki, 0).div(s)).add(s.mul(kd));
        Complex G = new Complex(b, 0).div(s.mul(s).sub(s.mul(c)).sub(new Complex(a, 0)));
        Complex delay = Complex.polar(1, -s.im * tau);
        Complex servo = Complex.ONE.div(Complex.ONE.add(s.mul(servoT)));
        return C.mul(G).mul(delay).mul(servo);
    }

    static double[] conv(double[] p, double[] q) {
        double[] r = new double[p.length + q.length - 1];
        for (int i = 0; i < p.length; i++)
            for (int j = 0; j < q.length; j++) r[i + j] += p[i] * q[j];
        return r;
    }

    static double[] add(double[] p, double[] q) {
        int n = Math.max(p.length, q.length);
        double[] r = new double[n];
        for (int i = 0; i < p.length; i++) r[n - p.length + i] += p[i];
        for (int i = 0; i < q.length; i++) r[n - q.length + i] += q[i];
        return r;
    }
}
