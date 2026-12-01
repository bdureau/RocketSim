package fr.rocketsim.core;

import fr.rocketsim.core.control.LoopAnalysis;
import fr.rocketsim.core.control.LqrSolver;
import fr.rocketsim.core.math.Complex;
import fr.rocketsim.core.math.Matrix;
import fr.rocketsim.core.math.Quaternion;
import fr.rocketsim.core.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MathAndControlTest {

    @Test
    void quaternionRotatesBodyXToVertical() {
        Quaternion q = Quaternion.fromTwoVectors(Vec3.X, Vec3.Z);
        Vec3 v = q.rotate(Vec3.X);
        assertEquals(0, v.x, 1e-12);
        assertEquals(1, v.z, 1e-12);
        Vec3 back = q.rotateInverse(v);
        assertEquals(1, back.x, 1e-12);
    }

    @Test
    void quaternionDerivativeIntegratesConstantRate() {
        Quaternion q = Quaternion.IDENTITY;
        Vec3 w = new Vec3(0, Math.PI / 2, 0); // 90°/s autour de y
        double dt = 1e-4;
        for (int i = 0; i < 10000; i++) q = q.add(q.derivative(w).scale(dt)).normalized();
        Vec3 x = q.rotate(Vec3.X);
        // Rotation de +90° autour de y : x -> -z
        assertEquals(-1, x.z, 1e-3);
    }

    @Test
    void matrixInverse() {
        Matrix a = new Matrix(new double[][]{{4, 7}, {2, 6}});
        Matrix i = a.mult(a.invert());
        assertEquals(1, i.get(0, 0), 1e-12);
        assertEquals(0, i.get(0, 1), 1e-12);
        assertEquals(10, a.determinant(), 1e-12);
    }

    @Test
    void lqrDoubleIntegratorMatchesAnalyticSolution() {
        // ẍ = u, Q = I, R = 1 -> K = [1, √3]
        Matrix A = new Matrix(new double[][]{{0, 1}, {0, 0}});
        Matrix B = Matrix.column(0, 1);
        Matrix K = LqrSolver.gain(A, B, Matrix.identity(2), Matrix.diag(1));
        assertEquals(1.0, K.get(0, 0), 1e-8);
        assertEquals(Math.sqrt(3), K.get(0, 1), 1e-8);
    }

    @Test
    void lqrStabilizesInvertedPendulum() {
        double a = 150, b = 100, c = -2;
        Matrix A = new Matrix(new double[][]{{0, 1, 0}, {0, 0, 1}, {0, a, c}});
        Matrix B = Matrix.column(0, 0, b);
        Matrix K = LqrSolver.gain(A, B, Matrix.diag(100, 400, 4), Matrix.diag(50));
        double ki = K.get(0, 0), kp = K.get(0, 1), kd = K.get(0, 2);
        // Routh-Hurwitz sur s³ + (bKd - c)s² + (bKp - a)s + bKi
        double a1 = b * kd - c, a2 = b * kp - a, a3 = b * ki;
        assertTrue(a1 > 0 && a2 > 0 && a3 > 0 && a1 * a2 > a3);
    }

    @Test
    void polynomialRoots() {
        Complex[] r = Complex.roots(new double[]{1, -6, 11, -6}); // (s-1)(s-2)(s-3)
        double sum = 0;
        for (Complex z : r) sum += z.re;
        assertEquals(6, sum, 1e-8);
    }

    @Test
    void loopAnalysisDetectsExcessiveDelay() {
        double a = 100, b = 100, c = 0;
        LoopAnalysis ok = LoopAnalysis.analyze(a, b, c, 2.0, 0.5, 0.2, 0.005, 0.005);
        LoopAnalysis bad = LoopAnalysis.analyze(a, b, c, 2.0, 0.5, 0.2, 0.15, 0.005);
        assertTrue(ok.stable);
        assertFalse(bad.stable);
        assertTrue(ok.phaseMarginDeg > 0);
    }
}
