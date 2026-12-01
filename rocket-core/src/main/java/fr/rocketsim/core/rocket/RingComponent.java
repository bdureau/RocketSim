package fr.rocketsim.core.rocket;

import static fr.rocketsim.core.i18n.I18n.tr;

/**
 * Composant annulaire générique : tube interne, porte-moteur, bague de centrage,
 * cloison (bulkhead, rayon intérieur nul), coupleur, butée moteur, tube de guidage.
 */
public final class RingComponent extends RocketComponent implements MotorMountable {
    public enum Kind { INNER_TUBE, CENTERING_RING, BULKHEAD, COUPLER, ENGINE_BLOCK, LAUNCH_LUG }

    private final Kind kind;
    private double outerRadius;
    private double innerRadius;
    private boolean outerAuto, innerAuto;
    private boolean motorMount;
    private double motorOverhang;

    public RingComponent(String name, Kind kind) {
        super(name);
        this.kind = kind;
    }

    @Override
    public boolean isExternal() { return kind == Kind.LAUNCH_LUG; }

    @Override
    protected double computeMass() {
        return density * Math.PI * (outerRadius * outerRadius - innerRadius * innerRadius) * length;
    }

    @Override
    protected double computeCgLocal() { return length / 2; }

    @Override
    protected double computeIxx() {
        return 0.5 * computeMass() * (outerRadius * outerRadius + innerRadius * innerRadius);
    }

    @Override
    protected double computeIyyLocal() {
        double m = computeMass();
        return m * (3 * (outerRadius * outerRadius + innerRadius * innerRadius) + length * length) / 12.0;
    }

    @Override
    protected double getEquivalentRadius() { return outerRadius > 0 ? outerRadius : super.getEquivalentRadius(); }

    public Kind getKind() { return kind; }
    public double getOuterRadius() { return outerRadius; }
    public void setOuterRadius(double r) { outerRadius = r; }
    public double getInnerRadius() { return innerRadius; }
    public void setInnerRadius(double r) { innerRadius = r; }
    public boolean isOuterAuto() { return outerAuto; }
    public void setOuterAuto(boolean a) { outerAuto = a; }
    public boolean isInnerAuto() { return innerAuto; }
    public void setInnerAuto(boolean a) { innerAuto = a; }

    @Override
    public boolean isMotorMount() { return motorMount; }
    @Override
    public void setMotorMount(boolean b) { motorMount = b; }
    @Override
    public double getMotorOverhang() { return motorOverhang; }
    @Override
    public void setMotorOverhang(double o) { motorOverhang = o; }
    @Override
    public double getMountInnerRadius() { return innerRadius; }

    @Override
    public String getTypeName() {
        switch (kind) {
            case CENTERING_RING: return tr("type.centeringRing");
            case BULKHEAD: return tr("type.bulkhead");
            case COUPLER: return tr("type.coupler");
            case ENGINE_BLOCK: return tr("type.engineBlock");
            case LAUNCH_LUG: return tr("type.launchLug");
            default: return motorMount ? tr("type.motorMount") : tr("type.innerTube");
        }
    }
}
