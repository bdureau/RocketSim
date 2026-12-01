package fr.rocketsim.core.math;

/** Nombre complexe immuable (analyse fréquentielle, racines de polynômes). */
public final class Complex {
    public static final Complex ZERO = new Complex(0, 0);
    public static final Complex ONE = new Complex(1, 0);

    public final double re, im;

    public Complex(double re, double im) {
        this.re = re;
        this.im = im;
    }

    public static Complex polar(double mag, double arg) {
        return new Complex(mag * Math.cos(arg), mag * Math.sin(arg));
    }

    public Complex add(Complex o) { return new Complex(re + o.re, im + o.im); }
    public Complex sub(Complex o) { return new Complex(re - o.re, im - o.im); }
    public Complex mul(Complex o) { return new Complex(re * o.re - im * o.im, re * o.im + im * o.re); }
    public Complex mul(double s) { return new Complex(re * s, im * s); }

    public Complex div(Complex o) {
        double den = o.re * o.re + o.im * o.im;
        return new Complex((re * o.re + im * o.im) / den, (im * o.re - re * o.im) / den);
    }

    public double abs() { return Math.hypot(re, im); }
    public double arg() { return Math.atan2(im, re); }

    /** Évaluation d'un polynôme (coefficients du degré le plus haut au plus bas). */
    public static Complex polyval(double[] c, Complex s) {
        Complex r = ZERO;
        for (double v : c) r = r.mul(s).add(new Complex(v, 0));
        return r;
    }

    /**
     * Racines d'un polynôme réel par la méthode de Durand-Kerner (Weierstrass).
     * Coefficients du degré le plus haut au plus bas.
     */
    public static Complex[] roots(double[] coeffs) {
        int start = 0;
        while (start < coeffs.length - 1 && Math.abs(coeffs[start]) < 1e-300) start++;
        int n = coeffs.length - 1 - start;
        if (n <= 0) return new Complex[0];
        double lead = coeffs[start];
        double[] c = new double[n + 1];
        for (int i = 0; i <= n; i++) c[i] = coeffs[start + i] / lead;
        // Rayon de Cauchy pour l'initialisation
        double radius = 0;
        for (int i = 1; i <= n; i++) radius = Math.max(radius, Math.abs(c[i]));
        radius = 1 + radius;
        Complex[] z = new Complex[n];
        for (int i = 0; i < n; i++) z[i] = Complex.polar(radius * 0.9, 2 * Math.PI * i / n + 0.4);
        for (int it = 0; it < 2000; it++) {
            double maxDelta = 0;
            for (int i = 0; i < n; i++) {
                Complex num = polyval(c, z[i]);
                Complex den = ONE;
                for (int j = 0; j < n; j++) if (j != i) den = den.mul(z[i].sub(z[j]));
                if (den.abs() < 1e-300) den = new Complex(1e-12, 1e-12);
                Complex delta = num.div(den);
                z[i] = z[i].sub(delta);
                maxDelta = Math.max(maxDelta, delta.abs() / Math.max(1, z[i].abs()));
            }
            if (maxDelta < 1e-13) break;
        }
        return z;
    }

    @Override
    public String toString() {
        return String.format("%.4f%+.4fi", re, im);
    }
}
