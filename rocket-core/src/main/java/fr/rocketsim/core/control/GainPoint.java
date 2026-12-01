package fr.rocketsim.core.control;

/**
 * Gain scheduling point: linearised model θ̈ = a·θ + c·θ̇ + b·δ at the
 * operating point and equivalent PID gains.
 * <p>
 * Gain units: δ (rad) per rad of error for Kp, per rad·s for Ki,
 * per rad/s for Kd. As these are angle ratios, the same values apply
 * when error and command are expressed in degrees.
 */
public record GainPoint(
        double t, double velocity, double altitude, double mach, double dynPressure,
        double thrust, double mass, double iyy, double ixx, double cgX, double cpX, double staticMarginCal,
        double a, double c, double b, double bRoll,
        double kp, double ki, double kd, double kpRoll, double kdRoll,
        double naturalFreq, double damping, double phaseMarginDeg, double gainMarginDb, double delayMarginMs,
        boolean controllable, boolean rollControllable, boolean closedLoopStable, String note) {

    /** Linear interpolation of the gains between two points. */
    public static GainPoint lerp(GainPoint p, GainPoint q, double u) {
        u = Math.max(0, Math.min(1, u));
        return new GainPoint(
                l(p.t, q.t, u), l(p.velocity, q.velocity, u), l(p.altitude, q.altitude, u), l(p.mach, q.mach, u),
                l(p.dynPressure, q.dynPressure, u), l(p.thrust, q.thrust, u), l(p.mass, q.mass, u),
                l(p.iyy, q.iyy, u), l(p.ixx, q.ixx, u), l(p.cgX, q.cgX, u), l(p.cpX, q.cpX, u),
                l(p.staticMarginCal, q.staticMarginCal, u), l(p.a, q.a, u), l(p.c, q.c, u), l(p.b, q.b, u),
                l(p.bRoll, q.bRoll, u), l(p.kp, q.kp, u), l(p.ki, q.ki, u), l(p.kd, q.kd, u),
                l(p.kpRoll, q.kpRoll, u), l(p.kdRoll, q.kdRoll, u), l(p.naturalFreq, q.naturalFreq, u),
                l(p.damping, q.damping, u), l(p.phaseMarginDeg, q.phaseMarginDeg, u),
                l(p.gainMarginDb, q.gainMarginDb, u), l(p.delayMarginMs, q.delayMarginMs, u),
                u < 0.5 ? p.controllable : q.controllable, u < 0.5 ? p.rollControllable : q.rollControllable,
                u < 0.5 ? p.closedLoopStable : q.closedLoopStable, u < 0.5 ? p.note : q.note);
    }

    private static double l(double a, double b, double u) { return a + (b - a) * u; }
}
