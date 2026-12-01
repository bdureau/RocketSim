package fr.rocketsim.core.env;

/**
 * International Standard Atmosphere (ISA, 0 - 32 km) with ground temperature
 * offset and launch site altitude.
 */
public final class Atmosphere {
    public static final double R_AIR = 287.05287;   // J/(kg.K)
    public static final double GAMMA = 1.4;
    public static final double G0 = 9.80665;
    public static final double EARTH_RADIUS = 6_371_000.0;

    private final double siteAltitude;   // m (geopotential altitude of the site)
    private final double deltaT;         // K (deviation from ISA)

    public Atmosphere() { this(0, 0); }

    public Atmosphere(double siteAltitude, double deltaT) {
        this.siteAltitude = siteAltitude;
        this.deltaT = deltaT;
    }

    /** Atmospheric properties at altitude {@code z} above the site. */
    public State at(double z) {
        double h = Math.max(-500, siteAltitude + z);
        double T, p;
        if (h <= 11000) {
            T = 288.15 - 0.0065 * h;
            p = 101325.0 * Math.pow(T / 288.15, 5.255877);
        } else if (h <= 20000) {
            T = 216.65;
            double p11 = 22632.06;
            p = p11 * Math.exp(-G0 * (h - 11000) / (R_AIR * T));
        } else {
            double hh = Math.min(h, 32000);
            T = 216.65 + 0.001 * (hh - 20000);
            double p20 = 5474.889;
            p = p20 * Math.pow(T / 216.65, -G0 / (R_AIR * 0.001));
        }
        T += deltaT;
        double rho = p / (R_AIR * T);
        double a = Math.sqrt(GAMMA * R_AIR * T);
        // Dynamic viscosity (Sutherland's law)
        double mu = 1.458e-6 * Math.pow(T, 1.5) / (T + 110.4);
        return new State(T, p, rho, a, mu / rho);
    }

    /** Local gravity as a function of altitude. */
    public double gravity(double z) {
        double r = EARTH_RADIUS / (EARTH_RADIUS + siteAltitude + z);
        return G0 * r * r;
    }

    /** Local atmospheric state. */
    public record State(double temperature, double pressure, double density,
                        double speedOfSound, double kinematicViscosity) { }
}
