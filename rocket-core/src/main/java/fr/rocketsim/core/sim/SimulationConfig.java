package fr.rocketsim.core.sim;

/** Environment, integration and loss-of-stability detection settings. */
public final class SimulationConfig {
    // Integration
    /** RK4 physics step (s): 1 ms = 1 kHz. */
    public double dt = 0.001;
    /** Control loop frequency (Hz), representative of the on-board computer. */
    public double controlRateHz = 500;
    /** TelemetryFrame emission rate (Hz). */
    public double telemetryRateHz = 100;
    public double maxTime = 300;
    /** Stop the simulation at apogee (otherwise continue down to the ground). */
    public boolean stopAtApogee = false;

    // Rampe
    public double railLength = 1.0;
    /** Launch rail tilt from vertical (°). */
    public double railAngleDeg = 0.0;
    /** Azimuth of the rail tilt (° from North, clockwise). */
    public double railAzimuthDeg = 0.0;

    /** Rail exit disturbance (tip-off): initial pitch rate (°/s). */
    public double tipOffRateDegS = 3.0;

    // Site / atmosphere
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
    /** Gyroscope noise (°/s RMS) and bias (°/s). */
    public double gyroNoiseDegS = 0.0, gyroBiasDegS = 0.0;

    // Loss-of-stability criteria
    public double instabilityTiltDeg = 25;
    public double instabilityAlphaDeg = 20;
    public double instabilityRateDegS = 360;
    /** Minimum speed (m/s) for the angle-of-attack criterion (α is meaningless at apogee). */
    public double instabilityMinSpeed = 15;

    // Control
    /** Schedule the gains by airspeed rather than by time. */
    public boolean scheduleByVelocity = false;
    /** The controller only acts after rail exit. */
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
