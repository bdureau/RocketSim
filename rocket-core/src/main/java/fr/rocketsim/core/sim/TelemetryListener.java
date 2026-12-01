package fr.rocketsim.core.sim;

/** Observateur de la simulation (UI desktop, Android, export...). */
public interface TelemetryListener {
    void onFrame(TelemetryFrame frame);

    default void onEvent(FlightEvent event) { }

    default void onFinished(SimulationResult result) { }
}
