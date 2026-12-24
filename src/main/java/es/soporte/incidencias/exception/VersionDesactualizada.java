package es.soporte.incidencias.exception;

public class VersionDesactualizada extends RuntimeException {
    public VersionDesactualizada() {
        super("La incidencia ha cambiado. Vuelve a consultarla antes de guardar.");
    }
}
