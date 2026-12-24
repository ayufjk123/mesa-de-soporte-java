package es.soporte.incidencias.controller;

import es.soporte.incidencias.dto.CambioEstado;
import es.soporte.incidencias.dto.NuevaIncidencia;
import es.soporte.incidencias.model.Estado;
import es.soporte.incidencias.model.Incidencia;
import es.soporte.incidencias.model.Prioridad;
import es.soporte.incidencias.service.IncidenciaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("api/incidencias")
public class IncidenciaController {

    private final IncidenciaService  incidenciaService;

    public IncidenciaController(IncidenciaService incidenciaService) {
        this.incidenciaService = incidenciaService;
    }

    @GetMapping
    public List<Incidencia> listar(@RequestParam(required = false) Estado estado, @RequestParam(required = false) Prioridad prioridad) {
        return incidenciaService.listar(estado, prioridad);
    }

    @PostMapping
    public ResponseEntity<Incidencia> crear(@Valid @RequestBody NuevaIncidencia datos) {
        Incidencia creado = incidenciaService.crear(datos);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(creado);
    }

    @PatchMapping("/{id}/estado")
    public ResponseEntity<Incidencia> cambiarEstado(@PathVariable long id, @Valid @RequestBody CambioEstado datos) {
        Incidencia actualizada = incidenciaService.cambiarEstado(id, datos.estado(), datos.version());

        return ResponseEntity.ok(actualizada);
    }
}
