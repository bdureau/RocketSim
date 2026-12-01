package fr.rocketsim.core.rocket;

import static fr.rocketsim.core.i18n.I18n.tr;

/** Transition (épaulement ou rétreint / boat-tail). */
public final class Transition extends AxisymmetricComponent {
    private Shape shape = Shape.CONICAL;
    private double shapeParameter = 0;

    public Transition(String name) {
        super(name);
    }

    @Override
    public double radiusAt(double x) {
        double dr = Math.abs(aftRadius - foreRadius);
        if (dr < 1e-9 || length <= 0) return foreRadius;
        if (aftRadius >= foreRadius) {
            return foreRadius + shape.radius(x, length, dr, shapeParameter);
        }
        return aftRadius + shape.radius(length - x, length, dr, shapeParameter);
    }

    public Shape getShape() { return shape; }
    public void setShape(Shape s) { this.shape = s; }
    public void setShapeParameter(double p) { this.shapeParameter = p; }

    @Override
    public String getTypeName() { return tr("type.transition"); }
}
