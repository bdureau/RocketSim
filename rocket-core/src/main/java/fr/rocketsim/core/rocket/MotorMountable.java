package fr.rocketsim.core.rocket;

/** Composant pouvant recevoir le moteur (tube interne ou tube de corps). */
public interface MotorMountable {
    boolean isMotorMount();
    void setMotorMount(boolean b);
    double getMotorOverhang();
    void setMotorOverhang(double o);
    double getMountInnerRadius();
    double getXTop();
    double getXBottom();
}
