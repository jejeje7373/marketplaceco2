package cl.costostock.ofertas.exception;

/** Se transforma en una respuesta HTTP 404 (ver ManejadorErrores). */
public class RecursoNoEncontradoException extends RuntimeException {
    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
