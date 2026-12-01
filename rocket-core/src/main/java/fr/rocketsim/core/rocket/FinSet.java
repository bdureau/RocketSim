package fr.rocketsim.core.rocket;

import static fr.rocketsim.core.i18n.I18n.tr;

/**
 * Set of trapezoidal fins (elliptical and free-form fins are converted into
 * an equivalent trapezoid with the same area and span).
 * xTop = root leading edge.
 */
public final class FinSet extends RocketComponent {
    public enum CrossSection { SQUARE, ROUNDED, AIRFOIL }

    private int count = 3;
    private double rootChord, tipChord, span, sweep;
    private double thickness = 0.003;
    private double cantDeg = 0;
    private CrossSection crossSection = CrossSection.SQUARE;
    private double bodyRadius = 0.02;

    public FinSet(String name) {
        super(name);
        density = 680;
    }

    public double getFinArea() { return 0.5 * (rootChord + tipChord) * span; }

    /** Centroid of one fin: {x from the root leading edge, y from the root}. */
    public double[] getCentroid() {
        double cr = rootChord, ct = tipChord, s = span;
        double sum = cr + ct;
        if (sum <= 0) return new double[]{0, 0};
        double x = sweep * (cr + 2 * ct) / (3 * sum) + (cr * cr + cr * ct + ct * ct) / (3 * sum);
        double y = s * (cr + 2 * ct) / (3 * sum);
        return new double[]{x, y};
    }

    /** Length of the mid-chord line (Barrowman). */
    public double getMidChordLength() {
        double dx = sweep + tipChord / 2 - rootChord / 2;
        return Math.hypot(span, dx);
    }

    /** Sweep angle of the mid-chord line (rad). */
    public double getMidChordSweep() {
        return Math.atan2(sweep + tipChord / 2 - rootChord / 2, span);
    }

    public double getMeanChord() { return span > 0 ? getFinArea() / span : rootChord; }

    @Override
    public boolean isExternal() { return true; }

    @Override
    protected double computeMass() { return count * density * thickness * getFinArea(); }

    @Override
    protected double computeCgLocal() { return getCentroid()[0]; }

    @Override
    protected double computeIxx() {
        double mFin = density * thickness * getFinArea();
        double rc = bodyRadius + getCentroid()[1];
        return count * (mFin * rc * rc + mFin * span * span / 18.0);
    }

    @Override
    protected double computeIyyLocal() {
        double mFin = density * thickness * getFinArea();
        double rc = bodyRadius + getCentroid()[1];
        double chord = getMeanChord();
        // Sum of y² over the fins = N rc²/2 for N >= 3 evenly spaced fins
        return count * mFin * chord * chord / 12.0 + count * mFin * rc * rc / 2.0;
    }

    @Override
    protected double getEquivalentRadius() { return bodyRadius + span / 2; }

    public int getCount() { return count; }
    public void setCount(int c) { this.count = c; }
    public double getRootChord() { return rootChord; }
    public void setRootChord(double v) { rootChord = v; length = v; }
    public double getTipChord() { return tipChord; }
    public void setTipChord(double v) { tipChord = v; }
    public double getSpan() { return span; }
    public void setSpan(double v) { span = v; }
    public double getSweep() { return sweep; }
    public void setSweep(double v) { sweep = v; }
    public double getThickness() { return thickness; }
    public void setThickness(double v) { thickness = v; }
    public double getCantDeg() { return cantDeg; }
    public void setCantDeg(double v) { cantDeg = v; }
    public CrossSection getCrossSection() { return crossSection; }
    public void setCrossSection(CrossSection c) { crossSection = c; }
    public double getBodyRadius() { return bodyRadius; }
    public void setBodyRadius(double r) { bodyRadius = r; }

    @Override
    public String getTypeName() { return tr("type.fins"); }
}
