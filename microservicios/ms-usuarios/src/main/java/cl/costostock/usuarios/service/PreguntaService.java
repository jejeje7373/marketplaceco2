package cl.costostock.usuarios.service;

import cl.costostock.usuarios.client.OfertaRemota;
import cl.costostock.usuarios.client.OfertasClient;
import cl.costostock.usuarios.dto.PreguntaRequest;
import cl.costostock.usuarios.exception.RecursoNoEncontradoException;
import cl.costostock.usuarios.exception.ReglaNegocioException;
import cl.costostock.usuarios.exception.SinPermisoException;
import cl.costostock.usuarios.model.EstadoPregunta;
import cl.costostock.usuarios.model.Pregunta;
import cl.costostock.usuarios.repository.PreguntaRepository;
import cl.costostock.usuarios.seguridad.UsuarioActual;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Preguntas sobre las ofertas: el comprador pregunta, el administrador modera y la tienda responde. */
@Service
public class PreguntaService {

    static final int MAX_PREGUNTAS_POR_OFERTA = 2;

    private final PreguntaRepository repository;
    private final OfertasClient ofertasClient;

    public PreguntaService(PreguntaRepository repository, OfertasClient ofertasClient) {
        this.repository = repository;
        this.ofertasClient = ofertasClient;
    }

    /** El administrador ve todas; los demás, las aprobadas y las propias. */
    public List<Pregunta> listar(UsuarioActual usuario) {
        if (usuario.esAdmin()) return repository.findAll(Sort.by("fecha"));
        return repository.findByEstadoOrUsuarioIdOrderByFechaAsc(EstadoPregunta.APROBADA, usuario.id());
    }

    @Transactional
    public Pregunta preguntar(PreguntaRequest request, UsuarioActual usuario) {
        OfertaRemota oferta = ofertasClient.obtener(request.ofertaId());
        if (!"APROBADA".equals(oferta.estado())) {
            throw new ReglaNegocioException("Esta oferta no está disponible");
        }
        if (oferta.vigenciaHasta() != null && oferta.vigenciaHasta() <= System.currentTimeMillis()) {
            throw new ReglaNegocioException("Esta oferta ya expiró");
        }
        int realizadas = repository.countByOfertaIdAndUsuarioIdAndEstadoNot(
                oferta.id(), usuario.id(), EstadoPregunta.RECHAZADA);
        if (realizadas >= MAX_PREGUNTAS_POR_OFERTA) {
            throw new ReglaNegocioException("Ya hiciste las 2 preguntas permitidas");
        }
        Pregunta pregunta = new Pregunta();
        pregunta.setOfertaId(oferta.id());
        pregunta.setProveedorId(oferta.proveedorId());
        pregunta.setUsuarioId(usuario.id());
        pregunta.setNombreUsuario(usuario.nombre().split(" ")[0]); // solo se muestra el primer nombre
        pregunta.setTexto(request.texto().trim());
        pregunta.setFecha(System.currentTimeMillis());
        return repository.save(pregunta);
    }

    @Transactional
    public Pregunta moderar(Long id, EstadoPregunta estado) {
        Pregunta pregunta = buscar(id);
        if (estado == EstadoPregunta.PENDIENTE || pregunta.getEstado() != EstadoPregunta.PENDIENTE) {
            throw new ReglaNegocioException("Solo se puede aprobar o rechazar una pregunta pendiente");
        }
        pregunta.setEstado(estado);
        return repository.save(pregunta);
    }

    @Transactional
    public Pregunta responder(Long id, String respuesta, UsuarioActual usuario) {
        Pregunta pregunta = buscar(id);
        if (!pregunta.getProveedorId().equals(usuario.id())) {
            throw new SinPermisoException("Solo la tienda que publicó la oferta puede responder");
        }
        if (pregunta.getEstado() != EstadoPregunta.APROBADA) {
            throw new ReglaNegocioException("Solo se pueden responder preguntas aprobadas");
        }
        pregunta.setRespuesta(respuesta.trim());
        return repository.save(pregunta);
    }

    private Pregunta buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la pregunta " + id));
    }
}
