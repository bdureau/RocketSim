package fr.rocketsim.core.actuator;

/**
 * Physical limits of the gimballed motor (Thrust Vector Control).
 * The lever arm L_tvc(t) = x_pivot - x_CG(t) is recomputed at every instant.
 */
public final class TvcConfig {
    /** Absolute pivot position from the nose tip (m). NaN = automatic (top of the motor). */
    public double pivotX = Double.NaN;
    /** Maximum deflection per axis (°). */
    public double maxDeflectionDeg = 6.0;
    /** Maximum servo angular rate (°/s), referred to the motor angle. */
    public double slewRateDegS = 300.0;
    /** Pure delay (s): IMU acquisition + computation + PWM transmission. */
    public double latencyS = 0.020;
    /** Small-signal servo time constant (s). */
    public double servoTimeConstantS = 0.015;
    /** Mechanical mounting bias (°) on each axis: robustness tests. */
    public double misalignmentPitchDeg = 0.0, misalignmentYawDeg = 0.0;

    public TvcConfig copy() {
        TvcConfig c = new TvcConfig();
        c.pivotX = pivotX;
        c.maxDeflectionDeg = maxDeflectionDeg;
        c.slewRateDegS = slewRateDegS;
        c.latencyS = latencyS;
        c.servoTimeConstantS = servoTimeConstantS;
        c.misalignmentPitchDeg = misalignmentPitchDeg;
        c.misalignmentYawDeg = misalignmentYawDeg;
        return c;
    }
}
