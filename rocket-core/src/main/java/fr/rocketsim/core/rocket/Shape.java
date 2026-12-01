package fr.rocketsim.core.rocket;

/**
 * Formes d'ogive / transition (mêmes définitions qu'OpenRocket).
 * {@link #normalized(double, double)} renvoie r/R pour x/L ∈ [0,1].
 */
public enum Shape {
    CONICAL, OGIVE, ELLIPSOID, POWER, PARABOLIC, HAACK;

    /**
     * @param u     position normalisée x/L (0 = pointe)
     * @param param paramètre de forme (ogive : 1 = tangente ; power : exposant ;
     *              parabolic : K ; haack : C, 0 = Von Kármán)
     */
    public double normalized(double u, double param) {
        u = Math.max(0, Math.min(1, u));
        switch (this) {
            case CONICAL:
                return u;
            case OGIVE:
                // L'ogive dépend de l'élancement réel L/R : utiliser radius(x, L, R, param).
                return radius(u * 5, 5, 1, param);
            case ELLIPSOID:
                return Math.sqrt(Math.max(0, 2 * u - u * u));
            case POWER:
                return Math.pow(u, Math.max(param, 1e-3));
            case PARABOLIC:
                return (2 * u - param * u * u) / (2 - param);
            case HAACK: {
                double th = Math.acos(1 - 2 * u);
                double v = (th - Math.sin(2 * th) / 2 + param * Math.pow(Math.sin(th), 3)) / Math.PI;
                return Math.sqrt(Math.max(0, v));
            }
            default:
                return u;
        }
    }

    /** Rayon réel à l'abscisse x pour une longueur L et un rayon de base R. */
    public double radius(double x, double L, double R, double param) {
        if (L <= 0) return R;
        if (this == OGIVE && param >= 0.001) {
            double rho = Math.sqrt((L * L + R * R) * (Math.pow((2 - param) * L, 2) + Math.pow(param * R, 2))
                    / (4 * Math.pow(param * R, 2)));
            double l = L / param;
            double y0 = Math.sqrt(Math.max(0, rho * rho - l * l));
            double v = Math.sqrt(Math.max(0, rho * rho - (l - x) * (l - x))) - y0;
            return Math.max(0, Math.min(R, v));
        }
        return R * normalized(x / L, param);
    }

    public static Shape fromOpenRocket(String s) {
        if (s == null) return OGIVE;
        switch (s.trim().toLowerCase()) {
            case "conical": return CONICAL;
            case "ellipsoid": return ELLIPSOID;
            case "power": return POWER;
            case "parabolic": return PARABOLIC;
            case "haack": return HAACK;
            default: return OGIVE;
        }
    }

    /** Codes RockSim : 0 conique, 1 ogive, 2 parabolique, 3 elliptique, 4 power, 5 parabolic series, 6 Haack. */
    public static Shape fromRockSim(int code) {
        switch (code) {
            case 0: return CONICAL;
            case 2: return PARABOLIC;
            case 3: return ELLIPSOID;
            case 4: return POWER;
            case 5: return PARABOLIC;
            case 6: return HAACK;
            default: return OGIVE;
        }
    }
}
