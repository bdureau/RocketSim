package fr.rocketsim.core.math;

/**
 * Quaternion unitaire immuable (w, x, y, z) représentant la rotation
 * repère corps -> repère inertiel : v_inertiel = q ⊗ v_corps ⊗ q*.
 * <p>
 * L'utilisation des quaternions évite le blocage de cardan (gimbal lock)
 * lors des basculements complets de la fusée (perte de stabilité, tonneau).
 */
public final class Quaternion {
    public static final Quaternion IDENTITY = new Quaternion(1, 0, 0, 0);

    public final double w, x, y, z;

    public Quaternion(double w, double x, double y, double z) {
        this.w = w;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    /** Rotation d'angle {@code angle} (rad) autour de l'axe {@code axis}. */
    public static Quaternion fromAxisAngle(Vec3 axis, double angle) {
        Vec3 a = axis.normalized();
        double s = Math.sin(angle / 2);
        return new Quaternion(Math.cos(angle / 2), a.x * s, a.y * s, a.z * s);
    }

    /** Plus petite rotation amenant le vecteur unitaire {@code from} sur {@code to}. */
    public static Quaternion fromTwoVectors(Vec3 from, Vec3 to) {
        Vec3 f = from.normalized(), t = to.normalized();
        double d = f.dot(t);
        if (d > 1 - 1e-12) return IDENTITY;
        if (d < -1 + 1e-12) {
            Vec3 axis = Math.abs(f.x) < 0.9 ? f.cross(Vec3.X) : f.cross(Vec3.Y);
            return fromAxisAngle(axis, Math.PI);
        }
        Vec3 c = f.cross(t);
        return new Quaternion(1 + d, c.x, c.y, c.z).normalized();
    }

    public Quaternion mul(Quaternion o) {
        return new Quaternion(
                w * o.w - x * o.x - y * o.y - z * o.z,
                w * o.x + x * o.w + y * o.z - z * o.y,
                w * o.y - x * o.z + y * o.w + z * o.x,
                w * o.z + x * o.y - y * o.x + z * o.w);
    }

    public Quaternion conj() { return new Quaternion(w, -x, -y, -z); }

    public Quaternion add(Quaternion o) { return new Quaternion(w + o.w, x + o.x, y + o.y, z + o.z); }

    public Quaternion scale(double s) { return new Quaternion(w * s, x * s, y * s, z * s); }

    public double norm() { return Math.sqrt(w * w + x * x + y * y + z * z); }

    public Quaternion normalized() {
        double n = norm();
        return n < 1e-15 ? IDENTITY : scale(1.0 / n);
    }

    /** Rotation corps -> inertiel. */
    public Vec3 rotate(Vec3 v) {
        // v' = v + 2w (u×v) + 2 u×(u×v), u = (x,y,z)
        Vec3 u = new Vec3(x, y, z);
        Vec3 t = u.cross(v).mul(2);
        return v.add(t.mul(w)).add(u.cross(t));
    }

    /** Rotation inverse inertiel -> corps. */
    public Vec3 rotateInverse(Vec3 v) {
        return conj().rotate(v);
    }

    /**
     * Dérivée temporelle q̇ = ½ q ⊗ (0, ω) avec ω exprimée dans le repère corps.
     */
    public Quaternion derivative(Vec3 omegaBody) {
        return mul(new Quaternion(0, omegaBody.x, omegaBody.y, omegaBody.z)).scale(0.5);
    }

    /** Matrice de rotation 3x3 (ligne par ligne) corps -> inertiel. */
    public double[] toMatrix() {
        double ww = w * w, xx = x * x, yy = y * y, zz = z * z;
        return new double[]{
                ww + xx - yy - zz, 2 * (x * y - w * z), 2 * (x * z + w * y),
                2 * (x * y + w * z), ww - xx + yy - zz, 2 * (y * z - w * x),
                2 * (x * z - w * y), 2 * (y * z + w * x), ww - xx - yy + zz};
    }

    @Override
    public String toString() {
        return String.format("[%.5f, %.5f, %.5f, %.5f]", w, x, y, z);
    }
}
