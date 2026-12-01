package fr.rocketsim.core.mass;

import fr.rocketsim.core.motor.Motor;
import fr.rocketsim.core.rocket.MotorMountable;
import fr.rocketsim.core.rocket.Rocket;
import fr.rocketsim.core.rocket.RocketComponent;

import java.util.ArrayList;
import java.util.List;

/**
 * Dynamic mass properties m(t), CG(t), Ixx(t), Iyy(t), Izz(t).
 * <p>
 * The structure (components + extra masses) is fixed; only the motor
 * changes: the casing stays constant and the propellant decreases with the
 * consumed impulse. The grain is modelled as a solid cylinder whose mass
 * decreases (grain CG fixed at the centre of the motor, a conservative
 * assumption for a BATES grain; an end-burning grain would move the CG forward).
 */
public final class MassModel {
    private final double dryMass, dryCg, dryIxx, dryIyyAboutOrigin;
    private final Motor motor;
    private final double motorTopX, motorAftX;

    public MassModel(Rocket rocket, Motor motor, List<RocketComponent> extraMasses) {
        this.motor = motor;
        List<RocketComponent> all = new ArrayList<>(rocket.getAllComponents());
        if (extraMasses != null) all.addAll(extraMasses);
        double m = 0, mx = 0, ixx = 0, iyy0 = 0;
        for (RocketComponent c : all) {
            double mc = c.getMass();
            if (mc <= 0) continue;
            double x = c.getCgX();
            m += mc;
            mx += mc * x;
            ixx += c.getIxx();
            iyy0 += c.getIyyLocal() + mc * x * x;   // parallel axis theorem, referred to the nose tip
        }
        this.dryMass = m;
        this.dryCg = m > 0 ? mx / m : rocket.getLength() / 2;
        this.dryIxx = ixx;
        this.dryIyyAboutOrigin = iyy0;

        // Motor position: aft end of the motor mount + overhang
        MotorMountable mount = rocket.getMotorMount();
        double aft = mount != null ? mount.getXBottom() + mount.getMotorOverhang() : rocket.getLength();
        this.motorAftX = aft;
        this.motorTopX = aft - (motor != null ? motor.getLength() : 0);
    }

    public MassProperties at(double tMotor) {
        double m = dryMass, mx = dryMass * dryCg, ixx = dryIxx, iyy0 = dryIyyAboutOrigin;
        if (motor != null) {
            double mm = motor.getMass(tMotor);
            double r = motor.getDiameter() / 2;
            double L = motor.getLength();
            double xc = (motorTopX + motorAftX) / 2;
            m += mm;
            mx += mm * xc;
            // Enveloppe (tube mince) + grain (cylindre plein)
            double mCase = motor.getCaseMass(), mProp = mm - mCase;
            ixx += mCase * r * r + 0.5 * mProp * r * r * 0.8;
            iyy0 += mCase * (6 * r * r + L * L) / 12.0 + mProp * (3 * r * r + L * L) / 12.0 + mm * xc * xc;
        }
        double cg = mx / m;
        double iyy = Math.max(1e-6, iyy0 - m * cg * cg);
        return new MassProperties(m, cg, Math.max(1e-7, ixx), iyy, iyy);
    }

    public double getMotorTopX() { return motorTopX; }
    public double getMotorAftX() { return motorAftX; }
    public double getDryMass() { return dryMass; }
    public double getDryCg() { return dryCg; }
    public Motor getMotor() { return motor; }
}
