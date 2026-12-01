package fr.rocketsim.core.motor;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Base de moteurs embarquée + moteurs importés par l'utilisateur.
 * <p>
 * <b>Important :</b> les moteurs "Long Burn" pré-chargés sont des courbes
 * <i>synthétiques approximatives</i> (impulsion totale, temps de combustion
 * et masses d'ordre de grandeur correct, forme typique d'un bloc à combustion
 * frontale). Ils servent à démarrer une étude ; pour un dimensionnement réel
 * il faut importer le fichier .eng / .rse officiel depuis thrustcurve.org
 * (bouton "Importer" ou {@link ThrustCurveClient}).
 */
public final class MotorDatabase {
    private final List<Motor> motors = new ArrayList<>();

    public MotorDatabase() {
        loadEmbedded();
    }

    private void loadEmbedded() {
        // fabricant, désignation, Ø mm, L mm, impulsion N.s, temps de combustion s, m_prop kg, m_tot kg, retards
        add("AeroTech", "F10", 29, 93, 77, 7.4, 0.0407, 0.0829, "4-6-8");
        add("AeroTech", "G8ST", 29, 124, 101, 12.5, 0.062, 0.115, "P");
        add("AeroTech", "H13ST", 29, 194, 190, 15.0, 0.115, 0.205, "P");
        add("AeroTech", "I49N", 38, 250, 400, 8.4, 0.215, 0.390, "P");
        add("Cesaroni", "Pro29-LB (générique)", 29, 152, 110, 6.0, 0.060, 0.150, "P");
        add("Cesaroni", "Pro38-LB (générique)", 38, 203, 300, 7.0, 0.170, 0.330, "P");
    }

    /**
     * Construit une courbe de combustion longue typique : pic d'allumage
     * (~2,2 x Fmoy à 0,25 s), plateau légèrement dégressif puis queue de
     * combustion, normalisée pour respecter l'impulsion totale demandée.
     */
    private void add(String mfg, String code, double diaMm, double lenMm, double impulse, double tb,
                     double prop, double tot, String delays) {
        int n = 60;
        double[] t = new double[n];
        double[] g = new double[n];
        double tPeak = Math.min(0.25, 0.04 * tb);
        for (int i = 0; i < n; i++) {
            double tau;
            if (i < 6) tau = tPeak * 2.0 * i / 6.0;                     // raffinement au démarrage
            else tau = 2 * tPeak + (tb - 2 * tPeak) * (i - 6) / (n - 7.0);
            t[i] = Math.min(tau, tb);
            double x = t[i] / tb;
            double spike = 1.4 * Math.exp(-Math.pow((t[i] - tPeak) / (0.6 * tPeak + 1e-3), 2));
            double plateau = (1.05 - 0.25 * x) * (t[i] < tPeak ? t[i] / tPeak : 1);
            double tail = x > 0.92 ? Math.max(0, (1 - x) / 0.08) : 1;
            g[i] = (spike + plateau) * tail;
        }
        g[n - 1] = 0;
        double s = 0;
        for (int i = 1; i < n; i++) s += 0.5 * (g[i] + g[i - 1]) * (t[i] - t[i - 1]);
        double k = impulse / s;
        for (int i = 0; i < n; i++) g[i] *= k;
        motors.add(new Motor(mfg, code, diaMm / 1000, lenMm / 1000, prop, tot, delays, t, g, null, true,
                "Base embarquée (approximation)"));
    }

    public List<Motor> getAll() { return Collections.unmodifiableList(motors); }

    public void addMotor(Motor m) {
        motors.removeIf(x -> x.getDesignation().equalsIgnoreCase(m.getDesignation())
                && x.getManufacturer().equalsIgnoreCase(m.getManufacturer()));
        motors.add(m);
    }

    /** Recherche tolérante : "F10", "AeroTech F10", "F10-4"... */
    public Optional<Motor> find(String query) {
        if (query == null) return Optional.empty();
        String q = query.toLowerCase(Locale.ROOT).replace("aerotech", "").replace("cesaroni", "").trim();
        String qBase = q.split("[-\\s]")[0];
        // Priorité aux moteurs importés (non approximatifs)
        Optional<Motor> exact = motors.stream().filter(m -> !m.isApproximate())
                .filter(m -> m.getDesignation().toLowerCase(Locale.ROOT).startsWith(qBase)).findFirst();
        if (exact.isPresent()) return exact;
        return motors.stream()
                .filter(m -> m.getDesignation().toLowerCase(Locale.ROOT).startsWith(qBase)
                        || m.getDisplayName().toLowerCase(Locale.ROOT).contains(q))
                .findFirst();
    }

    /** Import d'un fichier local .eng ou .rse. */
    public List<Motor> importFile(File f) throws IOException {
        try (InputStream in = new FileInputStream(f)) {
            List<Motor> list = load(in, f.getName());
            list.forEach(this::addMotor);
            return list;
        }
    }

    public static List<Motor> load(InputStream in, String name) throws IOException {
        String lower = name.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".rse") || lower.endsWith(".xml")) return RseParser.parse(in, name);
        return EngParser.parse(in, name);
    }
}
