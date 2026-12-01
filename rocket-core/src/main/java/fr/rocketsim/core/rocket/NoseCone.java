package fr.rocketsim.core.rocket;

import static fr.rocketsim.core.i18n.I18n.tr;

/** Ogive (pointe en x = 0 local, base de rayon aftRadius). */
public final class NoseCone extends AxisymmetricComponent {
    private Shape shape = Shape.OGIVE;
    private double shapeParameter = 1.0;

    public NoseCone(String name) {
        super(name);
        foreRadius = 0;
    }

    @Override
    public double radiusAt(double x) {
        return shape.radius(x, length, aftRadius, shapeParameter);
    }

    public Shape getShape() { return shape; }
    public void setShape(Shape s) { this.shape = s; }
    public double getShapeParameter() { return shapeParameter; }
    public void setShapeParameter(double p) { this.shapeParameter = p; }

    @Override
    public String getTypeName() { return tr("type.nose"); }
}
