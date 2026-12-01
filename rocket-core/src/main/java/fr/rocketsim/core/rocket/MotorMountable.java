package fr.rocketsim.core.rocket;

/** Component that can hold the motor (inner tube or body tube). */
public interface MotorMountable {
    boolean isMotorMount();
    void setMotorMount(boolean b);
    double getMotorOverhang();
    void setMotorOverhang(double o);
    double getMountInnerRadius();
    double getXTop();
    double getXBottom();
}
