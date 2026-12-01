package fr.rocketsim.core.rocket;

/**
 * Masse ponctuelle / cylindrique : composant de masse, avionique, parachute,
 * sangle, banderole, cardan TVC, servos, batterie...
 */
public final class MassObject extends RocketComponent {
    private double mass;
    private double radius = 0.01;
    private final String kindLabel;

    public MassObject(String name, String kindLabel, double mass, double length, double radius) {
        super(name);
        this.kindLabel = kindLabel;
        this.mass = mass;
        this.length = length;
        this.radius = radius;
    }

    @Override
    protected double computeMass() { return mass; }

    @Override
    protected double computeCgLocal() { return length / 2; }

    @Override
    protected double computeIxx() { return 0.5 * mass * radius * radius; }

    @Override
    protected double computeIyyLocal() { return mass * (3 * radius * radius + length * length) / 12.0; }

    @Override
    protected double getEquivalentRadius() { return radius; }

    public void setMass(double m) { this.mass = m; }
    public double getRadius() { return radius; }
    public void setRadius(double r) { this.radius = r; }

    @Override
    public String getTypeName() { return fr.rocketsim.core.i18n.I18n.trOr("kind." + kindLabel, kindLabel); }
}
