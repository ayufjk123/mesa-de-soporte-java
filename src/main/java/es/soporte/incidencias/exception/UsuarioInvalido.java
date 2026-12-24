package es.soporte.incidencias.exception;

public class UsuarioInvalido extends RuntimeException {
    public UsuarioInvalido(String message) {
        super(message);
    }
}
