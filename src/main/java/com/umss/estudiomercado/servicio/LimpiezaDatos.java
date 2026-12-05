package com.umss.estudiomercado.servicio;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Paso 1 del informe: reglas de limpieza y preparación (secciones 3.4 y 4). Sin dependencias de Spring. */
public final class LimpiezaDatos {
    private LimpiezaDatos() {}

    private static final Pattern CANTIDAD = Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*([a-z]*)");

    /** Texto sin contenido en un campo libre: "-", ".", "N/a" y los nombres sin sentido "G" y "lll". */
    public static boolean sinContenido(String s) {
        String n = Meta.norm(s);
        return n.isEmpty() || Set.of("n a", "na", "g", "lll").contains(n);
    }

    /** Convierte un tiempo escrito a años. Los meses se dividen por 12; un número sin unidad son años. */
    public static Double anios(String s) {
        if (s == null) return null;
        Matcher m = CANTIDAD.matcher(java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase());
        double total = 0;
        boolean hay = false;
        while (m.find()) {
            double v = Double.parseDouble(m.group(1).replace(',', '.'));
            total += m.group(2).startsWith("mes") ? v / 12.0 : v;
            hay = true;
        }
        if (hay) return total;
        String n = Meta.norm(s);
        return n.equals("nada") || n.startsWith("ningun") ? 0.0 : null;
    }

    /** Lista JSON de Microsoft Forms (["A","B"]) a selección múltiple separada por ';'. */
    public static String listaJson(String s) {
        String t = s.trim();
        if (!t.startsWith("[") || !t.endsWith("]")) return t;
        return t.substring(1, t.length() - 1).replace("\",\"", ";").replace("\"", "");
    }

    /** Unifica las variantes de nombre de las organizaciones repetidas. Nombre sin sentido: null. */
    public static String organizacion(String s) {
        if (s == null || sinContenido(s)) return null;
        String n = Meta.norm(s);
        if (n.contains("comteco")) return "COMTECO";
        if (n.contains("datec")) return "DATEC";
        if (n.contains("develoop")) return "Develoop";
        return s.trim().replaceAll("[\\s\\u00a0]+", " ");
    }

    /** Datos usados solo para detectar reenvíos; nunca se guardan. */
    public record Contacto(String email, String telefono, double orden) {}

    /**
     * Reenvíos de una misma persona (mismo correo o teléfono): se conserva la respuesta más reciente.
     * Devuelve las posiciones (índices de la lista) que deben retirarse.
     */
    public static Set<Integer> reenvios(List<Contacto> filas) {
        int[] padre = new int[filas.size()];
        Map<String, Integer> visto = new HashMap<>();
        for (int i = 0; i < filas.size(); i++) {
            padre[i] = i;
            for (String clave : claves(filas.get(i))) {
                Integer otro = visto.putIfAbsent(clave, i);
                if (otro != null) padre[raiz(padre, i)] = raiz(padre, otro);
            }
        }
        Map<Integer, Integer> conservar = new HashMap<>();
        for (int i = 0; i < filas.size(); i++)
            conservar.merge(raiz(padre, i), i,
                    (a, b) -> filas.get(b).orden() >= filas.get(a).orden() ? b : a);
        Set<Integer> retirar = new TreeSet<>();
        for (int i = 0; i < filas.size(); i++) if (conservar.get(raiz(padre, i)) != i) retirar.add(i);
        return retirar;
    }

    private static List<String> claves(Contacto c) {
        List<String> l = new ArrayList<>();
        if (c.email() != null && c.email().contains("@")) l.add("e:" + c.email().trim().toLowerCase());
        if (c.telefono() != null) {
            String d = c.telefono().replaceAll("\\D", "");
            if (d.startsWith("591") && d.length() > 8) d = d.substring(3);
            if (d.length() >= 7 && d.chars().distinct().count() > 1) l.add("t:" + d);
        }
        return l;
    }

    private static int raiz(int[] p, int i) {
        while (p[i] != i) i = p[i] = p[p[i]];
        return i;
    }
}
