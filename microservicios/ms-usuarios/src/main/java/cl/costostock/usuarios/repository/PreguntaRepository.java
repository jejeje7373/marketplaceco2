package cl.costostock.usuarios.repository;

import cl.costostock.usuarios.model.EstadoPregunta;
import cl.costostock.usuarios.model.Pregunta;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso a la tabla "preguntas". */
public interface PreguntaRepository extends JpaRepository<Pregunta, Long> {

    /** Las publicadas más las propias, aunque sigan en revisión. */
    List<Pregunta> findByEstadoOrUsuarioIdOrderByFechaAsc(EstadoPregunta estado, Long usuarioId);

    /** Cuenta las preguntas de una persona en una oferta, sin las de cierto estado (las rechazadas). */
    int countByOfertaIdAndUsuarioIdAndEstadoNot(Long ofertaId, Long usuarioId, EstadoPregunta estado);
}
