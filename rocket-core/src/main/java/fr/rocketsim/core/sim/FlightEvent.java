package fr.rocketsim.core.sim;

/** Événement de vol horodaté. */
public record FlightEvent(Type type, double t, double altitude, double speed, String detail) {
    public enum Type {
        IGNITION("Allumage"), LIFTOFF("Décollage"), RAIL_EXIT("Sortie de rampe"), MAX_Q("Pression dynamique max"),
        BURNOUT("Extinction moteur"), INSTABILITY("Perte de stabilité"), APOGEE("Apogée"),
        GROUND_HIT("Impact sol"), TIMEOUT("Fin de simulation");

        public final String label;

        Type(String label) { this.label = label; }
    }

    @Override
    public String toString() {
        return String.format("t = %7.3f s  %-24s z = %8.1f m  V = %6.1f m/s  %s", t, type.label, altitude, speed,
                detail == null ? "" : detail);
    }
}
