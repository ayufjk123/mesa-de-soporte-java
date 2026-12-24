package es.soporte.incidencias.dto;

import es.soporte.incidencias.model.Estado;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record CambioEstado(
        @NotNull(message = "El estado es obligatorio.") Estado estado,
        @NotNull(message = "La versión es obligatoria.")
        @PositiveOrZero(message = "La versión no puede ser negativa.") Long version
) {
}
