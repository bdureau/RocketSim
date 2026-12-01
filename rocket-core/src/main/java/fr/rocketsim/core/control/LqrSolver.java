package fr.rocketsim.core.control;

import static fr.rocketsim.core.i18n.I18n.tr;

import fr.rocketsim.core.math.Matrix;

/**
 * Continuous-time linear quadratic regulator (LQR).
 * <p>
 * Solves the algebraic Riccati equation AᵀP + PA - PBR⁻¹BᵀP + Q = 0 with the
 * matrix sign function method (Newton iteration on the Hamiltonian matrix,
 * with determinant scaling), robust for small systems and requiring only a
 * matrix inversion.
 * Optimal gain: K = R⁻¹BᵀP, control u = -K·x.
 */
public final class LqrSolver {
    private LqrSolver() { }

    public static Matrix solveCare(Matrix A, Matrix B, Matrix Q, Matrix R) {
        int n = A.rows();
        Matrix Rinv = R.invert();
        Matrix G = B.mult(Rinv).mult(B.transpose());
        Matrix H = new Matrix(2 * n, 2 * n);
        H.setBlock(0, 0, A);
        H.setBlock(0, n, G.scale(-1));
        H.setBlock(n, 0, Q.scale(-1));
        H.setBlock(n, n, A.transpose().scale(-1));

        Matrix Z = H.copy();
        for (int it = 0; it < 100; it++) {
            Matrix Zi = Z.invert();
            double det = Math.abs(Z.determinant());
            double c = det > 0 && Double.isFinite(det) ? Math.pow(det, -1.0 / (2 * n)) : 1.0;
            Matrix Zn = Z.scale(c).plus(Zi.scale(1.0 / c)).scale(0.5);
            double diff = Zn.minus(Z).normFrobenius() / Math.max(1e-30, Zn.normFrobenius());
            Z = Zn;
            if (diff < 1e-12) break;
        }
        Matrix W11 = Z.block(0, 0, n, n), W12 = Z.block(0, n, n, n);
        Matrix W21 = Z.block(n, 0, n, n), W22 = Z.block(n, n, n, n);
        Matrix I = Matrix.identity(n);
        Matrix M = new Matrix(2 * n, n);
        M.setBlock(0, 0, W12);
        M.setBlock(n, 0, W22.plus(I));
        Matrix N = new Matrix(2 * n, n);
        N.setBlock(0, 0, W11.plus(I));
        N.setBlock(n, 0, W21);
        Matrix P = M.solve(N.scale(-1));
        // Symmetrisation
        P = P.plus(P.transpose()).scale(0.5);
        double res = residual(A, G, Q, P);
        if (!Double.isFinite(res) || res > 1e-6 * Math.max(1, Q.normFrobenius())) {
            // Alternative sign convention depending on the normalisation of sign(H)
            Matrix P2 = M.solve(N);
            P2 = P2.plus(P2.transpose()).scale(0.5);
            double res2 = residual(A, G, Q, P2);
            if (Double.isFinite(res2) && res2 < res) { P = P2; res = res2; }
        }
        if (!Double.isFinite(res) || res > 1e-4 * Math.max(1, Q.normFrobenius() + P.normFrobenius()))
            throw new ArithmeticException(tr("err.riccati", res));
        return P;
    }

    private static double residual(Matrix A, Matrix G, Matrix Q, Matrix P) {
        Matrix r = A.transpose().mult(P).plus(P.mult(A)).minus(P.mult(G).mult(P)).plus(Q);
        return r.normFrobenius();
    }

    /** Gain LQR K = R⁻¹BᵀP. */
    public static Matrix gain(Matrix A, Matrix B, Matrix Q, Matrix R) {
        Matrix P = solveCare(A, B, Q, R);
        return R.invert().mult(B.transpose()).mult(P);
    }
}
