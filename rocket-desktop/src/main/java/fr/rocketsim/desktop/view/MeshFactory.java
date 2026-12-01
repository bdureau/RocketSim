package fr.rocketsim.desktop.view;

import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.MeshView;
import javafx.scene.shape.TriangleMesh;
import javafx.scene.transform.Affine;

/**
 * Génération de maillages simples dans le repère corps de la fusée
 * (axe x = axe longitudinal, vers l'ogive).
 */
public final class MeshFactory {
    private MeshFactory() { }

    public static PhongMaterial material(Color c) {
        PhongMaterial m = new PhongMaterial(c);
        m.setSpecularColor(c.brighter());
        m.setSpecularPower(32);
        return m;
    }

    /** Surface de révolution autour de l'axe x : profil (x_i, r_i). */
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
                // faces arrière (maillage visible des deux côtés)
                mesh.getFaces().addAll(p00, 0, p11, 0, p10, 0);
                mesh.getFaces().addAll(p00, 0, p01, 0, p11, 0);
            }
        }
        MeshView mv = new MeshView(mesh);
        mv.setMaterial(material(color));
        return mv;
    }

    /** Cylindre plein le long de x, de x0 à x1. */
    public static MeshView cylinderX(double x0, double x1, double r, int segments, Color color) {
        return revolve(new double[]{x0, x0, x1, x1}, new double[]{0, r, r, 0}, segments, color);
    }

    /** Plaque trapézoïdale (aileron) dans le plan (x, y), épaisseur selon z. */
    public static MeshView finPlate(double rootLeX, double root, double tip, double sweep, double span,
                                    double r0, double thick, Color color) {
        TriangleMesh m = new TriangleMesh();
        double h = thick / 2;
        // 4 coins (x, y) : bord d'attaque emplanture, bord de fuite emplanture, bord de fuite saumon, bord d'attaque saumon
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

    /** Flèche unitaire le long de +x (tige + cône), à orienter avec {@link #alignX}. */
    public static Group arrow(Color color) {
        double shaft = 0.78, rs = 0.025, rh = 0.07;
        MeshView body = revolve(new double[]{0, 0, shaft, shaft, 1.0},
                new double[]{0, rs, rs, rh, 0}, 16, color);
        return new Group(body);
    }

    /**
     * Affine plaçant l'axe +x local sur la direction {@code (dx,dy,dz)} avec la
     * longueur {@code len}, l'origine en {@code (ox,oy,oz)}.
     */
    public static void alignX(Affine a, double ox, double oy, double oz, double dx, double dy, double dz, double len) {
        alignX(a, ox, oy, oz, dx, dy, dz, len, len);
    }

    /** Variante avec échelle transversale indépendante ({@code cross}) : épaisseur de flèche constante. */
    public static void alignX(Affine a, double ox, double oy, double oz, double dx, double dy, double dz,
                              double len, double cross) {
        double n = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (n < 1e-12 || len <= 1e-9) {
            a.setToTransform(0, 0, 0, ox, 0, 0, 0, oy, 0, 0, 0, oz);
            return;
        }
        dx /= n; dy /= n; dz /= n;
        // Base orthonormée (d, u, w)
        double ux, uy, uz;
        if (Math.abs(dx) < 0.9) { ux = 0; uy = -dz; uz = dy; } else { ux = dz; uy = 0; uz = -dx; }
        double un = Math.sqrt(ux * ux + uy * uy + uz * uz);
        ux /= un; uy /= un; uz /= un;
        double wx = dy * uz - dz * uy, wy = dz * ux - dx * uz, wz = dx * uy - dy * ux;
        double s = len, c = cross;
        a.setToTransform(dx * s, ux * c, wx * c, ox, dy * s, uy * c, wy * c, oy, dz * s, uz * c, wz * c, oz);
    }
}
