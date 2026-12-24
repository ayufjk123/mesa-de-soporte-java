package es.soporte.incidencias.exception;

public class IncidenciaCerrada extends RuntimeException {
    public IncidenciaCerrada(String message) {
        super(message);
    }
}
