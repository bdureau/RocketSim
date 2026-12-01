package fr.rocketsim.core.sim;

import static fr.rocketsim.core.i18n.I18n.tr;

/** Time-stamped flight event. */
public record FlightEvent(Type type, double t, double altitude, double speed, String detail) {
    public enum Type {
        IGNITION, LIFTOFF, RAIL_EXIT, MAX_Q, BURNOUT, INSTABILITY, APOGEE, GROUND_HIT, TIMEOUT;

        /** Label translated into the current language. */
        public String label() { return tr("event." + name()); }
    }

    @Override
    public String toString() {
        return String.format("t = %7.3f s  %-24s z = %8.1f m  V = %6.1f m/s  %s", t, type.label(), altitude, speed,
                detail == null ? "" : detail);
    }
}
