package fr.rocketsim.core.actuator;

import static fr.rocketsim.core.i18n.I18n.tr;

/**
 * Configuration of the 4 movable control fins (cross layout: +Y, +Z, -Y, -Z
 * in the body frame). They can be placed ahead of the CG (canards) or behind
 * it (tail control fins): the sign of the lever arm is handled by the
 * control allocation.
 */
public final class ActiveFinConfig {
    public enum Profile {
        FLAT_PLATE(0.90, 0.010),
        SYMMETRIC_AIRFOIL(1.00, 0.006),
        DOUBLE_WEDGE(0.95, 0.008);

        /** Efficiency factor applied to the lift slope. */
        public final double liftEfficiency;
        /** Profile drag coefficient (referred to the fin area). */
        public final double profileDrag;

        Profile(double eff, double cd0) {
            this.liftEfficiency = eff;
            this.profileDrag = cd0;
        }

        @Override
        public String toString() { return tr("profile." + name()); }
    }

    /** Absolute position of the root leading edge (m from the nose tip). */
    public double leadingEdgeX = 0.15;
    public double rootChord = 0.040;
    public double tipChord = 0.025;
    /** Span of one fin (m). */
    public double span = 0.030;
    public double sweep = 0.010;
    public double thickness = 0.002;
    public Profile profile = Profile.FLAT_PLATE;
    /** Total mass of the 4 fins + servos (kg), added to the mass model. */
    public double totalMass = 0.040;

    public double maxDeflectionDeg = 15.0;
    public double slewRateDegS = 400.0;
    public double latencyS = 0.015;
    public double servoTimeConstantS = 0.012;
    /** Include the passive lift of the fins in the aerodynamic model. */
    public boolean includePassiveLift = true;

    public double area() { return 0.5 * (rootChord + tipChord) * span; }

    public double aspectRatio() {
        double a = area();
        return a > 0 ? 2 * span * span / a : 0; // fin + its image in the body
    }

    /** Aerodynamic centre (≈ quarter of the mean chord), absolute position. */
    public double centerOfPressureX() {
        double cr = rootChord, ct = tipChord, sum = cr + ct;
        if (sum <= 0) return leadingEdgeX;
        double xmac = sweep * (cr + 2 * ct) / (3 * sum);
        double mac = (2.0 / 3.0) * (cr * cr + cr * ct + ct * ct) / sum;
        return leadingEdgeX + xmac + 0.25 * mac;
    }

    /** Radial distance from the fin centre of pressure to the axis (for roll). */
    public double rollArm(double bodyRadius) {
        double cr = rootChord, ct = tipChord, sum = cr + ct;
        double y = sum > 0 ? span * (cr + 2 * ct) / (3 * sum) : span / 2;
        return bodyRadius + y;
    }

    public ActiveFinConfig copy() {
        ActiveFinConfig c = new ActiveFinConfig();
        c.leadingEdgeX = leadingEdgeX;
        c.rootChord = rootChord;
        c.tipChord = tipChord;
        c.span = span;
        c.sweep = sweep;
        c.thickness = thickness;
        c.profile = profile;
        c.totalMass = totalMass;
        c.maxDeflectionDeg = maxDeflectionDeg;
        c.slewRateDegS = slewRateDegS;
        c.latencyS = latencyS;
        c.servoTimeConstantS = servoTimeConstantS;
        c.includePassiveLift = includePassiveLift;
        return c;
    }
}
