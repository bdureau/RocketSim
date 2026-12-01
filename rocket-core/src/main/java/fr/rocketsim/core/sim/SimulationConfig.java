package fr.rocketsim.core.sim;

/** Paramètres d'environnement, d'intégration et de détection de perte de stabilité. */
public final class SimulationConfig {
    // Intégration
    /** Pas physique RK4 (s) : 1 ms = 1 kHz. */
    public double dt = 0.001;
    /** Fréquence de la boucle de contrôle (Hz), représentative de l'ordinateur de bord. */
    public double controlRateHz = 500;
    /** Fréquence d'émission des TelemetryFrame (Hz). */
    public double telemetryRateHz = 100;
    public double maxTime = 300;
    /** Arrêter la simulation à l'apogée (sinon poursuite jusqu'au sol). */
    public boolean stopAtApogee = false;

    // Rampe
    public double railLength = 1.0;
    /** Inclinaison de la rampe par rapport à la verticale (°). */
    public double railAngleDeg = 0.0;
    /** Azimut d'inclinaison de la rampe (° depuis le Nord, sens horaire). */
    public double railAzimuthDeg = 0.0;

    /** Perturbation de sortie de rampe (tip-off) : vitesse de tangage initiale (°/s). */
    public double tipOffRateDegS = 3.0;

    // Site / atmosphère
    public double siteAltitude = 0;
    public double temperatureOffsetK = 0;

    // Vent
    public double windSpeed = 0;
    public double windFromDeg = 270;
    public boolean windProfile = true;
    public double turbulenceSigma = 0.0;
    public double gustAmplitude = 0, gustStart = 1.0, gustDuration = 0.5;
    public long randomSeed = 42;

    // Capteurs
    /** Bruit gyroscopique (°/s RMS) et biais (°/s). */
    public double gyroNoiseDegS = 0.0, gyroBiasDegS = 0.0;

    // Critères de perte de stabilité
    public double instabilityTiltDeg = 25;
    public double instabilityAlphaDeg = 20;
    public double instabilityRateDegS = 360;
    /** Vitesse minimale (m/s) pour évaluer le critère d'incidence (à l'apogée α n'a plus de sens). */
    public double instabilityMinSpeed = 15;

    // Contrôle
    /** Utiliser le séquencement de gains par la vitesse plutôt que par le temps. */
    public boolean scheduleByVelocity = false;
    /** Le contrôleur n'agit qu'après la sortie de rampe. */
    public boolean controlOnlyAfterRail = true;

    public SimulationConfig copy() {
        SimulationConfig c = new SimulationConfig();
        c.dt = dt; c.controlRateHz = controlRateHz; c.telemetryRateHz = telemetryRateHz; c.maxTime = maxTime;
        c.stopAtApogee = stopAtApogee; c.railLength = railLength; c.railAngleDeg = railAngleDeg;
        c.railAzimuthDeg = railAzimuthDeg; c.tipOffRateDegS = tipOffRateDegS; c.siteAltitude = siteAltitude; c.temperatureOffsetK = temperatureOffsetK;
        c.windSpeed = windSpeed; c.windFromDeg = windFromDeg; c.windProfile = windProfile;
        c.turbulenceSigma = turbulenceSigma; c.gustAmplitude = gustAmplitude; c.gustStart = gustStart;
        c.gustDuration = gustDuration; c.randomSeed = randomSeed; c.gyroNoiseDegS = gyroNoiseDegS;
        c.gyroBiasDegS = gyroBiasDegS; c.instabilityTiltDeg = instabilityTiltDeg;
        c.instabilityAlphaDeg = instabilityAlphaDeg; c.instabilityRateDegS = instabilityRateDegS;
        c.instabilityMinSpeed = instabilityMinSpeed; c.scheduleByVelocity = scheduleByVelocity;
        c.controlOnlyAfterRail = controlOnlyAfterRail;
        return c;
    }
}
