package fr.rocketsim.core.sim;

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
        sb.append(String.format("Apogée              : %.1f m à t = %.2f s%n", apogee, apogeeTime));
        sb.append(String.format("Vitesse max         : %.1f m/s (Mach %.2f), q max = %.0f Pa, a max = %.1f g%n",
                maxSpeed, maxMach, maxQ, maxAcceleration / 9.80665));
        sb.append(String.format("Sortie de rampe     : %.1f m/s%n", railExitSpeed));
        sb.append(String.format("Extinction moteur   : t = %.2f s, z = %.1f m, V = %.1f m/s%n", burnoutTime,
                burnoutAltitude, burnoutSpeed));
        sb.append(String.format("Inclinaison max (propulsé) : %.2f°, braquage TVC max : %.2f°, saturation : %.1f %%%n",
                maxTiltPoweredDeg, maxTvcDeflectionDeg, tvcSaturationFraction * 100));
        if (isStableFlight()) sb.append("Stabilité           : aucune perte de contrôle détectée avant l'apogée\n");
        else sb.append(String.format("PERTE DE STABILITÉ  : t_instable = %.3f s, z_instable = %.1f m (%s)%n",
                instabilityTime, instabilityAltitude, instabilityCause));
        sb.append(String.format("Durée de vol        : %.1f s, distance d'impact : %.0f m%n", flightTime, landingDistance));
        for (String w : warnings) sb.append("⚠ ").append(w).append('\n');
        return sb.toString();
    }
}
