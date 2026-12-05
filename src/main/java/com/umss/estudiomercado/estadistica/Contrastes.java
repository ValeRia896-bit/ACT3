package com.umss.estudiomercado.estadistica;

import java.util.Arrays;

/** Fisher, Spearman, residuos ajustados, Wilson y correcciones por pruebas múltiples (sección 3.8). */
public final class Contrastes {
    private Contrastes() {}

    private static double lnComb(long n, long k) {
        return Distribuciones.lnGamma(n + 1.0) - Distribuciones.lnGamma(k + 1.0) - Distribuciones.lnGamma(n - k + 1.0);
    }

    /** Fisher exacta de dos colas para la tabla [[a, b], [c, d]]. */
    public static double fisher(long a, long b, long c, long d) {
        long f1 = a + b, f2 = c + d, c1 = a + c, n = f1 + f2;
        double observado = Math.exp(lnComb(f1, a) + lnComb(f2, c1 - a) - lnComb(n, c1));
        double p = 0;
        for (long x = Math.max(0, c1 - f2); x <= Math.min(c1, f1); x++) {
            double px = Math.exp(lnComb(f1, x) + lnComb(f2, c1 - x) - lnComb(n, c1));
            if (px <= observado * (1 + 1e-7)) p += px;
        }
        return Math.min(1, p);
    }

    /** Razón de momios (a·d)/(b·c); null si no está definida. */
    public static Double razonMomios(long a, long b, long c, long d) {
        return b * c == 0 ? null : (a * d) / (double) (b * c);
    }

    /** Residuos estandarizados ajustados de una tabla sin filas ni columnas vacías. */
    public static double[][] residuosAjustados(long[][] o) {
        int r = o.length, c = o[0].length;
        double[] f = new double[r], k = new double[c];
        double n = 0;
        for (int i = 0; i < r; i++)
            for (int j = 0; j < c; j++) {
                f[i] += o[i][j];
                k[j] += o[i][j];
                n += o[i][j];
            }
        double[][] z = new double[r][c];
        for (int i = 0; i < r; i++)
            for (int j = 0; j < c; j++) {
                double e = f[i] * k[j] / n;
                double den = Math.sqrt(e * (1 - f[i] / n) * (1 - k[j] / n));
                z[i][j] = den == 0 ? 0 : (o[i][j] - e) / den;
            }
        return z;
    }

    /** Límite |z| con Bonferroni por celda: z(1 − α/(2k)). */
    public static double limiteResiduo(double alfa, int celdas) {
        double objetivo = 1 - alfa / celdas;   // P(χ²₁ ≤ z²) = P(|Z| ≤ z)
        return Math.sqrt(Distribuciones.chi2Inv(objetivo, 1));
    }

    private static double[] rangos(double[] x) {
        double[] orden = x.clone();
        Arrays.sort(orden);
        double[] r = new double[x.length];
        for (int i = 0; i < x.length; i++) {
            int menores = 0, iguales = 0;
            for (double v : orden) {
                if (v < x[i]) menores++;
                else if (v == x[i]) iguales++;
            }
            r[i] = menores + (iguales + 1) / 2.0;
        }
        return r;
    }

    /** {ρ, p bilateral, n}; null si hay menos de 3 pares o una variable es constante. */
    public static double[] spearman(double[] x, double[] y) {
        int n = x.length;
        if (n < 3) return null;
        double[] a = rangos(x), b = rangos(y);
        double m = (n + 1) / 2.0, sab = 0, saa = 0, sbb = 0;
        for (int i = 0; i < n; i++) {
            sab += (a[i] - m) * (b[i] - m);
            saa += (a[i] - m) * (a[i] - m);
            sbb += (b[i] - m) * (b[i] - m);
        }
        if (saa == 0 || sbb == 0) return null;
        double rho = sab / Math.sqrt(saa * sbb);
        double p = Math.abs(rho) >= 1 ? 0
                : Distribuciones.tDosColas(rho * Math.sqrt((n - 2) / (1 - rho * rho)), n - 2);
        return new double[]{rho, p, n};
    }

    /** Intervalo de Wilson al 95 % para k de n. */
    public static double[] wilson(long k, long n) {
        double z = 1.959963984540054, p = k / (double) n, den = 1 + z * z / n;
        double centro = p + z * z / (2 * n), margen = z * Math.sqrt(p * (1 - p) / n + z * z / (4.0 * n * n));
        return new double[]{(centro - margen) / den, (centro + margen) / den};
    }

    private static Integer[] ordenAscendente(double[] p) {
        Integer[] i = new Integer[p.length];
        for (int k = 0; k < p.length; k++) i[k] = k;
        Arrays.sort(i, (a, b) -> Double.compare(p[a], p[b]));
        return i;
    }

    public static double[] bonferroni(double[] p) {
        return Arrays.stream(p).map(v -> Math.min(1, v * p.length)).toArray();
    }

    public static double[] holm(double[] p) {
        Integer[] o = ordenAscendente(p);
        double[] a = new double[p.length];
        double previo = 0;
        for (int k = 0; k < p.length; k++) {
            previo = Math.max(previo, Math.min(1, (p.length - k) * p[o[k]]));
            a[o[k]] = previo;
        }
        return a;
    }

    public static double[] benjaminiHochberg(double[] p) {
        Integer[] o = ordenAscendente(p);
        double[] a = new double[p.length];
        double previo = 1;
        for (int k = p.length - 1; k >= 0; k--) {
            previo = Math.min(previo, p[o[k]] * p.length / (k + 1));
            a[o[k]] = previo;
        }
        return a;
    }
}
