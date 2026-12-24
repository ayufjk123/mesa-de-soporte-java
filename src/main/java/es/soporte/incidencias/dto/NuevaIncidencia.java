package es.soporte.incidencias.dto;

import es.soporte.incidencias.model.Prioridad;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record NuevaIncidencia(
        @NotBlank(message = "El título es obligatorio.")
        @Size(max = 100, message = "El título admite hasta 100 caracteres.") String titulo,
        String descripcion,
        @NotNull(message = "La prioridad es obligatoria.") Prioridad prioridad,
        @Positive(message = "El identificador de usuario debe ser positivo.") Long usuarioId) {
}
