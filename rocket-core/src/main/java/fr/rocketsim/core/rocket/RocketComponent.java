package fr.rocketsim.core.rocket;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Component of the rocket tree. All axial positions are absolute, measured
 * from the nose tip, positive aftwards (OpenRocket convention). SI units.
 */
public abstract class RocketComponent {
    protected String name;
    /** Absolute position of the front edge of the component (m). */
    protected double xTop;
    protected double length;
    /** Material density (kg/m³ bulk, kg/m² surface or kg/m line, depending on the component). */
    protected double density = 680;
    protected String materialName = "";

    // Overrides coming from OpenRocket / RockSim
    protected Double massOverride;
    protected Double cgOverride;           // relative to xTop
    protected boolean overrideSubcomponents;

    protected RocketComponent parent;
    protected final List<RocketComponent> children = new ArrayList<>();

    protected RocketComponent(String name) {
        this.name = name;
    }

    // ---------------------------------------------------------------- local mass properties

    /** Mass computed from geometry and material (kg). */
    protected abstract double computeMass();

    /** Computed CG, relative to xTop (m). */
    protected abstract double computeCgLocal();

    /** Roll moment of inertia about the longitudinal axis (kg.m²) for the computed mass. */
    protected abstract double computeIxx();

    /** Transverse moment of inertia about the own CG (kg.m²) for the computed mass. */
    protected abstract double computeIyyLocal();

    /** true if the component is exposed to the airflow (aerodynamics). */
    public boolean isExternal() { return false; }

    public double getMass() {
        if (isMassZeroedByParent()) return 0;
        if (massOverride != null) return massOverride;
        return computeMass();
    }

    private boolean isMassZeroedByParent() {
        RocketComponent p = parent;
        while (p != null) {
            if (p.overrideSubcomponents && p.massOverride != null) return true;
            p = p.parent;
        }
        return false;
    }

    /** Absolute position of the own CG. */
    public double getCgX() {
        if (cgOverride != null) return xTop + cgOverride;
        return xTop + computeCgLocal();
    }

    /** Inertia scale factor when the mass is overridden. */
    private double inertiaScale() {
        double mc = computeMass();
        double m = getMass();
        if (mc <= 1e-12) return 0;
        return m / mc;
    }

    public double getIxx() {
        double s = inertiaScale();
        if (s == 0 && getMass() > 0) {
            // Mass overridden on a component without geometry: equivalent solid cylinder
            double r = getEquivalentRadius();
            return 0.5 * getMass() * r * r;
        }
        return computeIxx() * s;
    }

    public double getIyyLocal() {
        double s = inertiaScale();
        if (s == 0 && getMass() > 0) {
            double r = getEquivalentRadius();
            return getMass() * (3 * r * r + length * length) / 12.0;
        }
        return computeIyyLocal() * s;
    }

    /** Radius used for the inertia approximations (by default the parent radius). */
    protected double getEquivalentRadius() {
        RocketComponent p = parent;
        while (p != null) {
            if (p instanceof AxisymmetricComponent a) return a.getMaxRadius() * 0.7;
            p = p.parent;
        }
        return 0.01;
    }

    // ---------------------------------------------------------------- arbre

    public void addChild(RocketComponent c) {
        c.parent = this;
        children.add(c);
    }

    public List<RocketComponent> getChildren() { return Collections.unmodifiableList(children); }
    public RocketComponent getParent() { return parent; }

    /** Depth-first traversal (this component included). */
    public void collect(List<RocketComponent> out) {
        out.add(this);
        for (RocketComponent c : children) c.collect(out);
    }

    // ---------------------------------------------------------------- accesseurs

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public double getXTop() { return xTop; }
    public void setXTop(double xTop) { this.xTop = xTop; }
    public double getLength() { return length; }
    public void setLength(double length) { this.length = length; }
    public double getXBottom() { return xTop + length; }
    public double getDensity() { return density; }
    public void setDensity(double density) { this.density = density; }
    public String getMaterialName() { return materialName; }
    public void setMaterialName(String m) { this.materialName = m; }
    public Double getMassOverride() { return massOverride; }
    public void setMassOverride(Double m) { this.massOverride = m; }
    public void setCgOverride(Double cg) { this.cgOverride = cg; }
    public void setOverrideSubcomponents(boolean b) { this.overrideSubcomponents = b; }

    public abstract String getTypeName();

    @Override
    public String toString() {
        return String.format("%-14s %-22s x=%.4f L=%.4f m=%.2f g  CG=%.4f", getTypeName(), name, xTop, length,
                getMass() * 1000, getCgX());
    }
}
