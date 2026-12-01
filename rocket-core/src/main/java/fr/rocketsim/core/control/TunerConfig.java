package fr.rocketsim.core.control;

import static fr.rocketsim.core.i18n.I18n.tr;

/** Settings of the automatic gain synthesis. */
public final class TunerConfig {
    public enum Method {
        LQR, POLE_PLACEMENT;

        @Override
        public String toString() { return tr("method." + name()); }
    }

    public Method method = Method.LQR;
    /** Sampling step of the gain table (s). */
    public double sampleInterval = 0.1;

    // Bryson's rule (LQR): Q_ii = 1/x_i,max², R = 1/u_max²
    public double maxAngleDeg = 3.0;
    public double maxRateDegS = 30.0;
    public double maxIntegralDegS = 1.0;
    /** Fraction of the deflection used as nominal u_max (margin for disturbances). */
    public double actuatorUsage = 0.5;

    // Pole placement: (s² + 2ζω s + ω²)(s + p), p = ω·poleRatio
    public double damping = 0.75;
    public double poleRatio = 1.0;

    // Target robustness (with latency and servo dynamics)
    public double targetPhaseMarginDeg = 40;
    public double targetGainMarginDb = 6;
    public int maxIterations = 30;

    /** Minimum authority (rad/s² per rad) for the axis to be considered controllable. */
    public double minAuthority = 2.0;
    /**
     * Angle of attack (°) that the maximum deflection must be able to compensate
     * (b·δmax ≥ a·θ) for the axis to be declared controllable.
     */
    public double minHoldAngleDeg = 3.0;

    // Roll (fins)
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
