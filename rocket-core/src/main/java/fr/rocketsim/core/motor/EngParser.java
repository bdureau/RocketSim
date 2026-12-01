package fr.rocketsim.core.motor;

import static fr.rocketsim.core.i18n.I18n.tr;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Parseur du format RASP (.eng).
 * <pre>
 * ; commentaire
 * F10 29 93 4-6-8 0.0407 0.0829 AeroTech
 *    0.026 26.24
 *    ...
 * ;
 * </pre>
 * Diamètre et longueur en mm, masses en kg. Un fichier peut contenir plusieurs moteurs.
 */
public final class EngParser {

    private EngParser() { }

    public static List<Motor> parse(InputStream in, String sourceName) throws IOException {
        List<Motor> motors = new ArrayList<>();
        BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        String line;
        String[] header = null;
        List<double[]> pts = new ArrayList<>();
        while ((line = br.readLine()) != null) {
            String l = line.trim();
            if (l.isEmpty()) continue;
            if (l.startsWith(";")) {
                if (header != null && !pts.isEmpty()) {
                    motors.add(build(header, pts, sourceName));
                    header = null;
                    pts.clear();
                }
                continue;
            }
            int sc = l.indexOf(';');
            if (sc >= 0) l = l.substring(0, sc).trim();
            String[] tok = l.split("\\s+");
            if (header == null) {
                if (tok.length < 7) throw new IOException(tr("err.raspHeader", line));
                header = tok;
            } else {
                // Nouvel en-tête (le précédent moteur est terminé) ?
                if (tok.length >= 7 && !isNumber(tok[0])) {
                    if (!pts.isEmpty()) motors.add(build(header, pts, sourceName));
                    header = tok;
                    pts.clear();
                    continue;
                }
                if (tok.length >= 2) {
                    pts.add(new double[]{Double.parseDouble(tok[0]), Double.parseDouble(tok[1])});
                }
            }
        }
        if (header != null && !pts.isEmpty()) motors.add(build(header, pts, sourceName));
        if (motors.isEmpty()) throw new IOException(tr("err.noMotorIn", sourceName));
        return motors;
    }

    private static boolean isNumber(String s) {
        try {
            Double.parseDouble(s);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static Motor build(String[] h, List<double[]> pts, String src) {
        // Suppression des points dupliqués ou non croissants
        List<double[]> clean = new ArrayList<>();
        for (double[] p : pts) {
            if (clean.isEmpty() || p[0] > clean.get(clean.size() - 1)[0]) clean.add(p);
        }
        double[] t = new double[clean.size()];
        double[] f = new double[clean.size()];
        for (int i = 0; i < clean.size(); i++) {
            t[i] = clean.get(i)[0];
            f[i] = clean.get(i)[1];
        }
        String designation = h[0];
        double dia = Double.parseDouble(h[1]) / 1000.0;
        double len = Double.parseDouble(h[2]) / 1000.0;
        String delays = h[3];
        double prop = Double.parseDouble(h[4]);
        double tot = Double.parseDouble(h[5]);
        StringBuilder mfg = new StringBuilder(h[6]);
        for (int i = 7; i < h.length; i++) mfg.append(' ').append(h[i]);
        return new Motor(mfg.toString(), designation, dia, len, prop, tot, delays, t, f, null, false, src);
    }

    /** Sérialisation au format RASP (export / cache local). */
    public static String toEng(Motor m) {
        StringBuilder sb = new StringBuilder();
        sb.append("; ").append(m.getDisplayName()).append(" - exported by RocketSim\n");
        sb.append(String.format(java.util.Locale.ROOT, "%s %.0f %.0f %s %.5f %.5f %s%n",
                m.getDesignation().replace(' ', '_'), m.getDiameter() * 1000, m.getLength() * 1000,
                m.getDelays() == null || m.getDelays().isBlank() ? "0" : m.getDelays(),
                m.getPropellantMass(), m.getTotalMass(), m.getManufacturer().replace(' ', '_')));
        double[] t = m.getTimePoints(), f = m.getThrustPoints();
        for (int i = 0; i < t.length; i++) {
            if (i == 0 && t[i] == 0 && f[i] == 0) continue;
            sb.append(String.format(java.util.Locale.ROOT, "   %.4f %.3f%n", t[i], f[i]));
        }
        sb.append(";\n");
        return sb.toString();
    }
}
