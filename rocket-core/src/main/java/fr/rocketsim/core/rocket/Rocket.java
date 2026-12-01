package fr.rocketsim.core.rocket;

import java.util.ArrayList;
import java.util.List;

/**
 * Modèle de fusée : liste ordonnée des composants externes de premier niveau
 * (ogive, tubes, transitions) portant leurs sous-composants.
 */
public final class Rocket {
    private String name = "Fusée";
    private final List<RocketComponent> sections = new ArrayList<>();
    private final List<String> warnings = new ArrayList<>();
    private String motorDesignationHint;
    private String sourceFile = "";

    public void addSection(RocketComponent c) { sections.add(c); }
    public List<RocketComponent> getSections() { return sections; }

    /** Tous les composants (parcours en profondeur). */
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

    /** Rayon de référence = rayon maximal du corps (référence Barrowman). */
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

    /** Rayon extérieur du corps à la position absolue x (0 hors du corps). */
    public double bodyRadiusAt(double x) {
        for (RocketComponent c : sections) {
            if (c instanceof AxisymmetricComponent a && x >= c.getXTop() && x <= c.getXBottom())
                return a.radiusAt(x - c.getXTop());
        }
        return 0;
    }

    /** Support moteur désigné (le plus en arrière si plusieurs). */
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
        sb.append("Fusée : ").append(name).append(String.format("  (L = %.3f m, Ø ref = %.1f mm, masse sèche = %.1f g)%n",
                getLength(), getReferenceRadius() * 2000, getDryMass() * 1000));
        for (RocketComponent c : getAllComponents()) {
            int depth = 0;
            for (RocketComponent p = c.getParent(); p != null; p = p.getParent()) depth++;
            sb.append("  ".repeat(depth + 1)).append(c).append('\n');
        }
        for (String w : warnings) sb.append("  ⚠ ").append(w).append('\n');
        return sb.toString();
    }
}
