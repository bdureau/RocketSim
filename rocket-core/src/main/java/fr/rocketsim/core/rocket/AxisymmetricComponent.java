package fr.rocketsim.core.rocket;

/**
 * Composant de révolution externe (ogive, tube, transition) : intégration
 * numérique du profil r(x) pour la masse (coque mince), le CG, les inerties,
 * le volume, la surface mouillée et la surface projetée (aérodynamique).
 */
public abstract class AxisymmetricComponent extends RocketComponent {
    protected static final int SLICES = 120;

    protected double foreRadius;
    protected double aftRadius;
    protected double thickness = 0.001;
    protected boolean filled = false;
    protected boolean foreRadiusAuto, aftRadiusAuto;

    // Épaulements (shoulders) : contribuent à la masse, pas à l'aérodynamique
    protected double aftShoulderLength, aftShoulderRadius, aftShoulderThickness;
    protected double foreShoulderLength, foreShoulderRadius, foreShoulderThickness;

    private double[] cache; // m, cg, Ixx, IyyAboutTop
    private double cacheKey = Double.NaN;

    protected AxisymmetricComponent(String name) {
        super(name);
    }

    @Override
    public boolean isExternal() { return true; }

    /** Rayon extérieur à la distance locale x ∈ [0, length]. */
    public abstract double radiusAt(double x);

    public double getMaxRadius() { return Math.max(foreRadius, aftRadius); }

    private double key() {
        return foreRadius * 1e6 + aftRadius * 1e3 + length + thickness * 7 + density * 1e-3
                + aftShoulderLength * 13 + foreShoulderLength * 17 + (filled ? 0.5 : 0);
    }

    private double[] integrate() {
        double k = key();
        if (cache != null && k == cacheKey) return cache;
        double m = 0, mx = 0, ixx = 0, iyyTop = 0;
        double dx = length / SLICES;
        for (int i = 0; i < SLICES; i++) {
            double x0 = i * dx, x1 = x0 + dx, xm = x0 + dx / 2;
            double r0 = radiusAt(x0), r1 = radiusAt(x1), r = radiusAt(xm);
            double dm;
            double ixxSlice;
            if (filled) {
                dm = density * Math.PI * r * r * dx;
                ixxSlice = 0.5 * dm * r * r;
            } else {
                double t = Math.min(thickness, r);
                double ds = Math.hypot(dx, r1 - r0);
                double rIn = Math.max(r - t, 0);
                // anneau de coque mince : section = π(r² - rIn²) projetée sur la génératrice
                dm = density * Math.PI * (r * r - rIn * rIn) * ds;
                ixxSlice = 0.5 * dm * (r * r + rIn * rIn);
            }
            m += dm;
            mx += dm * xm;
            ixx += ixxSlice;
            iyyTop += dm * (xm * xm) + ixxSlice / 2;
        }
        // Épaulement arrière (cylindre creux derrière le composant)
        if (aftShoulderLength > 0 && aftShoulderRadius > 0) {
            double[] s = tubeProps(aftShoulderRadius, aftShoulderThickness, aftShoulderLength, density);
            double xc = length + aftShoulderLength / 2;
            m += s[0];
            mx += s[0] * xc;
            ixx += s[1];
            iyyTop += s[2] + s[0] * xc * xc;
        }
        if (foreShoulderLength > 0 && foreShoulderRadius > 0) {
            double[] s = tubeProps(foreShoulderRadius, foreShoulderThickness, foreShoulderLength, density);
            double xc = -foreShoulderLength / 2;
            m += s[0];
            mx += s[0] * xc;
            ixx += s[1];
            iyyTop += s[2] + s[0] * xc * xc;
        }
        cache = new double[]{m, m > 0 ? mx / m : length / 2, ixx, iyyTop};
        cacheKey = k;
        return cache;
    }

    /** {masse, Ixx, Iyy autour du CG} d'un tube creux. */
    static double[] tubeProps(double ro, double t, double len, double rho) {
        double ri = Math.max(0, ro - t);
        double m = rho * Math.PI * (ro * ro - ri * ri) * len;
        double ixx = 0.5 * m * (ro * ro + ri * ri);
        double iyy = m * (3 * (ro * ro + ri * ri) + len * len) / 12.0;
        return new double[]{m, ixx, iyy};
    }

    @Override
    protected double computeMass() { return integrate()[0]; }

    @Override
    protected double computeCgLocal() { return integrate()[1]; }

    @Override
    protected double computeIxx() { return integrate()[2]; }

    @Override
    protected double computeIyyLocal() {
        double[] c = integrate();
        return Math.max(0, c[3] - c[0] * c[1] * c[1]);
    }

    // ---------------------------------------------------------------- géométrie aérodynamique

    /** Volume intérieur au profil extérieur (m³). */
    public double getVolume() {
        double v = 0, dx = length / SLICES;
        for (int i = 0; i < SLICES; i++) {
            double r = radiusAt((i + 0.5) * dx);
            v += Math.PI * r * r * dx;
        }
        return v;
    }

    /** Surface projetée latérale (2 r dx) et son centroïde local. */
    public double[] getPlanform() {
        double a = 0, ax = 0, dx = length / SLICES;
        for (int i = 0; i < SLICES; i++) {
            double xm = (i + 0.5) * dx;
            double da = 2 * radiusAt(xm) * dx;
            a += da;
            ax += da * xm;
        }
        return new double[]{a, a > 0 ? ax / a : length / 2};
    }

    /** Surface mouillée (m²). */
    public double getWettedArea() {
        double s = 0, dx = length / SLICES;
        for (int i = 0; i < SLICES; i++) {
            double r0 = radiusAt(i * dx), r1 = radiusAt((i + 1) * dx);
            s += Math.PI * (r0 + r1) * Math.hypot(dx, r1 - r0);
        }
        return s;
    }

    public double getForeRadius() { return foreRadius; }
    public void setForeRadius(double r) { this.foreRadius = r; }
    public double getAftRadius() { return aftRadius; }
    public void setAftRadius(double r) { this.aftRadius = r; }
    public double getThickness() { return thickness; }
    public void setThickness(double t) { this.thickness = t; }
    public void setFilled(boolean f) { this.filled = f; }
    public boolean isForeRadiusAuto() { return foreRadiusAuto; }
    public void setForeRadiusAuto(boolean a) { this.foreRadiusAuto = a; }
    public boolean isAftRadiusAuto() { return aftRadiusAuto; }
    public void setAftRadiusAuto(boolean a) { this.aftRadiusAuto = a; }

    public void setAftShoulder(double len, double radius, double thick) {
        this.aftShoulderLength = len;
        this.aftShoulderRadius = radius;
        this.aftShoulderThickness = thick;
    }

    public void setForeShoulder(double len, double radius, double thick) {
        this.foreShoulderLength = len;
        this.foreShoulderRadius = radius;
        this.foreShoulderThickness = thick;
    }
}
