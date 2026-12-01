package fr.rocketsim.core.actuator;

import java.util.ArrayDeque;

/**
 * Servo model: pure delay (latency) → first-order small-signal response →
 * rate limit (slew rate) → deflection saturation.
 * Updated at the physics step (e.g. 1 kHz).
 */
public final class ServoModel {
    private final double maxAngle;      // rad
    private final double maxRate;       // rad/s
    private final double tau;           // s
    private final int delaySteps;
    private final ArrayDeque<Double> buffer = new ArrayDeque<>();
    private double position;            // rad
    private double offset;              // rad (mechanical misalignment)
    private boolean saturated;

    public ServoModel(double maxAngleDeg, double slewRateDegS, double latencyS, double timeConstantS, double dt) {
        this.maxAngle = Math.toRadians(maxAngleDeg);
        this.maxRate = Math.toRadians(slewRateDegS);
        this.tau = Math.max(0, timeConstantS);
        this.delaySteps = Math.max(0, (int) Math.round(latencyS / dt));
    }

    public void setOffset(double offsetRad) { this.offset = offsetRad; }

    /** Advances one step {@code dt} with command {@code cmd} (rad). Returns the actual position. */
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
        // Do not overshoot the target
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
