package fr.rocketsim.core.actuator;

import static fr.rocketsim.core.i18n.I18n.tr;

/** Mode de contrôle actif. */
public enum ControlMode {
    /** Aucun contrôle actif (vol passif, référence). */
    NONE,
    /** Cardan moteur 2 axes (tangage / lacet). Roulis non contrôlable. */
    TVC,
    /** 4 gouvernes / canards mobiles : tangage, lacet et roulis. */
    FINS,
    /** TVC pour tangage/lacet + gouvernes (tangage/lacet/roulis, relais après extinction). */
    HYBRID;

    public boolean hasTvc() { return this == TVC || this == HYBRID; }
    public boolean hasFins() { return this == FINS || this == HYBRID; }

    @Override
    public String toString() { return tr("mode." + name()); }
}
