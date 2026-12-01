package fr.rocketsim.core.rocket;

import static fr.rocketsim.core.i18n.I18n.tr;

/** Tube de corps cylindrique (peut aussi être un tube porte-moteur externe). */
public final class BodyTube extends AxisymmetricComponent implements MotorMountable {
    private boolean motorMount;
    private double motorOverhang;

    public BodyTube(String name) {
        super(name);
    }

    public double getRadius() { return aftRadius; }

    public void setRadius(double r) {
        foreRadius = r;
        aftRadius = r;
    }

    @Override
    public double radiusAt(double x) { return aftRadius; }

    public double getInnerRadius() { return Math.max(0, aftRadius - thickness); }

    @Override
    public boolean isMotorMount() { return motorMount; }
    @Override
    public void setMotorMount(boolean b) { this.motorMount = b; }
    @Override
    public double getMotorOverhang() { return motorOverhang; }
    @Override
    public void setMotorOverhang(double o) { this.motorOverhang = o; }
    @Override
    public double getMountInnerRadius() { return getInnerRadius(); }

    @Override
    public String getTypeName() { return tr("type.tube"); }
}
