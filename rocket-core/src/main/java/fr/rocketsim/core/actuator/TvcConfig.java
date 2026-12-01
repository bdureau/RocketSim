package fr.rocketsim.core.actuator;

/**
 * Limites physiques du cardan moteur (Thrust Vector Control).
 * Le bras de levier L_tvc(t) = x_pivot - x_CG(t) est recalculé à chaque instant.
 */
public final class TvcConfig {
    /** Position absolue du pivot depuis la pointe (m). NaN = automatique (haut du moteur). */
    public double pivotX = Double.NaN;
    /** Débattement maximal par axe (°). */
    public double maxDeflectionDeg = 6.0;
    /** Vitesse angulaire maximale des servos (°/s), ramenée à l'angle moteur. */
    public double slewRateDegS = 300.0;
    /** Retard pur (s) : acquisition IMU + calcul + transmission PWM. */
    public double latencyS = 0.020;
    /** Constante de temps du servo en petits signaux (s). */
    public double servoTimeConstantS = 0.015;
    /** Biais mécanique de montage (°) sur chaque axe : tests de robustesse. */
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
