package fr.rocketsim.core.env;

import fr.rocketsim.core.math.Vec3;

import java.util.Random;

/**
 * Wind model: constant mean wind (with optional altitude profile),
 * Dryden turbulence (MIL-F-8785C, low altitude) and discrete "1-cos" gust.
 * <p>
 * ENU inertial frame: x = East, y = North, z = Up. The returned wind is the
 * velocity of the air mass (m/s) in this frame.
 */
public final class WindModel {
    /** Mean speed (m/s) measured at 10 m (or at ground level without a profile). */
    private final double meanSpeed;
    /** Direction the wind comes from, in degrees (0 = North, 90 = East, meteorological convention). */
    private final double fromDirectionDeg;
    /** Enables the wind gradient (1/7 power law). */
    private final boolean powerLawProfile;
    /** Turbulence intensity σ (m/s); 0 = disabled. */
    private final double turbulenceSigma;
    /** Discrete gust: amplitude (m/s), start time and duration (s). */
    private final double gustAmplitude, gustStart, gustDuration;

    private final Random rng;
    // Dryden filter states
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

    /** Horizontal unit vector the wind blows towards. */
    private Vec3 towardDirection() {
        double rad = Math.toRadians(fromDirectionDeg + 180);
        return new Vec3(Math.sin(rad), Math.cos(rad), 0);
    }

    /** Mean wind at altitude z (without turbulence). */
    public Vec3 mean(double z) {
        double v = meanSpeed;
        if (powerLawProfile) v = meanSpeed * Math.pow(Math.max(z, 0.5) / 10.0, 1.0 / 7.0);
        return towardDirection().mul(v);
    }

    /**
     * Updates the turbulence filters (called once per time step by the simulator,
     * outside the RK4 sub-steps so that the wind field stays "frozen" during the step).
     */
    public void step(double t, double z, double airspeed) {
        if (turbulenceSigma <= 0) { lastT = t; return; }
        if (Double.isNaN(lastT)) { lastT = t; return; }
        double dt = t - lastT;
        lastT = t;
        if (dt <= 0) return;
        double V = Math.max(airspeed, 5.0);
        double h = Math.max(z, 3.0) * 3.28084;               // in feet for MIL-F-8785C
        double hc = Math.min(h, 1000);
        double Lw = hc / 3.28084;                            // m
        double Lu = hc / Math.pow(0.177 + 0.000823 * hc, 1.2) / 3.28084;
        double sigmaW = turbulenceSigma;
        double sigmaU = sigmaW / Math.pow(0.177 + 0.000823 * hc, 0.4);
        // Longitudinal (first order): exact discretisation of a Gauss-Markov process
        double aU = Math.exp(-V * dt / Lu);
        uState = aU * uState + sigmaU * Math.sqrt(1 - aU * aU) * rng.nextGaussian();
        // Lateral / vertical (second order approximated by two cascaded first-order filters)
        double aV = Math.exp(-V * dt / Lu);
        vState1 = aV * vState1 + sigmaU * Math.sqrt(1 - aV * aV) * rng.nextGaussian();
        vState2 = aV * vState2 + (1 - aV) * vState1 * 1.2;
        double aW = Math.exp(-V * dt / Lw);
        wState1 = aW * wState1 + sigmaW * Math.sqrt(1 - aW * aW) * rng.nextGaussian();
        wState2 = aW * wState2 + (1 - aW) * wState1 * 1.2;
    }

    /** Total wind velocity (mean + turbulence + gust) at time t and altitude z. */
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
