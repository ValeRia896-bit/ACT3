package com.umss.estudiomercado.informe;

import com.umss.estudiomercado.estadistica.Contrastes;
import com.umss.estudiomercado.estadistica.Distribuciones;
import com.umss.estudiomercado.informe.Agrupaciones.Variable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

import static com.umss.estudiomercado.estadistica.Num.mapa;
import static com.umss.estudiomercado.informe.Agrupaciones.*;

/**
 * Pasos 2 y 3 del informe de la Actividad 3 calculados sobre los datos actuales:
 * univariado de las variables de los cruces, T1–T12, E1–E8 y correcciones por pruebas múltiples.
 */
public final class AnalisisInforme {
    private AnalisisInforme() {}

    public static final double ALFA = 0.05;

    /** Tercera variable (z): se describe por celda, no se contrasta. */
    private record Z(String etiqueta, Function<Map<String, Object>, Double> valor) {}

    private record Cruce(String id, String titulo, Variable x, Variable y, List<Z> z, boolean spearman) {}

    private static Z numero(String etiqueta, String campo) {
        return new Z(etiqueta, r -> r.get(campo) instanceof Number n ? n.doubleValue() : null);
    }

    private static final Z VIDA = numero("Años de vida profesional", "aniosVidaProfesional");
    private static final Z CARGOS_Z = new Z("Cantidad de cargos", Agrupaciones::cantidadCargos);
    private static final Z VALORACION = new Z("Índice de valoración", Agrupaciones::valoracion);
    private static final Z VINCULACION = new Z("Índice de vinculación", Agrupaciones::vinculacion);

    private static Cruce c(String id, Variable x, Variable y, Z... z) {
        String t = x.etiqueta() + " × " + y.etiqueta();
        return new Cruce(id, t, x, y, List.of(z), id.equals("T8"));
    }

    private static final List<Cruce> TITULADOS = List.of(
            c("T1", NIVEL, FINANCIAMIENTO, VIDA), c("T2", AREA, FINANCIAMIENTO, VIDA), c("T3", AREA, EDAD, VIDA),
            c("T4", INTERES, EDAD, numero("Satisfacción (1–4)", "satisfaccionFormacion")),
            c("T5", OCUPACION, EDAD, VIDA), c("T6", SECTOR, REMUNERACION, VIDA),
            c("T7", RUBRO_TIT, PERTINENCIA, VIDA), c("T8", SATISFACCION, CONCORDANCIA),
            c("T9", OPINION_FCYT, INTERES),
            c("T10", EDAD, SATISFACCION, numero("Concordancia (1–4)", "concordanciaFormacion")),
            c("T11", TIEMPO, EDAD, VIDA), c("T12", RED, EDAD));

    private static final List<Cruce> EMPLEADORES = List.of(
            c("E1", TIPO_ORG, FORMACION, CARGOS_Z), c("E2", TAMANIO, CONTRATO, VALORACION),
            c("E3", CONTRATO, POSIBILIDAD), c("E4", TIPO_ORG, TAMANIO_E4, VINCULACION, CARGOS_Z),
            c("E5", RUBRO_EMP, FORMACION, VALORACION), c("E8", MEDIO, TIPO_ORG));

    // ---------------------------------------------------------------- Paso 3

    /** Todos los cruces de un módulo; en empleadores incluye además E6 y E7. */
    public static Map<String, Object> cruces(String modulo, List<Map<String, Object>> filas) {
        boolean titulados = modulo.equals("titulados");
        List<Map<String, Object>> out = new ArrayList<>();
        for (Cruce c : titulados ? TITULADOS : EMPLEADORES) out.add(cruzar(c, filas));
        Map<String, Object> res = mapa("modulo", modulo, "totalRegistros", filas.size(), "cruces", out);
        if (!titulados) {
            res.put("e6", e6(filas));
            res.put("e7", e7(filas));
        }
        return res;
    }

    private static Map<String, Object> cruzar(Cruce c, List<Map<String, Object>> filas) {
        List<Map<String, Object>> utiles = new ArrayList<>();
        for (Map<String, Object> r : filas) if (c.x().de(r) != null && c.y().de(r) != null) utiles.add(r);
        List<String> xs = c.x().categorias().stream()
                .filter(k -> utiles.stream().anyMatch(r -> k.equals(c.x().de(r)))).toList();
        List<String> ys = c.y().categorias().stream()
                .filter(k -> utiles.stream().anyMatch(r -> k.equals(c.y().de(r)))).toList();
        long[][] obs = new long[xs.size()][ys.size()];
        for (Map<String, Object> r : utiles) obs[xs.indexOf(c.x().de(r))][ys.indexOf(c.y().de(r))]++;

        List<Map<String, Object>> terceras = new ArrayList<>();
        for (Z z : c.z()) {
            List<Map<String, Object>> celdas = new ArrayList<>();
            for (String x : xs)
                for (String y : ys) {
                    List<Map<String, Object>> celda = utiles.stream()
                            .filter(r -> x.equals(c.x().de(r)) && y.equals(c.y().de(r))).toList();
                    if (celda.isEmpty()) continue;
                    double[] v = valores(celda, z.valor());
                    celdas.add(mapa("x", x, "y", y, "n", celda.size(), "nz", v.length,
                            "media", media(v), "mediana", mediana(v)));
                }
            terceras.add(mapa("etiqueta", z.etiqueta(), "celdas", celdas));
        }
        Map<String, Object> res = mapa("id", c.id(), "titulo", c.titulo(), "etiquetaX", c.x().etiqueta(),
                "etiquetaY", c.y().etiqueta(), "n", utiles.size(), "filas", xs, "columnas", ys,
                "observado", obs, "z", terceras);
        res.putAll(prueba(obs));
        if (c.spearman()) {
            double[] x = valores(utiles, numero("", "satisfaccionFormacion").valor());
            double[] y = valores(utiles, numero("", "concordanciaFormacion").valor());
            res.put("spearman", spearman(x, y));
        }
        res.put("lectura", lectura(res));
        return res;
    }

    /** Regla de Cochran → χ²; si no se cumple, Fisher en 2 × 2 y solo descripción en tablas mayores. */
    public static Map<String, Object> prueba(long[][] obs) {
        int r = obs.length, c = r == 0 ? 0 : obs[0].length;
        if (r < 2 || c < 2) return mapa("prueba", "No aplica", "p", null,
                "motivo", "Se necesitan al menos 2 categorías con respuestas en cada variable.");
        long[] f = new long[r], k = new long[c];
        long n = 0;
        for (int i = 0; i < r; i++)
            for (int j = 0; j < c; j++) {
                f[i] += obs[i][j];
                k[j] += obs[i][j];
                n += obs[i][j];
            }
        double[][] esperado = new double[r][c];
        double chi = 0, minima = Double.MAX_VALUE;
        int bajas = 0;
        for (int i = 0; i < r; i++)
            for (int j = 0; j < c; j++) {
                double e = f[i] * (double) k[j] / n;
                esperado[i][j] = e;
                minima = Math.min(minima, e);
                if (e < 5) bajas++;
                chi += (obs[i][j] - e) * (obs[i][j] - e) / e;
            }
        boolean cochran = minima >= 1 && bajas <= 0.2 * r * c;
        int gl = (r - 1) * (c - 1);
        double v = Math.sqrt(chi / (n * (double) (Math.min(r, c) - 1)));
        boolean dos = r == 2 && c == 2;
        Double fisher = dos ? Contrastes.fisher(obs[0][0], obs[0][1], obs[1][0], obs[1][1]) : null;
        Map<String, Object> res = mapa("esperado", esperado, "feMinima", minima, "celdasBajas", bajas,
                "cochran", cochran);
        if (!cochran && !dos) {
            res.put("prueba", "No aplica");
            res.put("p", null);
            res.put("motivo", "No cumple Cochran y la tabla es mayor que 2 × 2: solo se describe.");
            return res;
        }
        double pChi = Distribuciones.chi2Sf(chi, gl);
        double p = cochran ? pChi : fisher;
        res.put("prueba", cochran ? "Chi-cuadrado" : "Fisher exacta");
        res.put("chi2", chi);
        res.put("gl", gl);
        res.put("critico", Distribuciones.chi2Inv(1 - ALFA, gl));
        res.put("pChi2", pChi);
        res.put("pFisher", fisher);
        res.put("or", dos ? Contrastes.razonMomios(obs[0][0], obs[0][1], obs[1][0], obs[1][1]) : null);
        res.put("v", v);
        res.put("p", p);
        res.put("rechaza", p < ALFA);
        if (cochran && p < ALFA && r * c > 4) {
            res.put("residuos", Contrastes.residuosAjustados(obs));
            res.put("limiteResiduo", Contrastes.limiteResiduo(ALFA, r * c));
        }
        return res;
    }

    private static String lectura(Map<String, Object> r) {
        if (r.get("p") == null) return (String) r.get("motivo");
        double p = (Double) r.get("p");
        return String.format(Locale.US, "%s (n = %d): p = %s, V de Cramér = %.2f. %s", r.get("prueba"), r.get("n"),
                p < 0.001 ? "< 0.001" : String.format(Locale.US, "%.3f", p), (Double) r.get("v"),
                p < ALFA ? "Se rechaza H0: en estas respuestas las dos variables están asociadas (no implica causalidad)."
                        : "No se rechaza H0: no hay evidencia suficiente de asociación (no equivale a «no hay relación»).");
    }

    // ---------------------------------------------------------------- E6 y E7

    private static Map<String, Object> e6(List<Map<String, Object>> filas) {
        List<Map<String, Object>> utiles = filas.stream()
                .filter(r -> TAMANIO.de(r) != null && cantidadCargos(r) != null).toList();
        List<Map<String, Object>> micro = utiles.stream().filter(r -> "Micro o pequeña".equals(TAMANIO.de(r))).toList();
        List<Map<String, Object>> grande = utiles.stream().filter(r -> "Mediana o grande".equals(TAMANIO.de(r))).toList();
        List<Map<String, Object>> cargos = new ArrayList<>();
        for (String cargo : CARGOS) {
            long a = micro.stream().filter(r -> marco(r, cargo)).count();
            long b = grande.stream().filter(r -> marco(r, cargo)).count();
            cargos.add(mapa("cargo", cargo, "micro", a, "grande", b,
                    "p", micro.isEmpty() || grande.isEmpty() ? null
                            : Contrastes.fisher(a, micro.size() - a, b, grande.size() - b)));
        }
        double[] zm = valores(micro, Agrupaciones::cantidadCargos), zg = valores(grande, Agrupaciones::cantidadCargos);
        return mapa("n", utiles.size(), "nMicro", micro.size(), "nGrande", grande.size(), "cargos", cargos,
                "alfaCorregido", ALFA / CARGOS.size(),
                "mediaMicro", media(zm), "medianaMicro", mediana(zm),
                "mediaGrande", media(zg), "medianaGrande", mediana(zg));
    }

    private static Map<String, Object> e7(List<Map<String, Object>> filas) {
        List<Map<String, Object>> grupos = new ArrayList<>();
        for (Variable v : List.of(TIPO_ORG, TAMANIO, CONTRATO))
            for (String k : v.categorias()) {
                List<Map<String, Object>> g = filas.stream().filter(r -> k.equals(v.de(r))).toList();
                double[] z = valores(g, Agrupaciones::vinculacion);
                grupos.add(mapa("grupo", v == CONTRATO ? (k.equals("Sí") ? "Contrató" : "No contrató") : k,
                        "n", g.size(), "nz", z.length, "media", media(z), "mediana", mediana(z)));
            }
        List<Map<String, Object>> consultado = new ArrayList<>();
        for (String tipo : TIPO_ORG.categorias()) {
            long[] k = new long[4];
            for (Map<String, Object> r : filas) {
                Object v = r.get("critConsultadoDesempeno");
                if (v == null || !tipo.equals(TIPO_ORG.de(r))) continue;
                Integer p = puntaje(v);
                k[p == null ? 3 : p - 1]++;
            }
            consultado.add(mapa("tipo", tipo, "desacuerdo", k[0], "parcial", k[1], "acuerdo", k[2], "noSabe", k[3]));
        }
        List<Map<String, Object>> ambos = filas.stream()
                .filter(r -> valoracion(r) != null && vinculacion(r) != null).toList();
        return mapa("grupos", grupos, "consultado", consultado,
                "spearman", spearman(valores(ambos, Agrupaciones::valoracion), valores(ambos, Agrupaciones::vinculacion)));
    }

    // ---------------------------------------------------------------- Paso 2

    public static Map<String, Object> univariado(String modulo, List<Map<String, Object>> filas) {
        boolean titulados = modulo.equals("titulados");
        Map<String, Variable> vars = new java.util.LinkedHashMap<>();
        Map<String, List<String>> usos = new java.util.LinkedHashMap<>();
        for (Cruce c : titulados ? TITULADOS : EMPLEADORES)
            for (Variable v : List.of(c.x(), c.y())) {
                vars.put(v.etiqueta(), v);
                usos.computeIfAbsent(v.etiqueta(), k -> new ArrayList<>()).add(c.id());
            }
        List<Map<String, Object>> tablas = new ArrayList<>();
        for (Variable v : vars.values()) {
            List<String> val = filas.stream().map(v::de).filter(s -> s != null).toList();
            List<Map<String, Object>> cats = new ArrayList<>();
            for (String k : v.categorias()) {
                long fi = val.stream().filter(k::equals).count();
                cats.add(mapa("valor", k, "fi", fi, "porcentaje", val.isEmpty() ? 0.0 : fi * 100.0 / val.size()));
            }
            tablas.add(mapa("etiqueta", v.etiqueta(), "cruces", usos.get(v.etiqueta()), "n", val.size(),
                    "faltantes", filas.size() - val.size(), "categorias", cats));
        }
        List<Map<String, Object>> numericas = new ArrayList<>();
        for (Z z : titulados ? List.of(VIDA, numero("Años de desempleo", "aniosDesempleo"))
                : List.of(CARGOS_Z, VALORACION, VINCULACION)) {
            double[] d = valores(filas, z.valor());
            numericas.add(mapa("etiqueta", z.etiqueta(), "n", d.length, "media", media(d), "mediana", mediana(d),
                    "minimo", d.length == 0 ? null : Arrays.stream(d).min().getAsDouble(),
                    "maximo", d.length == 0 ? null : Arrays.stream(d).max().getAsDouble()));
        }
        Map<String, Object> res = mapa("modulo", modulo, "totalRegistros", filas.size(),
                "variables", tablas, "numericas", numericas);
        if (!titulados) res.put("alfas", List.of(
                mapa("indice", "Valoración de los titulados", "detalle", cronbach(filas, ITEMS_VALORACION)),
                mapa("indice", "Vinculación y consulta", "detalle", cronbach(filas, ITEMS_VINCULACION))));
        return res;
    }

    /** Alfa de Cronbach con los casos que respondieron todos los ítems. */
    private static Map<String, Object> cronbach(List<Map<String, Object>> filas, List<String> items) {
        List<double[]> casos = new ArrayList<>();
        for (Map<String, Object> r : filas) {
            double[] d = new double[items.size()];
            boolean completo = true;
            for (int i = 0; i < d.length && completo; i++) {
                Integer p = puntaje(r.get(items.get(i)));
                if (p == null) completo = false;
                else d[i] = p;
            }
            if (completo) casos.add(d);
        }
        Double alfa = null;
        if (casos.size() > 1) {
            int k = items.size();
            double sumaVar = 0;
            for (int i = 0; i < k; i++) {
                int j = i;
                sumaVar += varianza(casos.stream().mapToDouble(d -> d[j]).toArray());
            }
            double total = varianza(casos.stream().mapToDouble(d -> Arrays.stream(d).sum()).toArray());
            if (total > 0) alfa = k / (k - 1.0) * (1 - sumaVar / total);
        }
        return mapa("n", casos.size(), "alfa", alfa);
    }

    // ---------------------------------------------------------------- sección 7

    /** Tabla consolidada y ajustes de Bonferroni, Holm y Benjamini-Hochberg sobre la familia principal. */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> sintesis(List<Map<String, Object>> titulados,
                                               List<Map<String, Object>> empleadores) {
        List<Map<String, Object>> todos = new ArrayList<>();
        todos.addAll((List<Map<String, Object>>) cruces("titulados", titulados).get("cruces"));
        todos.addAll((List<Map<String, Object>>) cruces("empleadores", empleadores).get("cruces"));
        List<Map<String, Object>> familia = todos.stream().filter(c -> c.get("p") != null).toList();
        double[] p = familia.stream().mapToDouble(c -> (Double) c.get("p")).toArray();
        double[] bon = Contrastes.bonferroni(p), holm = Contrastes.holm(p), bh = Contrastes.benjaminiHochberg(p);
        for (int i = 0; i < p.length; i++) {
            Map<String, Object> c = familia.get(i);
            c.put("pBonferroni", bon[i]);
            c.put("pHolm", holm[i]);
            c.put("pBH", bh[i]);
            c.put("fuerza", bon[i] <= ALFA ? "Robusto" : p[i] < ALFA ? "Exploratorio" : "No concluyente");
        }
        long contrataria = empleadores.stream().filter(r -> r.get("posibilidadContratar") != null
                && r.get("posibilidadContratar").toString().contains("alta probabilidad")).count();
        long conDato = empleadores.stream().filter(r -> r.get("posibilidadContratar") != null).count();
        return mapa("nTitulados", titulados.size(), "nEmpleadores", empleadores.size(), "m", p.length,
                "umbral", p.length == 0 ? null : ALFA / p.length, "pruebas", todos,
                "altaProbabilidad", conDato == 0 ? null
                        : mapa("k", contrataria, "n", conDato, "wilson", Contrastes.wilson(contrataria, conDato)));
    }

    // ---------------------------------------------------------------- utilidades

    private static Map<String, Object> spearman(double[] x, double[] y) {
        double[] s = Contrastes.spearman(x, y);
        return s == null ? null : mapa("rho", s[0], "p", s[1], "n", (int) s[2]);
    }

    private static double[] valores(List<Map<String, Object>> filas, Function<Map<String, Object>, Double> f) {
        return filas.stream().map(f).filter(v -> v != null).mapToDouble(Double::doubleValue).toArray();
    }

    private static Double media(double[] d) {
        return d.length == 0 ? null : Arrays.stream(d).sum() / d.length;
    }

    private static Double mediana(double[] d) {
        if (d.length == 0) return null;
        double[] o = d.clone();
        Arrays.sort(o);
        int m = o.length / 2;
        return o.length % 2 == 1 ? o[m] : (o[m - 1] + o[m]) / 2;
    }

    private static double varianza(double[] d) {
        double m = media(d), s = 0;
        for (double v : d) s += (v - m) * (v - m);
        return s / (d.length - 1);
    }
}
