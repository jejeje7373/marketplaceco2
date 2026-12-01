package cl.costostock.vouchers.exception;

/** Responde 403: la persona inició sesión, pero ese dato no es suyo. */
public class SinPermisoException extends RuntimeException {
    public SinPermisoException(String mensaje) {
        super(mensaje);
    }
}
