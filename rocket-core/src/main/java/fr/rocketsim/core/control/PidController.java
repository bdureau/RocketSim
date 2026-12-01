package fr.rocketsim.core.control;

/**
 * PID discret à dérivée sur la mesure (vitesse angulaire gyroscope), avec
 * anti-windup par intégration conditionnelle et bornage de l'intégrale.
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
        // Intégration conditionnelle : on n'accumule pas si cela aggrave une saturation
        if (!(saturated && Math.signum(uTry) == Math.signum(error) && Math.abs(uTry) > uMax)) {
            integral = Math.max(-integralLimit, Math.min(integralLimit, candidate));
        }
        return uNoI + ki * integral;
    }

    public void reset() { integral = 0; }
    public double getIntegral() { return integral; }
    public void setIntegralLimit(double l) { this.integralLimit = l; }
}
