package com.umss.estudiomercado.informe;

import com.umss.estudiomercado.estadistica.Contrastes;
import com.umss.estudiomercado.servicio.LimpiezaDatos;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Fija resultados publicados en el informe de la Actividad 3 a partir de sus tablas. */
class InformeTest {

    @Test
    void t1UsaFisherPorqueNoCumpleCochran() {
        Map<String, Object> r = AnalisisInforme.prueba(new long[][]{{3, 61}, {5, 25}});
        assertEquals("Fisher exacta", r.get("prueba"));
        assertEquals(0.105, (Double) r.get("p"), 0.001);
        assertEquals(0.25, (Double) r.get("or"), 0.01);
    }

    @Test
    void t8UsaChiCuadrado() {
        Map<String, Object> r = AnalisisInforme.prueba(new long[][]{{80, 25}, {9, 29}});
        assertEquals("Chi-cuadrado", r.get("prueba"));
        assertEquals(32.73, (Double) r.get("chi2"), 0.01);
        assertEquals(0.48, (Double) r.get("v"), 0.01);
    }

    @Test
    void wilsonYLimitesDeResiduos() {
        double[] w = Contrastes.wilson(16, 53);
        assertEquals(0.195, w[0], 0.001);
        assertEquals(0.435, w[1], 0.001);
        assertEquals(2.87, Contrastes.limiteResiduo(0.05, 12), 0.01);
        assertEquals(2.64, Contrastes.limiteResiduo(0.05, 6), 0.01);
    }

    @Test
    void limpieza() {
        assertEquals(0.5, LimpiezaDatos.anios("6 meses"), 1e-9);
        assertEquals(2.0, LimpiezaDatos.anios("2 anios"), 1e-9);
        assertNull(LimpiezaDatos.anios("n/a"));
        assertNull(LimpiezaDatos.organizacion("lll"));
        var filas = List.of(new LimpiezaDatos.Contacto("a@x.com", "71111112", 1),
                new LimpiezaDatos.Contacto("b@x.com", "71111112", 2),
                new LimpiezaDatos.Contacto(null, null, 3));
        assertEquals(Set.of(0), LimpiezaDatos.reenvios(filas));
    }
}
