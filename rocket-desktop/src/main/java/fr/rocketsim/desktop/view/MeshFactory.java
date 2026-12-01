package fr.rocketsim.desktop.view;

import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.MeshView;
import javafx.scene.shape.TriangleMesh;
import javafx.scene.transform.Affine;

/**
 * Generation of simple meshes in the rocket body frame
 * (x axis = longitudinal axis, towards the nose).
 */
public final class MeshFactory {
    private MeshFactory() { }

    public static PhongMaterial material(Color c) {
        PhongMaterial m = new PhongMaterial(c);
        m.setSpecularColor(c.brighter());
        m.setSpecularPower(32);
        return m;
    }

    /** Surface of revolution about the x axis: profile (x_i, r_i). */
    public static MeshView revolve(double[] xs, double[] rs, int segments, Color color) {
        TriangleMesh mesh = new TriangleMesh();
        int n = xs.length;
        for (int i = 0; i < n; i++) {
            for (int s = 0; s < segments; s++) {
                double a = 2 * Math.PI * s / segments;
                mesh.getPoints().addAll((float) xs[i], (float) (rs[i] * Math.cos(a)), (float) (rs[i] * Math.sin(a)));
            }
        }
        mesh.getTexCoords().addAll(0, 0);
        for (int i = 0; i < n - 1; i++) {
            for (int s = 0; s < segments; s++) {
                int s2 = (s + 1) % segments;
                int p00 = i * segments + s, p01 = i * segments + s2;
                int p10 = (i + 1) * segments + s, p11 = (i + 1) * segments + s2;
                mesh.getFaces().addAll(p00, 0, p10, 0, p11, 0);
                mesh.getFaces().addAll(p00, 0, p11, 0, p01, 0);
                // back faces (mesh visible from both sides)
                mesh.getFaces().addAll(p00, 0, p11, 0, p10, 0);
                mesh.getFaces().addAll(p00, 0, p01, 0, p11, 0);
            }
        }
        MeshView mv = new MeshView(mesh);
        mv.setMaterial(material(color));
        return mv;
    }

    /** Solid cylinder along x, from x0 to x1. */
    public static MeshView cylinderX(double x0, double x1, double r, int segments, Color color) {
        return revolve(new double[]{x0, x0, x1, x1}, new double[]{0, r, r, 0}, segments, color);
    }

    /** Trapezoidal plate (fin) in the (x, y) plane, thickness along z. */
    public static MeshView finPlate(double rootLeX, double root, double tip, double sweep, double span,
                                    double r0, double thick, Color color) {
        TriangleMesh m = new TriangleMesh();
        double h = thick / 2;
        // 4 corners (x, y): root leading edge, root trailing edge, tip trailing edge, tip leading edge
        double[][] c = {
                {rootLeX, r0}, {rootLeX - root, r0}, {rootLeX - sweep - tip, r0 + span}, {rootLeX - sweep, r0 + span}};
        for (double z : new double[]{-h, h})
            for (double[] p : c) m.getPoints().addAll((float) p[0], (float) p[1], (float) z);
        m.getTexCoords().addAll(0, 0);
        int[][] quads = {{0, 1, 2, 3}, {7, 6, 5, 4}, {0, 4, 5, 1}, {1, 5, 6, 2}, {2, 6, 7, 3}, {3, 7, 4, 0}};
        for (int[] q : quads) {
            m.getFaces().addAll(q[0], 0, q[1], 0, q[2], 0, q[0], 0, q[2], 0, q[3], 0);
            m.getFaces().addAll(q[0], 0, q[2], 0, q[1], 0, q[0], 0, q[3], 0, q[2], 0);
        }
        MeshView mv = new MeshView(m);
        mv.setMaterial(material(color));
        return mv;
    }

    /** Unit arrow along +x (shaft + cone), to be oriented with {@link #alignX}. */
    public static Group arrow(Color color) {
        double shaft = 0.78, rs = 0.025, rh = 0.07;
        MeshView body = revolve(new double[]{0, 0, shaft, shaft, 1.0},
                new double[]{0, rs, rs, rh, 0}, 16, color);
        return new Group(body);
    }

    /**
     * Affine transform placing the local +x axis on direction {@code (dx,dy,dz)} with
     * length {@code len} and origin at {@code (ox,oy,oz)}.
     */
    public static void alignX(Affine a, double ox, double oy, double oz, double dx, double dy, double dz, double len) {
        alignX(a, ox, oy, oz, dx, dy, dz, len, len);
    }

    /** Variant with an independent transverse scale ({@code cross}): constant arrow thickness. */
    public static void alignX(Affine a, double ox, double oy, double oz, double dx, double dy, double dz,
                              double len, double cross) {
        double n = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (n < 1e-12 || len <= 1e-9) {
            a.setToTransform(0, 0, 0, ox, 0, 0, 0, oy, 0, 0, 0, oz);
            return;
        }
        dx /= n; dy /= n; dz /= n;
        // Orthonormal basis (d, u, w)
        double ux, uy, uz;
        if (Math.abs(dx) < 0.9) { ux = 0; uy = -dz; uz = dy; } else { ux = dz; uy = 0; uz = -dx; }
        double un = Math.sqrt(ux * ux + uy * uy + uz * uz);
        ux /= un; uy /= un; uz /= un;
        double wx = dy * uz - dz * uy, wy = dz * ux - dx * uz, wz = dx * uy - dy * ux;
        double s = len, c = cross;
        a.setToTransform(dx * s, ux * c, wx * c, ox, dy * s, uy * c, wy * c, oy, dz * s, uz * c, wz * c, oz);
    }
}
