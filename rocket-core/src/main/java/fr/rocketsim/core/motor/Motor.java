package fr.rocketsim.core.motor;

import static fr.rocketsim.core.i18n.I18n.tr;

import java.util.Arrays;

/**
 * Moteur fusée défini par sa courbe de poussée F(t) et sa masse.
 * <p>
 * La masse de propergol restante est calculée par proportionnalité à
 * l'impulsion consommée (hypothèse standard RASP / OpenRocket) sauf si le
 * fichier source (.rse) fournit explicitement une courbe de masse.
 */
public final class Motor {
    private final String manufacturer;
    private final String designation;
    private final double diameter;      // m
    private final double length;        // m
    private final double propellantMass; // kg
    private final double totalMass;     // kg (au décollage)
    private final String delays;
    private final double[] time;        // s
    private final double[] thrust;      // N
    private final double[] propRemaining; // kg (même échantillonnage que time)
    private final boolean approximate;
    private final String source;

    public Motor(String manufacturer, String designation, double diameter, double length,
                 double propellantMass, double totalMass, String delays,
                 double[] time, double[] thrust, double[] massCurve, boolean approximate, String source) {
        if (time.length != thrust.length || time.length < 2)
            throw new IllegalArgumentException(tr("err.thrustCurve", designation));
        this.manufacturer = manufacturer;
        this.designation = designation;
        this.diameter = diameter;
        this.length = length;
        this.propellantMass = propellantMass;
        this.totalMass = totalMass;
        this.delays = delays;
        // Ajout d'un point initial (0, 0) si absent (convention RASP)
        if (time[0] > 0) {
            double[] t2 = new double[time.length + 1];
            double[] f2 = new double[time.length + 1];
            System.arraycopy(time, 0, t2, 1, time.length);
            System.arraycopy(thrust, 0, f2, 1, thrust.length);
            time = t2;
            thrust = f2;
            if (massCurve != null) {
                double[] m2 = new double[massCurve.length + 1];
                System.arraycopy(massCurve, 0, m2, 1, massCurve.length);
                m2[0] = massCurve[0];
                massCurve = m2;
            }
        }
        this.time = time;
        this.thrust = thrust;
        this.approximate = approximate;
        this.source = source;
        if (massCurve != null && massCurve.length == time.length) {
            this.propRemaining = massCurve;
        } else {
            this.propRemaining = new double[time.length];
            double total = totalImpulseRaw(time, thrust);
            double acc = 0;
            propRemaining[0] = propellantMass;
            for (int i = 1; i < time.length; i++) {
                acc += 0.5 * (thrust[i] + thrust[i - 1]) * (time[i] - time[i - 1]);
                propRemaining[i] = propellantMass * Math.max(0, 1 - acc / total);
            }
        }
    }

    private static double totalImpulseRaw(double[] t, double[] f) {
        double s = 0;
        for (int i = 1; i < t.length; i++) s += 0.5 * (f[i] + f[i - 1]) * (t[i] - t[i - 1]);
        return Math.max(s, 1e-9);
    }

    /** Interpolation linéaire générique sur la table (t, values). */
    private double interp(double[] values, double t) {
        if (t <= time[0]) return values[0];
        if (t >= time[time.length - 1]) return values[values.length - 1];
        int i = Arrays.binarySearch(time, t);
        if (i >= 0) return values[i];
        i = -i - 1;
        double t0 = time[i - 1], t1 = time[i];
        double u = (t - t0) / (t1 - t0);
        return values[i - 1] + u * (values[i] - values[i - 1]);
    }

    /** Poussée (N) à l'instant t depuis l'allumage. */
    public double thrust(double t) {
        if (t < 0 || t > getBurnTime()) return 0;
        return interp(thrust, t);
    }

    /** Masse de propergol restante (kg) à l'instant t. */
    public double propellantRemaining(double t) {
        if (t <= 0) return propellantMass;
        if (t >= getBurnTime()) return propRemaining[propRemaining.length - 1];
        return interp(propRemaining, t);
    }

    /** Débit massique (kg/s) à l'instant t (> 0 pendant la combustion). */
    public double massFlow(double t) {
        double h = 1e-3;
        return Math.max(0, (propellantRemaining(t - h) - propellantRemaining(t + h)) / (2 * h));
    }

    public double getMass(double t) { return getCaseMass() + propellantRemaining(t); }
    public double getCaseMass() { return Math.max(0, totalMass - propellantMass); }
    public double getBurnTime() { return time[time.length - 1]; }
    public double getTotalImpulse() { return totalImpulseRaw(time, thrust); }
    public double getAverageThrust() { return getTotalImpulse() / getBurnTime(); }

    public double getMaxThrust() {
        double m = 0;
        for (double f : thrust) m = Math.max(m, f);
        return m;
    }

    /** Classe d'impulsion NAR/TRA (A, B, ..., O). */
    public String getImpulseClass() {
        double it = getTotalImpulse();
        double limit = 2.5;
        char c = 'A';
        if (it <= 1.25) return "1/2A";
        while (it > limit && c < 'O') { limit *= 2; c++; }
        return String.valueOf(c);
    }

    public String getManufacturer() { return manufacturer; }
    public String getDesignation() { return designation; }
    public double getDiameter() { return diameter; }
    public double getLength() { return length; }
    public double getPropellantMass() { return propellantMass; }
    public double getTotalMass() { return totalMass; }
    public String getDelays() { return delays; }
    public double[] getTimePoints() { return time.clone(); }
    public double[] getThrustPoints() { return thrust.clone(); }
    /** true si la courbe est une approximation embarquée (pas un fichier certifié). */
    public boolean isApproximate() { return approximate; }
    public String getSource() { return source; }

    public String getDisplayName() {
        return manufacturer + " " + designation + (approximate ? tr("motor.approxSuffix") : "");
    }

    @Override
    public String toString() {
        return String.format("%s %s : Ø%.0f mm x %.0f mm, I=%.1f N.s (%s), Fmoy=%.1f N, Fmax=%.1f N, " +
                        "tb=%.2f s, m_prop=%.1f g, m_tot=%.1f g%s",
                manufacturer, designation, diameter * 1000, length * 1000, getTotalImpulse(), getImpulseClass(),
                getAverageThrust(), getMaxThrust(), getBurnTime(), propellantMass * 1000, totalMass * 1000,
                approximate ? tr("motor.approxCurve") : "");
    }
}
