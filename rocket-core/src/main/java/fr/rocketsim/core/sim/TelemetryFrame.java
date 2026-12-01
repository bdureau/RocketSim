package fr.rocketsim.core.sim;

import fr.rocketsim.core.math.Quaternion;
import fr.rocketsim.core.math.Vec3;

/**
 * État instantané émis par le simulateur (patron Observer / MVVM) et consommé
 * indifféremment par l'interface JavaFX, une vue Android ou un export CSV.
 * Objet immuable, sans dépendance graphique.
 * <p>
 * Repères : inertiel ENU (x Est, y Nord, z Haut) ; corps (x vers l'ogive).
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
