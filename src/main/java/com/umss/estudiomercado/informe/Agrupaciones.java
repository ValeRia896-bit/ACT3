package com.umss.estudiomercado.informe;

import com.umss.estudiomercado.servicio.Meta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Reglas de agrupación de la sección 3.6 e índices de la sección 3.7 del informe.
 * Cada registro llega como mapa campo → valor; un valor vacío nunca se imputa (devuelve null).
 */
public final class Agrupaciones {
    private Agrupaciones() {}

    /** Variable agrupada: categorías en el orden de las tablas del informe y regla para clasificar. */
    public record Variable(String etiqueta, List<String> categorias, Function<Map<String, Object>, String> regla) {
        public String de(Map<String, Object> r) { return regla.apply(r); }
    }

    private static String texto(Map<String, Object> r, String campo) {
        Object v = r.get(campo);
        return v == null || v.toString().isBlank() ? null : Meta.norm(v.toString());
    }

    private static Variable porTexto(String etiqueta, String campo, List<String> categorias, Function<String, String> f) {
        return new Variable(etiqueta, categorias, r -> {
            String t = texto(r, campo);
            return t == null ? null : f.apply(t);
        });
    }

    private static Variable siNo(String etiqueta, String campo) {
        return new Variable(etiqueta, List.of("Sí", "No"),
                r -> r.get(campo) instanceof Boolean b ? (b ? "Sí" : "No") : null);
    }

    private static Variable acuerdo(String etiqueta, String campo) {
        return new Variable(etiqueta, List.of("Acuerdo", "Desacuerdo"),
                r -> r.get(campo) instanceof Number n ? (n.intValue() >= 3 ? "Acuerdo" : "Desacuerdo") : null);
    }

    // ---------------------------------------------------------------- titulados

    public static final Variable EDAD = porTexto("Edad", "edad", List.of("19–26", "27–34", "35 o más"), t -> {
        if (t.startsWith("19") || t.startsWith("23")) return "19–26";
        if (t.startsWith("27") || t.startsWith("31")) return "27–34";
        return t.startsWith("35") ? "35 o más" : null;
    });
    public static final Variable NIVEL = porTexto("Nivel de posgrado", "nivelFormacion",
            List.of("Diplomado", "Esp./Maest./Doct."),
            t -> t.equals("diplomado") ? "Diplomado" : "Esp./Maest./Doct.");
    public static final Variable FINANCIAMIENTO = porTexto("Financiamiento", "fuenteFinanciamiento",
            List.of("Beca", "Recursos propios"), t -> t.contains("beca") ? "Beca" : "Recursos propios");
    public static final Variable AREA = porTexto("Área de interés", "areaInteres",
            List.of("IA", "Ing. Software", "Redes y Seguridad", "BD/Robótica"), t -> {
                if (t.equals("ia")) return "IA";
                if (t.contains("software")) return "Ing. Software";
                if (t.contains("redes")) return "Redes y Seguridad";
                return t.contains("base") || t.contains("robot") ? "BD/Robótica" : null;
            });
    public static final Variable INTERES = siNo("Interés en posgrado", "interesPosgrado");
    public static final Variable OCUPACION = porTexto("Ocupación", "situacionLaboral",
            List.of("Con ocupación", "No trabaja"),
            t -> t.contains("no trabajo") ? "No trabaja" : "Con ocupación");
    public static final Variable SECTOR = porTexto("Sector", "sector", List.of("Privado", "Público"),
            t -> t.startsWith("priv") ? "Privado" : "Público");
    public static final Variable REMUNERACION = porTexto("Remuneración", "remuneracion",
            List.of("Hasta Bs. 5.000", "Bs. 5.001–10.000", "Más de Bs. 10.000"), t -> {
                if (t.startsWith("mas de")) return "Más de Bs. 10.000";
                return t.contains("5 001") || t.contains("7 001") ? "Bs. 5.001–10.000" : "Hasta Bs. 5.000";
            });
    public static final Variable RUBRO_TIT = porTexto("Rubro laboral", "rubro",
            List.of("Desarrollo de software", "Otros rubros"),
            t -> t.equals("desarrollo de software") ? "Desarrollo de software" : "Otros rubros");
    public static final Variable PERTINENCIA = acuerdo("Pertinencia de las labores", "pertinenciaLabores");
    public static final Variable SATISFACCION = acuerdo("Satisfacción con la formación", "satisfaccionFormacion");
    public static final Variable CONCORDANCIA = acuerdo("Concordancia formación–trabajo", "concordanciaFormacion");
    public static final Variable OPINION_FCYT = acuerdo("Opinión sobre el posgrado FCyT", "opinionPosgradoFcyt");
    public static final Variable TIEMPO = porTexto("Tiempo hasta el primer trabajo", "tiempoPrimerTrabajo",
            List.of("Ya trabajaba", "Hasta 4 meses", "Más de 4 meses"), t -> {
                if (t.startsWith("ya trabajaba")) return "Ya trabajaba";
                return t.startsWith("menos de 1") || t.equals("entre 1 4 meses") ? "Hasta 4 meses" : "Más de 4 meses";
            });
    public static final Variable RED = siNo("Interés en red de contactos", "interesRed");

    // ---------------------------------------------------------------- empleadores

    public static final Variable TIPO_ORG = porTexto("Tipo de organización", "tipoOrganizacion",
            List.of("Privado", "Público"), t -> t.startsWith("priv") ? "Privado" : "Público");
    /** Tamaño en el orden de las tablas E2, E6 y E7. */
    public static final Variable TAMANIO = tamanio(List.of("Micro o pequeña", "Mediana o grande"));
    /** Tamaño en el orden de la tabla E4 (define la orientación de la razón de momios). */
    public static final Variable TAMANIO_E4 = tamanio(List.of("Mediana o grande", "Micro o pequeña"));

    private static Variable tamanio(List<String> orden) {
        return porTexto("Tamaño", "tamanio", orden,
                t -> t.startsWith("micro") || t.startsWith("pequen") ? "Micro o pequeña" : "Mediana o grande");
    }
    public static final Variable CONTRATO = siNo("Contrató en los últimos 5 años", "contratoUltimos5Anios");
    public static final Variable POSIBILIDAD = porTexto("Posibilidad de contratar", "posibilidadContratar",
            List.of("Sí", "No prevista"), t -> t.startsWith("si") ? "Sí" : "No prevista");
    public static final Variable FORMACION = porTexto("Formación demandada", "nivelFormacionDemandado",
            List.of("Licenciatura", "Complementaria o posgrado"),
            t -> t.equals("licenciatura") ? "Licenciatura" : "Complementaria o posgrado");
    public static final Variable RUBRO_EMP = porTexto("Rubro", "rubro",
            List.of("Desarrollo de software", "Otros rubros"),
            t -> t.equals("desarrollo de software") ? "Desarrollo de software" : "Otros rubros");
    public static final Variable MEDIO = porTexto("Medio de convocatoria", "medioConvocatoria",
            List.of("Internet y redes", "Otros medios"),
            t -> t.startsWith("internet") ? "Internet y redes" : "Otros medios");

    // ---------------------------------------------------------------- índices y cargos

    public static final List<String> ITEMS_VALORACION = List.of("critConfianza", "critTitulo", "critCoherencia",
            "critDesempeno", "critCompetencias", "critEtica");
    public static final List<String> ITEMS_VINCULACION = List.of("critConsulta", "critPracticas",
            "critParticipacion", "critVinculos", "critParticipoVinculacion", "critDifusion", "critIntercambio",
            "critConsultadoDesempeno", "critConsultadoPertinencia", "critRecurre", "critAutoevaluacion");

    /** Escala 1 a 3; "No sabe" no es un punto de la escala (null). */
    public static Integer puntaje(Object respuesta) {
        if (respuesta == null) return null;
        String t = Meta.norm(respuesta.toString());
        if (t.startsWith("parcialmente")) return 2;
        if (t.equals("totalmente de acuerdo")) return 3;
        return t.endsWith("desacuerdo") ? 1 : null;
    }

    private static Double indice(Map<String, Object> r, List<String> items, int minimo) {
        int n = 0, suma = 0;
        for (String i : items) {
            Integer p = puntaje(r.get(i));
            if (p == null) continue;
            n++;
            suma += p;
        }
        return n < minimo ? null : suma / (double) n;
    }

    public static Double valoracion(Map<String, Object> r) { return indice(r, ITEMS_VALORACION, 4); }

    public static Double vinculacion(Map<String, Object> r) { return indice(r, ITEMS_VINCULACION, 6); }

    /** Los seis cargos que contrasta E6: nombre corto y comienzo de la opción en la encuesta. */
    public static final List<String> CARGOS = List.of("De apoyo", "Técnico", "Analista", "Especialista",
            "Supervisor", "Jefatura");

    private static List<String> marcados(Map<String, Object> r) {
        List<String> l = new ArrayList<>();
        Object v = r.get("cargos");
        if (v != null) for (String p : v.toString().split(";")) if (!p.isBlank()) l.add(Meta.norm(p));
        return l;
    }

    public static boolean marco(Map<String, Object> r, String cargo) {
        return marcados(r).stream().anyMatch(m -> m.startsWith(Meta.norm(cargo)));
    }

    /** Cuántos de los seis cargos marcó la organización («Consultor tecnológico» no entra en el conteo). */
    public static Double cantidadCargos(Map<String, Object> r) {
        return marcados(r).isEmpty() ? null : (double) CARGOS.stream().filter(c -> marco(r, c)).count();
    }
}
