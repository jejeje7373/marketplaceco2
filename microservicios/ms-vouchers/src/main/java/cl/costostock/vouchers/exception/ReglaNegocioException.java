package cl.costostock.vouchers.exception;

/** Petición con formato válido pero que rompe una regla del negocio: HTTP 409. */
public class ReglaNegocioException extends RuntimeException {
    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
