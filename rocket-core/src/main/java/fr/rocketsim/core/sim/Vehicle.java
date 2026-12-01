package fr.rocketsim.core.sim;

import static fr.rocketsim.core.i18n.I18n.tr;

import fr.rocketsim.core.actuator.ActiveFinConfig;
import fr.rocketsim.core.actuator.ControlMode;
import fr.rocketsim.core.actuator.TvcConfig;
import fr.rocketsim.core.aero.AeroModel;
import fr.rocketsim.core.env.Atmosphere;
import fr.rocketsim.core.mass.MassModel;
import fr.rocketsim.core.mass.MassProperties;
import fr.rocketsim.core.motor.Motor;
import fr.rocketsim.core.rocket.MassObject;
import fr.rocketsim.core.rocket.Rocket;
import fr.rocketsim.core.rocket.RocketComponent;

import java.util.ArrayList;
import java.util.List;

/**
 * Complete vehicle: geometry + motor + actuators + extra masses.
 * Builds the mass and aerodynamic models and provides the linearisation of
 * the angular dynamics around an operating point.
 */
public final class Vehicle {
    private final Rocket rocket;
    private final Motor motor;
    private ControlMode mode = ControlMode.TVC;
    private TvcConfig tvc = new TvcConfig();
    private ActiveFinConfig fins = new ActiveFinConfig();
    private final List<RocketComponent> extraMasses = new ArrayList<>();
    /** Parasitic roll moment coefficient (manufacturing asymmetries): M = q·A_ref·d·Cl0. */
    private double rollAsymmetryCl0 = 2e-5;
    /** Motor roll moment (exhaust swirl, misalignment): M = F·arm (m). */
    private double motorRollArm = 1e-5;
    private double cdMultiplier = 1.0;

    private MassModel massModel;
    private AeroModel aeroModel;

    public Vehicle(Rocket rocket, Motor motor) {
        this.rocket = rocket;
        this.motor = motor;
    }

    /** (Re)builds the models after a configuration change. */
    public Vehicle build() {
        List<RocketComponent> extras = new ArrayList<>(extraMasses);
        if (mode.hasFins() && fins.totalMass > 0) {
            MassObject m = new MassObject(tr("vehicle.finMass"), "actuators", fins.totalMass, fins.rootChord,
                    rocket.getReferenceRadius() * 0.8);
            m.setXTop(fins.leadingEdgeX);
            extras.add(m);
        }
        massModel = new MassModel(rocket, motor, extras);
        aeroModel = new AeroModel(rocket, mode.hasFins() ? fins : null);
        aeroModel.setCdMultiplier(cdMultiplier);
        return this;
    }

    public void addExtraMass(String name, double mass, double xTop, double length) {
        MassObject m = new MassObject(name, "addedmass", mass, length, rocket.getReferenceRadius() * 0.7);
        m.setXTop(xTop);
        extraMasses.add(m);
    }

    public void clearExtraMasses() { extraMasses.clear(); }
    public List<RocketComponent> getExtraMasses() { return extraMasses; }

    /** Absolute position of the gimbal pivot. */
    public double pivotX() {
        return Double.isNaN(tvc.pivotX) ? massModel.getMotorTopX() : tvc.pivotX;
    }

    /** TVC lever arm L_tvc(t) = x_pivot - x_CG(t) (positive when the pivot is behind the CG). */
    public double tvcLever(double tMotor) {
        return pivotX() - massModel.at(tMotor).cgX();
    }

    /** Linearised operating point. */
    public record OperatingPoint(double t, double velocity, double altitude, double mach, double dynPressure,
                                 double thrust, MassProperties mass, double cpX, double cnAlpha,
                                 double staticMarginCal, double a, double c, double bTvc, double bFin,
                                 double bRoll, double cRoll, double tvcLever, double finLever) { }

    /**
     * Linearisation θ̈ = a·θ + c·θ̇ + b·δ (pitch) and φ̈ = c_r·φ̇ + b_r·δ_r (roll).
     */
    public OperatingPoint linearize(double t, double v, double z, Atmosphere atm) {
        Atmosphere.State s = atm.at(z);
        double mach = v / s.speedOfSound();
        double q = 0.5 * s.density() * v * v;
        MassProperties mp = massModel.at(t);
        AeroModel.Coefficients co = aeroModel.coefficients(0.0, mach);
        double aref = aeroModel.getRefArea();
        double cna = co.cnAlpha();
        double xcp = co.xcpAlpha0();
        double I = mp.iyy();
        double a = q * aref * cna * (mp.cgX() - xcp) / I;
        double jet = motor.massFlow(t) * Math.pow(massModel.getMotorAftX() - mp.cgX(), 2);
        double c = -(0.5 * s.density() * v * aref * aeroModel.pitchDampingSum(mp.cgX(), mach) + jet) / I;
        double F = motor.thrust(t);
        double lever = pivotX() - mp.cgX();
        double bTvc = mode.hasTvc() ? F * lever / I : 0;
        double finLever = aeroModel.hasActiveFins() ? Math.abs(aeroModel.activeFinCpX() - mp.cgX()) : 0;
        double kFin = aeroModel.activeFinForcePerRad(mach);
        double bFin = mode.hasFins() ? 2 * q * aref * kFin * finLever / I : 0;
        double bRoll = mode.hasFins() ? 4 * q * aref * kFin * aeroModel.activeFinRollArm() / mp.ixx() : 0;
        double cRoll = -0.5 * s.density() * v * aref * aeroModel.rollDampingSum(mach) / mp.ixx();
        double sm = (xcp - mp.cgX()) / aeroModel.getRefDiameter();
        return new OperatingPoint(t, v, z, mach, q, F, mp, xcp, cna, sm, a, c, bTvc, bFin, bRoll, cRoll, lever, finLever);
    }

    // ---------------------------------------------------------------- accesseurs

    public Rocket getRocket() { return rocket; }
    public Motor getMotor() { return motor; }
    public ControlMode getMode() { return mode; }
    public Vehicle setMode(ControlMode m) { this.mode = m; return this; }
    public TvcConfig getTvc() { return tvc; }
    public Vehicle setTvc(TvcConfig t) { this.tvc = t; return this; }
    public ActiveFinConfig getFins() { return fins; }
    public Vehicle setFins(ActiveFinConfig f) { this.fins = f; return this; }
    public MassModel getMassModel() { return massModel; }
    public AeroModel getAeroModel() { return aeroModel; }
    public double getRollAsymmetryCl0() { return rollAsymmetryCl0; }
    public Vehicle setRollAsymmetryCl0(double v) { this.rollAsymmetryCl0 = v; return this; }
    public double getMotorRollArm() { return motorRollArm; }
    public Vehicle setMotorRollArm(double v) { this.motorRollArm = v; return this; }
    public double getCdMultiplier() { return cdMultiplier; }
    public Vehicle setCdMultiplier(double k) { this.cdMultiplier = k; return this; }
}
