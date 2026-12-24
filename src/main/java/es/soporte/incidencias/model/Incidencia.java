package es.soporte.incidencias.model;

import java.time.OffsetDateTime;

public record Incidencia(long id, String titulo, String descripcion, Prioridad prioridad,
                         Estado estado, OffsetDateTime fechaCreacion, Long usuarioId, String usuarioNombre,
                         long version) {
}
