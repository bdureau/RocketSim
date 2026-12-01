package fr.rocketsim.core.sim;

import fr.rocketsim.core.math.Quaternion;
import fr.rocketsim.core.math.Vec3;

/**
 * Instantaneous state emitted by the simulator (Observer / MVVM pattern) and
 * consumed equally by the JavaFX interface, an Android view or a CSV export.
 * Immutable object, without any graphics dependency.
 * <p>
 * Frames: ENU inertial (x East, y North, z Up); body (x towards the nose).
 */
public record TelemetryFrame(
        double t,
        Vec3 position, Vec3 velocity, Vec3 acceleration,
        Quaternion attitude, Vec3 angularRate,
        double pitchDeg, double yawDeg, double rollDeg, double tiltDeg,
        double airspeed, double mach, double dynamicPressure, double alphaDeg,
        double thrust, double mass, double cgX, double cpX, double staticMarginCal, double cd,
        double tvcCmdPitchDeg, double tvcCmdYawDeg, double tvcPitchDeg, double tvcYawDeg, boolean tvcSaturated,
        double[] finDeflectionDeg, boolean finSaturated,
        double kp, double ki, double kd,
        Vec3 thrustBody, Vec3 aeroNormalBody, Vec3 airVelocityBody, Vec3 windInertial,
        String phase) {

    public double altitude() { return position.z; }
    public double verticalSpeed() { return velocity.z; }
}
