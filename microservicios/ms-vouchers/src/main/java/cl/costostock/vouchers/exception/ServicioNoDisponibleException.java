package cl.costostock.vouchers.exception;

/** ms-ofertas no respondió: HTTP 503. */
public class ServicioNoDisponibleException extends RuntimeException {
    public ServicioNoDisponibleException(String mensaje) {
        super(mensaje);
    }
}
