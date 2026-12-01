package fr.rocketsim.core.sim;

import static fr.rocketsim.core.i18n.I18n.tr;

import java.util.ArrayList;
import java.util.List;

/** Synthèse d'une simulation. */
public final class SimulationResult {
    public final List<TelemetryFrame> frames = new ArrayList<>();
    public final List<FlightEvent> events = new ArrayList<>();
    public final List<String> warnings = new ArrayList<>();

    public double apogee, apogeeTime;
    public double maxSpeed, maxMach, maxQ, maxAcceleration;
    public double railExitSpeed = Double.NaN;
    public double burnoutTime = Double.NaN, burnoutAltitude = Double.NaN, burnoutSpeed = Double.NaN;
    /** Instant et altitude de perte de stabilité (NaN si aucune). */
    public double instabilityTime = Double.NaN, instabilityAltitude = Double.NaN;
    public String instabilityCause;
    public double maxTiltPoweredDeg;
    public double maxTvcDeflectionDeg;
    public double tvcSaturationFraction;
    public double flightTime;
    public double landingDistance;
    public boolean cancelled;

    public boolean isStableFlight() { return Double.isNaN(instabilityTime); }

    public String summary() {
        StringBuilder sb = new StringBuilder();
        sb.append(tr("summary.apogee", apogee, apogeeTime)).append('\n');
        sb.append(tr("summary.maxSpeed", maxSpeed, maxMach, maxQ, maxAcceleration / 9.80665)).append('\n');
        sb.append(tr("summary.railExit", railExitSpeed)).append('\n');
        sb.append(tr("summary.burnout", burnoutTime, burnoutAltitude, burnoutSpeed)).append('\n');
        sb.append(tr("summary.tilt", maxTiltPoweredDeg, maxTvcDeflectionDeg, tvcSaturationFraction * 100)).append('\n');
        if (isStableFlight()) sb.append(tr("summary.stable")).append('\n');
        else sb.append(tr("summary.unstable", instabilityTime, instabilityAltitude, instabilityCause)).append('\n');
        sb.append(tr("summary.duration", flightTime, landingDistance)).append('\n');
        for (String w : warnings) sb.append("⚠ ").append(w).append('\n');
        return sb.toString();
    }
}
