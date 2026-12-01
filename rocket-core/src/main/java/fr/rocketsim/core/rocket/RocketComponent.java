package fr.rocketsim.core.rocket;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Composant de l'arbre fusée. Toutes les positions axiales sont absolues,
 * mesurées depuis la pointe de l'ogive, positives vers l'arrière (convention
 * OpenRocket). Unités SI.
 */
public abstract class RocketComponent {
    protected String name;
    /** Position absolue du bord avant du composant (m). */
    protected double xTop;
    protected double length;
    /** Densité du matériau (kg/m³ volumique, kg/m² surfacique ou kg/m linéique selon le composant). */
    protected double density = 680;
    protected String materialName = "";

    // Surcharges issues d'OpenRocket / RockSim
    protected Double massOverride;
    protected Double cgOverride;           // relatif à xTop
    protected boolean overrideSubcomponents;

    protected RocketComponent parent;
    protected final List<RocketComponent> children = new ArrayList<>();

    protected RocketComponent(String name) {
        this.name = name;
    }

    // ---------------------------------------------------------------- propriétés massiques locales

    /** Masse calculée à partir de la géométrie et du matériau (kg). */
    protected abstract double computeMass();

    /** CG calculé, relatif à xTop (m). */
    protected abstract double computeCgLocal();

    /** Moment d'inertie de roulis autour de l'axe longitudinal (kg.m²) pour la masse calculée. */
    protected abstract double computeIxx();

    /** Moment d'inertie transversal autour du CG propre (kg.m²) pour la masse calculée. */
    protected abstract double computeIyyLocal();

    /** true si le composant est exposé à l'écoulement (aérodynamique). */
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

    /** Position absolue du CG propre. */
    public double getCgX() {
        if (cgOverride != null) return xTop + cgOverride;
        return xTop + computeCgLocal();
    }

    /** Facteur d'échelle d'inertie si la masse est surchargée. */
    private double inertiaScale() {
        double mc = computeMass();
        double m = getMass();
        if (mc <= 1e-12) return 0;
        return m / mc;
    }

    public double getIxx() {
        double s = inertiaScale();
        if (s == 0 && getMass() > 0) {
            // Masse surchargée sur un composant sans géométrie : cylindre plein équivalent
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

    /** Rayon utilisé pour les approximations d'inertie (par défaut celui du parent). */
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

    /** Parcours en profondeur (ce composant inclus). */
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
