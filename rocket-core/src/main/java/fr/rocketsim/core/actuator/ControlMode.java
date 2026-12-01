package fr.rocketsim.core.actuator;

import static fr.rocketsim.core.i18n.I18n.tr;

/** Active control mode. */
public enum ControlMode {
    /** No active control (passive flight, reference). */
    NONE,
    /** 2-axis gimballed motor (pitch / yaw). Roll not controllable. */
    TVC,
    /** 4 movable fins / canards: pitch, yaw and roll. */
    FINS,
    /** TVC for pitch/yaw + fins (pitch/yaw/roll, take over after burnout). */
    HYBRID;

    public boolean hasTvc() { return this == TVC || this == HYBRID; }
    public boolean hasFins() { return this == FINS || this == HYBRID; }

    @Override
    public String toString() { return tr("mode." + name()); }
}
