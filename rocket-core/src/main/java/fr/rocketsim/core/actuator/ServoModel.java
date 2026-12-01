package fr.rocketsim.core.actuator;

import java.util.ArrayDeque;

/**
 * Modèle de servomoteur : retard pur (latence) → 1er ordre petits signaux →
 * limitation de vitesse (slew rate) → saturation de débattement.
 * Mis à jour au pas physique (ex. 1 kHz).
 */
public final class ServoModel {
    private final double maxAngle;      // rad
    private final double maxRate;       // rad/s
    private final double tau;           // s
    private final int delaySteps;
    private final ArrayDeque<Double> buffer = new ArrayDeque<>();
    private double position;            // rad
    private double offset;              // rad (désalignement mécanique)
    private boolean saturated;

    public ServoModel(double maxAngleDeg, double slewRateDegS, double latencyS, double timeConstantS, double dt) {
        this.maxAngle = Math.toRadians(maxAngleDeg);
        this.maxRate = Math.toRadians(slewRateDegS);
        this.tau = Math.max(0, timeConstantS);
        this.delaySteps = Math.max(0, (int) Math.round(latencyS / dt));
    }

    public void setOffset(double offsetRad) { this.offset = offsetRad; }

    /** Avance d'un pas {@code dt} avec la commande {@code cmd} (rad). Renvoie la position réelle. */
    public double update(double cmd, double dt) {
        buffer.addLast(cmd);
        double delayed = buffer.size() > delaySteps ? buffer.pollFirst() : 0.0;
        double clamped = Math.max(-maxAngle, Math.min(maxAngle, delayed));
        saturated = Math.abs(delayed) > maxAngle;
        double target = clamped;
        double desiredRate = tau > 1e-6 ? (target - position) / tau : (target - position) / dt;
        if (Math.abs(desiredRate) > maxRate) {
            desiredRate = Math.signum(desiredRate) * maxRate;
            saturated = true;
        }
        double step = desiredRate * dt;
        // Pas de dépassement de la cible
        if (Math.abs(step) > Math.abs(target - position)) step = target - position;
        position += step;
        return getPosition();
    }

    public double getPosition() { return position + offset; }
    public boolean isSaturated() { return saturated; }
    public double getMaxAngle() { return maxAngle; }

    public void reset() {
        buffer.clear();
        position = 0;
        saturated = false;
    }
}
