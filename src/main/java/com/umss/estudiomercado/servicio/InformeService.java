package com.umss.estudiomercado.servicio;

import com.umss.estudiomercado.informe.AnalisisInforme;
import com.umss.estudiomercado.servicio.Meta.CampoInfo;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Entrega al análisis del informe los registros actuales de la base. */
@Service
public class InformeService {
    private final RegistroService registros;

    public InformeService(RegistroService registros) {
        this.registros = registros;
    }

    private List<Map<String, Object>> filas(String modulo) {
        Class<?> clase = registros.clase(modulo);
        List<Map<String, Object>> out = new ArrayList<>();
        for (Object r : registros.listar(modulo)) {
            Map<String, Object> m = new HashMap<>();
            for (CampoInfo c : Meta.campos(clase)) m.put(c.nombre(), Meta.get(c, r));
            out.add(m);
        }
        return out;
    }

    public Map<String, Object> univariado(String modulo) {
        return AnalisisInforme.univariado(modulo, filas(modulo));
    }

    public Map<String, Object> cruces(String modulo) {
        return AnalisisInforme.cruces(modulo, filas(modulo));
    }

    public Map<String, Object> sintesis() {
        return AnalisisInforme.sintesis(filas("titulados"), filas("empleadores"));
    }
}
