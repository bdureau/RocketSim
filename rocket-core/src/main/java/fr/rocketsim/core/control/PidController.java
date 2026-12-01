package fr.rocketsim.core.control;

/**
 * Discrete PID with derivative on measurement (gyroscope angular rate),
 * anti-windup through conditional integration and a bounded integral.
 * <pre>
 *   u = Kp·e + Ki·∫e·dt - Kd·ω
 * </pre>
 */
public final class PidController {
    private double integral;
    private double integralLimit = Math.toRadians(10);   // rad·s

    public double update(double error, double rate, double kp, double ki, double kd, double dt,
                         boolean saturated, double uMax) {
        double uNoI = kp * error - kd * rate;
        double candidate = integral + error * dt;
        double uTry = uNoI + ki * candidate;
        // Conditional integration: do not accumulate if it would worsen a saturation
        if (!(saturated && Math.signum(uTry) == Math.signum(error) && Math.abs(uTry) > uMax)) {
            integral = Math.max(-integralLimit, Math.min(integralLimit, candidate));
        }
        return uNoI + ki * integral;
    }

    public void reset() { integral = 0; }
    public double getIntegral() { return integral; }
    public void setIntegralLimit(double l) { this.integralLimit = l; }
}
