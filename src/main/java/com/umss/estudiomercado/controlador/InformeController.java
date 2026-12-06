package com.umss.estudiomercado.controlador;

import com.umss.estudiomercado.servicio.InformeService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Pasos 2 y 3 y síntesis del informe (Actividad 3). */
@RestController
@RequestMapping("/api/informe")
public class InformeController {
    private final InformeService servicio;

    public InformeController(InformeService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/univariado")
    public Map<String, Object> univariado(@RequestParam String modulo) {
        return servicio.univariado(modulo);
    }

    @GetMapping("/cruces")
    public Map<String, Object> cruces(@RequestParam String modulo) {
        return servicio.cruces(modulo);
    }

    @GetMapping("/sintesis")
    public Map<String, Object> sintesis() {
        return servicio.sintesis();
    }
}
