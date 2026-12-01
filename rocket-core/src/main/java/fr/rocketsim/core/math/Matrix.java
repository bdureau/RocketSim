package fr.rocketsim.core.math;

import java.util.Arrays;

/**
 * Matrice dense minimaliste (double précision) suffisante pour les solveurs
 * LQR / Riccati de petite dimension (2 à 6 états).
 * <p>
 * Choix d'implémentation : aucune dépendance externe afin que le module
 * rocket-core reste 100 % Java pur et directement portable sous Android.
 * L'API est volontairement proche de EJML SimpleMatrix pour permettre une
 * substitution ultérieure si des systèmes de grande dimension sont nécessaires.
 */
public final class Matrix {
    private final int rows, cols;
    private final double[] d;

    public Matrix(int rows, int cols) {
        this.rows = rows;
        this.cols = cols;
        this.d = new double[rows * cols];
    }

    public Matrix(double[][] data) {
        this(data.length, data[0].length);
        for (int i = 0; i < rows; i++)
            for (int j = 0; j < cols; j++) set(i, j, data[i][j]);
    }

    public static Matrix identity(int n) {
        Matrix m = new Matrix(n, n);
        for (int i = 0; i < n; i++) m.set(i, i, 1);
        return m;
    }

    public static Matrix diag(double... v) {
        Matrix m = new Matrix(v.length, v.length);
        for (int i = 0; i < v.length; i++) m.set(i, i, v[i]);
        return m;
    }

    public static Matrix column(double... v) {
        Matrix m = new Matrix(v.length, 1);
        for (int i = 0; i < v.length; i++) m.set(i, 0, v[i]);
        return m;
    }

    public int rows() { return rows; }
    public int cols() { return cols; }
    public double get(int i, int j) { return d[i * cols + j]; }
    public void set(int i, int j, double v) { d[i * cols + j] = v; }

    public Matrix copy() {
        Matrix m = new Matrix(rows, cols);
        System.arraycopy(d, 0, m.d, 0, d.length);
        return m;
    }

    public Matrix plus(Matrix o) {
        check(o.rows == rows && o.cols == cols);
        Matrix m = new Matrix(rows, cols);
        for (int i = 0; i < d.length; i++) m.d[i] = d[i] + o.d[i];
        return m;
    }

    public Matrix minus(Matrix o) {
        check(o.rows == rows && o.cols == cols);
        Matrix m = new Matrix(rows, cols);
        for (int i = 0; i < d.length; i++) m.d[i] = d[i] - o.d[i];
        return m;
    }

    public Matrix scale(double s) {
        Matrix m = new Matrix(rows, cols);
        for (int i = 0; i < d.length; i++) m.d[i] = d[i] * s;
        return m;
    }

    public Matrix mult(Matrix o) {
        check(cols == o.rows);
        Matrix m = new Matrix(rows, o.cols);
        for (int i = 0; i < rows; i++)
            for (int k = 0; k < cols; k++) {
                double a = get(i, k);
                if (a == 0) continue;
                for (int j = 0; j < o.cols; j++) m.d[i * o.cols + j] += a * o.get(k, j);
            }
        return m;
    }

    public Matrix transpose() {
        Matrix m = new Matrix(cols, rows);
        for (int i = 0; i < rows; i++)
            for (int j = 0; j < cols; j++) m.set(j, i, get(i, j));
        return m;
    }

    /** Extraction d'un bloc [r0, r0+nr) x [c0, c0+nc). */
    public Matrix block(int r0, int c0, int nr, int nc) {
        Matrix m = new Matrix(nr, nc);
        for (int i = 0; i < nr; i++)
            for (int j = 0; j < nc; j++) m.set(i, j, get(r0 + i, c0 + j));
        return m;
    }

    public void setBlock(int r0, int c0, Matrix b) {
        for (int i = 0; i < b.rows; i++)
            for (int j = 0; j < b.cols; j++) set(r0 + i, c0 + j, b.get(i, j));
    }

    /** Inversion par Gauss-Jordan avec pivot partiel. */
    public Matrix invert() {
        check(rows == cols);
        int n = rows;
        Matrix a = copy();
        Matrix inv = identity(n);
        for (int c = 0; c < n; c++) {
            int p = c;
            double best = Math.abs(a.get(c, c));
            for (int r = c + 1; r < n; r++) {
                double v = Math.abs(a.get(r, c));
                if (v > best) { best = v; p = r; }
            }
            if (best < 1e-300) throw new ArithmeticException("Matrice singulière");
            a.swapRows(c, p);
            inv.swapRows(c, p);
            double piv = a.get(c, c);
            for (int j = 0; j < n; j++) {
                a.set(c, j, a.get(c, j) / piv);
                inv.set(c, j, inv.get(c, j) / piv);
            }
            for (int r = 0; r < n; r++) {
                if (r == c) continue;
                double f = a.get(r, c);
                if (f == 0) continue;
                for (int j = 0; j < n; j++) {
                    a.set(r, j, a.get(r, j) - f * a.get(c, j));
                    inv.set(r, j, inv.get(r, j) - f * inv.get(c, j));
                }
            }
        }
        return inv;
    }

    /** Déterminant par élimination de Gauss. */
    public double determinant() {
        check(rows == cols);
        int n = rows;
        Matrix a = copy();
        double det = 1;
        for (int c = 0; c < n; c++) {
            int p = c;
            for (int r = c + 1; r < n; r++)
                if (Math.abs(a.get(r, c)) > Math.abs(a.get(p, c))) p = r;
            if (Math.abs(a.get(p, c)) < 1e-300) return 0;
            if (p != c) { a.swapRows(c, p); det = -det; }
            double piv = a.get(c, c);
            det *= piv;
            for (int r = c + 1; r < n; r++) {
                double f = a.get(r, c) / piv;
                for (int j = c; j < n; j++) a.set(r, j, a.get(r, j) - f * a.get(c, j));
            }
        }
        return det;
    }

    /**
     * Résolution A·X = B. Si A est rectangulaire (sur-déterminée), résolution
     * au sens des moindres carrés via les équations normales.
     */
    public Matrix solve(Matrix b) {
        if (rows == cols) return invert().mult(b);
        Matrix at = transpose();
        return at.mult(this).invert().mult(at.mult(b));
    }

    public double normFrobenius() {
        double s = 0;
        for (double v : d) s += v * v;
        return Math.sqrt(s);
    }

    private void swapRows(int a, int b) {
        if (a == b) return;
        for (int j = 0; j < cols; j++) {
            double t = get(a, j);
            set(a, j, get(b, j));
            set(b, j, t);
        }
    }

    private static void check(boolean ok) {
        if (!ok) throw new IllegalArgumentException("Dimensions incompatibles");
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < rows; i++) {
            double[] r = Arrays.copyOfRange(d, i * cols, (i + 1) * cols);
            sb.append(Arrays.toString(r)).append('\n');
        }
        return sb.toString();
    }
}
