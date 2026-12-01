package fr.rocketsim.core.actuator;

/** Mode de contrôle actif. */
public enum ControlMode {
    /** Aucun contrôle actif (vol passif, référence). */
    NONE("Passif (sans contrôle)"),
    /** Cardan moteur 2 axes (tangage / lacet). Roulis non contrôlable. */
    TVC("TVC (cardan moteur)"),
    /** 4 gouvernes / canards mobiles : tangage, lacet et roulis. */
    FINS("Ailerons actifs (gouvernes / canards)"),
    /** TVC pour tangage/lacet + gouvernes (tangage/lacet/roulis, relais après extinction). */
    HYBRID("Hybride TVC + ailerons");

    private final String label;

    ControlMode(String label) { this.label = label; }

    public boolean hasTvc() { return this == TVC || this == HYBRID; }
    public boolean hasFins() { return this == FINS || this == HYBRID; }

    @Override
    public String toString() { return label; }
}
