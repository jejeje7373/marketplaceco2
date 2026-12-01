package cl.costostock.usuarios.exception;

/** Responde 503: otro microservicio no contesta. */
public class ServicioNoDisponibleException extends RuntimeException {
    public ServicioNoDisponibleException(String mensaje) {
        super(mensaje);
    }
}
