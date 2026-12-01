package fr.rocketsim.core.sim;

/** Simulation observer (desktop UI, Android, export...). */
public interface TelemetryListener {
    void onFrame(TelemetryFrame frame);

    default void onEvent(FlightEvent event) { }

    default void onFinished(SimulationResult result) { }
}
