package fr.rocketsim.core.rocket;

import static fr.rocketsim.core.i18n.I18n.tr;

import java.util.ArrayList;
import java.util.List;

/**
 * Rocket model: ordered list of the first-level external components
 * (nose cone, tubes, transitions) holding their sub-components.
 */
public final class Rocket {
    private String name = tr("rocket.defaultName");
    private final List<RocketComponent> sections = new ArrayList<>();
    private final List<String> warnings = new ArrayList<>();
    private String motorDesignationHint;
    private String sourceFile = "";

    public void addSection(RocketComponent c) { sections.add(c); }
    public List<RocketComponent> getSections() { return sections; }

    /** All components (depth-first traversal). */
    public List<RocketComponent> getAllComponents() {
        List<RocketComponent> out = new ArrayList<>();
        for (RocketComponent c : sections) c.collect(out);
        return out;
    }

    public double getLength() {
        double max = 0;
        for (RocketComponent c : sections) max = Math.max(max, c.getXBottom());
        return max;
    }

    /** Reference radius = maximum body radius (Barrowman reference). */
    public double getReferenceRadius() {
        double r = 0;
        for (RocketComponent c : getAllComponents())
            if (c instanceof AxisymmetricComponent a) r = Math.max(r, a.getMaxRadius());
        return r > 0 ? r : 0.01;
    }

    public double getReferenceArea() {
        double r = getReferenceRadius();
        return Math.PI * r * r;
    }

    /** Outer body radius at absolute position x (0 outside the body). */
    public double bodyRadiusAt(double x) {
        for (RocketComponent c : sections) {
            if (c instanceof AxisymmetricComponent a && x >= c.getXTop() && x <= c.getXBottom())
                return a.radiusAt(x - c.getXTop());
        }
        return 0;
    }

    /** Designated motor mount (the aftmost one if there are several). */
    public MotorMountable getMotorMount() {
        MotorMountable best = null;
        for (RocketComponent c : getAllComponents()) {
            if (c instanceof MotorMountable m && m.isMotorMount()) {
                if (best == null || m.getXBottom() > best.getXBottom()) best = m;
            }
        }
        return best;
    }

    public List<FinSet> getFinSets() {
        List<FinSet> l = new ArrayList<>();
        for (RocketComponent c : getAllComponents()) if (c instanceof FinSet f) l.add(f);
        return l;
    }

    public double getDryMass() {
        double m = 0;
        for (RocketComponent c : getAllComponents()) m += c.getMass();
        return m;
    }

    public String getName() { return name; }
    public void setName(String n) { this.name = n; }
    public List<String> getWarnings() { return warnings; }
    public void warn(String w) { warnings.add(w); }
    public String getMotorDesignationHint() { return motorDesignationHint; }
    public void setMotorDesignationHint(String s) { this.motorDesignationHint = s; }
    public String getSourceFile() { return sourceFile; }
    public void setSourceFile(String s) { this.sourceFile = s; }

    public String describe() {
        StringBuilder sb = new StringBuilder();
        sb.append(tr("rocket.describe", name, getLength(), getReferenceRadius() * 2000, getDryMass() * 1000)).append('\n');
        for (RocketComponent c : getAllComponents()) {
            int depth = 0;
            for (RocketComponent p = c.getParent(); p != null; p = p.getParent()) depth++;
            sb.append("  ".repeat(depth + 1)).append(c).append('\n');
        }
        for (String w : warnings) sb.append("  ⚠ ").append(w).append('\n');
        return sb.toString();
    }
}
