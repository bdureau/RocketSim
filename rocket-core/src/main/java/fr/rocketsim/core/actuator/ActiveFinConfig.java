package fr.rocketsim.core.actuator;

/**
 * Configuration des 4 gouvernes mobiles (disposition en croix : +Y, +Z, -Y, -Z
 * dans le repère corps). Peuvent être placées à l'avant du CG (canards) ou à
 * l'arrière (gouvernes) : le signe du bras de levier est pris en compte par
 * l'allocation de commande.
 */
public final class ActiveFinConfig {
    public enum Profile {
        FLAT_PLATE("Plaque plane", 0.90, 0.010),
        SYMMETRIC_AIRFOIL("Profil symétrique (NACA 00xx)", 1.00, 0.006),
        DOUBLE_WEDGE("Double dièdre (supersonique)", 0.95, 0.008);

        public final String label;
        /** Facteur d'efficacité sur la pente de portance. */
        public final double liftEfficiency;
        /** Coefficient de traînée de profil (rapporté à la surface de la gouverne). */
        public final double profileDrag;

        Profile(String label, double eff, double cd0) {
            this.label = label;
            this.liftEfficiency = eff;
            this.profileDrag = cd0;
        }

        @Override
        public String toString() { return label; }
    }

    /** Position absolue du bord d'attaque à l'emplanture (m depuis la pointe). */
    public double leadingEdgeX = 0.15;
    public double rootChord = 0.040;
    public double tipChord = 0.025;
    /** Envergure d'une gouverne (m). */
    public double span = 0.030;
    public double sweep = 0.010;
    public double thickness = 0.002;
    public Profile profile = Profile.FLAT_PLATE;
    /** Masse totale des 4 gouvernes + servos (kg), ajoutée au modèle massique. */
    public double totalMass = 0.040;

    public double maxDeflectionDeg = 15.0;
    public double slewRateDegS = 400.0;
    public double latencyS = 0.015;
    public double servoTimeConstantS = 0.012;
    /** Inclure la portance passive des gouvernes dans le modèle aérodynamique. */
    public boolean includePassiveLift = true;

    public double area() { return 0.5 * (rootChord + tipChord) * span; }

    public double aspectRatio() {
        double a = area();
        return a > 0 ? 2 * span * span / a : 0; // gouverne + son image dans le corps
    }

    /** Centre aérodynamique (≈ quart de corde moyenne) en position absolue. */
    public double centerOfPressureX() {
        double cr = rootChord, ct = tipChord, sum = cr + ct;
        if (sum <= 0) return leadingEdgeX;
        double xmac = sweep * (cr + 2 * ct) / (3 * sum);
        double mac = (2.0 / 3.0) * (cr * cr + cr * ct + ct * ct) / sum;
        return leadingEdgeX + xmac + 0.25 * mac;
    }

    /** Distance radiale du centre de pression de la gouverne à l'axe (pour le roulis). */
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
