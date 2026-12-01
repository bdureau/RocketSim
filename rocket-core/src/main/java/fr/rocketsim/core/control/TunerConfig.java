package fr.rocketsim.core.control;

/** Paramètres de la synthèse automatique des gains. */
public final class TunerConfig {
    public enum Method {
        LQR("LQR → PID équivalent"),
        POLE_PLACEMENT("Placement de pôles");

        private final String label;
        Method(String l) { label = l; }
        @Override
        public String toString() { return label; }
    }

    public Method method = Method.LQR;
    /** Pas d'échantillonnage de la table de gains (s). */
    public double sampleInterval = 0.1;

    // Règle de Bryson (LQR) : Q_ii = 1/x_i,max², R = 1/u_max²
    public double maxAngleDeg = 3.0;
    public double maxRateDegS = 30.0;
    public double maxIntegralDegS = 1.0;
    /** Fraction du débattement utilisée comme u_max nominal (marge pour les perturbations). */
    public double actuatorUsage = 0.5;

    // Placement de pôles : (s² + 2ζω s + ω²)(s + p), p = ω·poleRatio
    public double damping = 0.75;
    public double poleRatio = 1.0;

    // Robustesse visée (avec latence et dynamique servo)
    public double targetPhaseMarginDeg = 40;
    public double targetGainMarginDb = 6;
    public int maxIterations = 30;

    /** Autorité minimale (rad/s² par rad) pour considérer l'axe contrôlable. */
    public double minAuthority = 2.0;
    /**
     * Angle d'incidence (°) que le débattement maximal doit pouvoir compenser
     * (b·δmax ≥ a·θ) pour que l'axe soit déclaré contrôlable.
     */
    public double minHoldAngleDeg = 3.0;

    // Roulis (gouvernes)
    public double rollMaxAngleDeg = 10;
    public double rollMaxRateDegS = 90;

    public TunerConfig copy() {
        TunerConfig c = new TunerConfig();
        c.method = method; c.sampleInterval = sampleInterval; c.maxAngleDeg = maxAngleDeg;
        c.maxRateDegS = maxRateDegS; c.maxIntegralDegS = maxIntegralDegS; c.actuatorUsage = actuatorUsage;
        c.damping = damping; c.poleRatio = poleRatio; c.targetPhaseMarginDeg = targetPhaseMarginDeg;
        c.targetGainMarginDb = targetGainMarginDb; c.maxIterations = maxIterations; c.minAuthority = minAuthority; c.minHoldAngleDeg = minHoldAngleDeg;
        c.rollMaxAngleDeg = rollMaxAngleDeg; c.rollMaxRateDegS = rollMaxRateDegS;
        return c;
    }
}
