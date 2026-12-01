package fr.rocketsim.core.sim;

import fr.rocketsim.core.actuator.ActiveFinConfig;
import fr.rocketsim.core.actuator.ControlMode;
import fr.rocketsim.core.actuator.ServoModel;
import fr.rocketsim.core.actuator.TvcConfig;
import fr.rocketsim.core.control.GainPoint;
import fr.rocketsim.core.control.GainSchedule;
import fr.rocketsim.core.control.PidController;
import fr.rocketsim.core.math.Quaternion;
import fr.rocketsim.core.math.Vec3;

import java.util.Random;

/**
 * Ordinateur de vol simulé : estimation d'attitude idéale (+ bruit gyro
 * optionnel), PID séquencé tangage / lacet, PD roulis, allocation de commande
 * TVC / gouvernes et modèles de servos.
 * <p>
 * Convention : e_y, e_z = rotations (corps) nécessaires pour ramener l'axe
 * de la fusée sur la verticale. Commande u = Kp·e + Ki·∫e - Kd·ω.
 */
public final class FlightComputer {
    private final Vehicle vehicle;
    private final GainSchedule schedule;
    private final SimulationConfig cfg;
    private final Quaternion q0;
    private final PidController pitchPid = new PidController();
    private final PidController yawPid = new PidController();
    private final ServoModel tvcPitch, tvcYaw;
    private final ServoModel[] fins = new ServoModel[4];
    private final Random rng;
    private final double gyroBias;

    private double cmdPitch, cmdYaw, cmdRoll;     // commandes "virtuelles" (rad)
    private double[] finCmd = new double[4];
    private double tvcCmdP, tvcCmdY;
    private GainPoint gains;
    private boolean active;

    public FlightComputer(Vehicle vehicle, GainSchedule schedule, SimulationConfig cfg, Quaternion q0) {
        this.vehicle = vehicle;
        this.schedule = schedule;
        this.cfg = cfg;
        this.q0 = q0;
        TvcConfig t = vehicle.getTvc();
        tvcPitch = new ServoModel(t.maxDeflectionDeg, t.slewRateDegS, t.latencyS, t.servoTimeConstantS, cfg.dt);
        tvcYaw = new ServoModel(t.maxDeflectionDeg, t.slewRateDegS, t.latencyS, t.servoTimeConstantS, cfg.dt);
        tvcPitch.setOffset(Math.toRadians(t.misalignmentPitchDeg));
        tvcYaw.setOffset(Math.toRadians(t.misalignmentYawDeg));
        ActiveFinConfig f = vehicle.getFins();
        for (int i = 0; i < 4; i++)
            fins[i] = new ServoModel(f.maxDeflectionDeg, f.slewRateDegS, f.latencyS, f.servoTimeConstantS, cfg.dt);
        rng = new Random(cfg.randomSeed + 17);
        gyroBias = Math.toRadians(cfg.gyroBiasDegS);
    }

    /** Exécution d'un cycle de la boucle de contrôle. */
    public void controlTick(double t, Quaternion q, Vec3 omega, double airspeed, boolean enabled, double ctrlDt) {
        ControlMode mode = vehicle.getMode();
        active = enabled && mode != ControlMode.NONE && schedule != null && !schedule.isEmpty();
        if (!active) {
            cmdPitch = cmdYaw = cmdRoll = 0;
            pitchPid.reset();
            yawPid.reset();
            allocate(t);
            return;
        }
        gains = schedule.lookup(t, airspeed);
        // Mesures (gyro bruité)
        double sigma = Math.toRadians(cfg.gyroNoiseDegS);
        Vec3 w = omega;
        if (sigma > 0 || gyroBias != 0)
            w = new Vec3(omega.x + gyroBias + sigma * rng.nextGaussian(), omega.y + gyroBias + sigma * rng.nextGaussian(),
                    omega.z + gyroBias + sigma * rng.nextGaussian());
        // Erreurs d'attitude (corps)
        Vec3 up = q.rotateInverse(Vec3.Z);
        double ey = Math.atan2(-up.z, up.x);
        double ez = Math.atan2(up.y, up.x);
        double uMax = Math.toRadians(mode.hasTvc() ? vehicle.getTvc().maxDeflectionDeg : vehicle.getFins().maxDeflectionDeg);
        boolean satP = mode.hasTvc() ? tvcPitch.isSaturated() : fins[0].isSaturated();
        boolean satY = mode.hasTvc() ? tvcYaw.isSaturated() : fins[1].isSaturated();
        if (gains.kp() != 0 || gains.kd() != 0) {
            cmdPitch = pitchPid.update(ey, w.y, gains.kp(), gains.ki(), gains.kd(), ctrlDt, satP, uMax);
            cmdYaw = yawPid.update(ez, w.z, gains.kp(), gains.ki(), gains.kd(), ctrlDt, satY, uMax);
        } else {
            cmdPitch = cmdYaw = 0;
            pitchPid.reset();
            yawPid.reset();
        }
        if (gains.rollControllable()) {
            double phi = rollAngle(q);
            cmdRoll = -(gains.kpRoll() * phi + gains.kdRoll() * w.x);
        } else cmdRoll = 0;
        allocate(t);
    }

    /** Angle de roulis (twist autour de l'axe corps x) relatif à l'attitude initiale. */
    public double rollAngle(Quaternion q) {
        Quaternion rel = q0.conj().mul(q);
        return 2 * Math.atan2(rel.x, rel.w);
    }

    /** Allocation des commandes virtuelles aux actionneurs. */
    private void allocate(double t) {
        ControlMode mode = vehicle.getMode();
        boolean thrusting = vehicle.getMotor().thrust(t) > 0;
        tvcCmdP = mode.hasTvc() && thrusting ? cmdPitch : 0;
        tvcCmdY = mode.hasTvc() && thrusting ? cmdYaw : 0;
        if (mode.hasFins() && vehicle.getAeroModel().hasActiveFins()) {
            // Canards (devant le CG) : signe inversé pour produire le même couple
            double xcg = vehicle.getMassModel().at(t).cgX();
            double s = vehicle.getAeroModel().activeFinCpX() > xcg ? 1 : -1;
            double clip = Math.toRadians(vehicle.getFins().maxDeflectionDeg);
            double r = Math.max(-0.5 * clip, Math.min(0.5 * clip, cmdRoll)); // priorité tangage/lacet
            finCmd[0] = s * cmdPitch + r;   // +Y : force +Z
            finCmd[1] = s * cmdYaw + r;     // +Z : force -Y
            finCmd[2] = s * cmdPitch - r;   // -Y : force +Z
            finCmd[3] = s * cmdYaw - r;     // -Z : force -Y
        } else {
            finCmd[0] = finCmd[1] = finCmd[2] = finCmd[3] = 0;
        }
    }

    /** Avance des servos d'un pas physique. */
    public void servoStep(double dt) {
        tvcPitch.update(tvcCmdP, dt);
        tvcYaw.update(tvcCmdY, dt);
        for (int i = 0; i < 4; i++) fins[i].update(finCmd[i], dt);
    }

    public double tvcPitchAngle() { return tvcPitch.getPosition(); }
    public double tvcYawAngle() { return tvcYaw.getPosition(); }
    public double tvcCmdPitch() { return tvcCmdP; }
    public double tvcCmdYaw() { return tvcCmdY; }
    public boolean tvcSaturated() { return tvcPitch.isSaturated() || tvcYaw.isSaturated(); }

    public double finAngle(int i) { return fins[i].getPosition(); }

    public boolean finSaturated() {
        for (ServoModel s : fins) if (s.isSaturated()) return true;
        return false;
    }

    public GainPoint currentGains() { return gains; }
    public boolean isActive() { return active; }
}
