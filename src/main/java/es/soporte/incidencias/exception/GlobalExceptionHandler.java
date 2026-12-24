package es.soporte.incidencias.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(IncidenciaNoEncontrada.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorRespuesta incidenciaNoEncontrada(IncidenciaNoEncontrada ex) {
        return new ErrorRespuesta(
                "INCIDENCIA_NO_ENCONTRADA",
                ex.getMessage()
        );
    }

    @ExceptionHandler(IncidenciaCerrada.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorRespuesta incidenciaCerrada(IncidenciaCerrada ex) {
        return new ErrorRespuesta(
                "INCIDENCIA_CERRADA",
                ex.getMessage()
        );
    }

    @ExceptionHandler(VersionDesactualizada.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorRespuesta versionDesactualizada(VersionDesactualizada ex) {
        return new ErrorRespuesta("VERSION_DESACTUALIZADA", ex.getMessage());
    }

    @ExceptionHandler(UsuarioInvalido.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorRespuesta usuarioInvalido(UsuarioInvalido ex) {
        return new ErrorRespuesta(
                "USUARIO_INVALIDO",
                ex.getMessage()
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorRespuesta validacion(
            MethodArgumentNotValidException ex) {

        var error = ex.getBindingResult().getFieldError();

        String mensaje = error == null
                ? "Datos no válidos."
                : error.getDefaultMessage();

        return new ErrorRespuesta("VALIDACION", mensaje);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorRespuesta cuerpoInvalido() {

        return new ErrorRespuesta(
                "CUERPO_INVALIDO",
                "Revisa el formato y los valores del JSON."
        );
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorRespuesta parametroInvalido(
            MethodArgumentTypeMismatchException ex) {

        return new ErrorRespuesta(
                "PARAMETRO_INVALIDO",
                "Parámetro no válido: " + ex.getName()
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorRespuesta> errorGeneral(Exception ex) {

        // En un 405, por ejemplo, Spring ya indica los métodos permitidos en la cabecera Allow.
        if (ex instanceof ErrorResponse error
                && error.getStatusCode().is4xxClientError()) {

            return ResponseEntity.status(error.getStatusCode())
                    .headers(error.getHeaders())
                    .body(new ErrorRespuesta(
                            "HTTP_" + error.getStatusCode().value(),
                            "Solicitud no válida."
                    ));
        }

        log.error("Error interno del servidor", ex);

        return ResponseEntity.internalServerError()
                .body(new ErrorRespuesta(
                        "ERROR_INTERNO",
                        "Error interno del servidor."
                ));
    }
}
