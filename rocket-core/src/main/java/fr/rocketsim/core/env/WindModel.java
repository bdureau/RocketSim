package fr.rocketsim.core.env;

import fr.rocketsim.core.math.Vec3;

import java.util.Random;

/**
 * Modèle de vent : vent moyen constant (avec profil logarithmique optionnel),
 * turbulence de Dryden (MIL-F-8785C, basse altitude) et rafale discrète "1-cos".
 * <p>
 * Repère inertiel ENU : x = Est, y = Nord, z = Haut. Le vent renvoyé est la
 * vitesse de la masse d'air (m/s) dans ce repère.
 */
public final class WindModel {
    /** Vitesse moyenne (m/s) mesurée à 10 m (ou au sol si pas de profil). */
    private final double meanSpeed;
    /** Direction d'où vient le vent, en degrés (0 = Nord, 90 = Est, convention météo). */
    private final double fromDirectionDeg;
    /** Active le gradient de vent (loi puissance 1/7). */
    private final boolean powerLawProfile;
    /** Intensité de turbulence σ (m/s) ; 0 = désactivée. */
    private final double turbulenceSigma;
    /** Rafale discrète : amplitude (m/s), instant de début et durée (s). */
    private final double gustAmplitude, gustStart, gustDuration;

    private final Random rng;
    // États des filtres de Dryden
    private double uState, vState1, vState2, wState1, wState2;
    private double lastT = Double.NaN;

    public WindModel(double meanSpeed, double fromDirectionDeg, boolean powerLawProfile,
                     double turbulenceSigma, double gustAmplitude, double gustStart,
                     double gustDuration, long seed) {
        this.meanSpeed = meanSpeed;
        this.fromDirectionDeg = fromDirectionDeg;
        this.powerLawProfile = powerLawProfile;
        this.turbulenceSigma = turbulenceSigma;
        this.gustAmplitude = gustAmplitude;
        this.gustStart = gustStart;
        this.gustDuration = gustDuration;
        this.rng = new Random(seed);
    }

    public static WindModel calm() {
        return new WindModel(0, 0, false, 0, 0, 0, 0, 1);
    }

    /** Vecteur unitaire horizontal vers lequel souffle le vent. */
    private Vec3 towardDirection() {
        double rad = Math.toRadians(fromDirectionDeg + 180);
        return new Vec3(Math.sin(rad), Math.cos(rad), 0);
    }

    /** Vent moyen à l'altitude z (sans turbulence). */
    public Vec3 mean(double z) {
        double v = meanSpeed;
        if (powerLawProfile) v = meanSpeed * Math.pow(Math.max(z, 0.5) / 10.0, 1.0 / 7.0);
        return towardDirection().mul(v);
    }

    /**
     * Mise à jour des filtres de turbulence (appelée une fois par pas de temps
     * par le simulateur, en dehors des sous-étapes RK4 pour garder un champ
     * de vent "gelé" pendant le pas).
     */
    public void step(double t, double z, double airspeed) {
        if (turbulenceSigma <= 0) { lastT = t; return; }
        if (Double.isNaN(lastT)) { lastT = t; return; }
        double dt = t - lastT;
        lastT = t;
        if (dt <= 0) return;
        double V = Math.max(airspeed, 5.0);
        double h = Math.max(z, 3.0) * 3.28084;               // en pieds pour MIL-F-8785C
        double hc = Math.min(h, 1000);
        double Lw = hc / 3.28084;                            // m
        double Lu = hc / Math.pow(0.177 + 0.000823 * hc, 1.2) / 3.28084;
        double sigmaW = turbulenceSigma;
        double sigmaU = sigmaW / Math.pow(0.177 + 0.000823 * hc, 0.4);
        // Longitudinal (1er ordre) : discrétisation exacte d'un processus de Gauss-Markov
        double aU = Math.exp(-V * dt / Lu);
        uState = aU * uState + sigmaU * Math.sqrt(1 - aU * aU) * rng.nextGaussian();
        // Latéral / vertical (2e ordre approximé par deux filtres 1er ordre en cascade)
        double aV = Math.exp(-V * dt / Lu);
        vState1 = aV * vState1 + sigmaU * Math.sqrt(1 - aV * aV) * rng.nextGaussian();
        vState2 = aV * vState2 + (1 - aV) * vState1 * 1.2;
        double aW = Math.exp(-V * dt / Lw);
        wState1 = aW * wState1 + sigmaW * Math.sqrt(1 - aW * aW) * rng.nextGaussian();
        wState2 = aW * wState2 + (1 - aW) * wState1 * 1.2;
    }

    /** Vitesse totale du vent (moyen + turbulence + rafale) à l'instant t et l'altitude z. */
    public Vec3 at(double t, double z) {
        Vec3 dir = towardDirection();
        Vec3 w = mean(z);
        if (turbulenceSigma > 0) {
            Vec3 lateral = new Vec3(-dir.y, dir.x, 0);
            w = w.add(dir.mul(uState)).add(lateral.mul(vState2 + 0.5 * vState1)).add(new Vec3(0, 0, wState2 * 0.5));
        }
        if (gustAmplitude != 0 && gustDuration > 0 && t >= gustStart && t <= gustStart + gustDuration) {
            double g = 0.5 * gustAmplitude * (1 - Math.cos(2 * Math.PI * (t - gustStart) / gustDuration));
            Vec3 lateral = new Vec3(-dir.y, dir.x, 0);
            w = w.add(lateral.mul(g));
        }
        if (z < 0) w = Vec3.ZERO;
        return w;
    }

    public double getMeanSpeed() { return meanSpeed; }
    public double getTurbulenceSigma() { return turbulenceSigma; }
}
