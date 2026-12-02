package cl.costostock.usuarios.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.costostock.usuarios.client.OfertaRemota;
import cl.costostock.usuarios.client.OfertasClient;
import cl.costostock.usuarios.dto.PreguntaRequest;
import cl.costostock.usuarios.exception.ReglaNegocioException;
import cl.costostock.usuarios.exception.SinPermisoException;
import cl.costostock.usuarios.model.EstadoPregunta;
import cl.costostock.usuarios.model.Pregunta;
import cl.costostock.usuarios.repository.PreguntaRepository;
import cl.costostock.usuarios.seguridad.UsuarioActual;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

/** Preguntas: se mockea la base de datos y la llamada HTTP a ms-ofertas. */
@ExtendWith(MockitoExtension.class)
class PreguntaServiceTest {

    private static final UsuarioActual CAMILA = new UsuarioActual(1L, "Camila Rojas", "COMPRADOR");
    private static final UsuarioActual ALMACEN = new UsuarioActual(8L, "Almacén Central", "PROVEEDOR");
    private static final UsuarioActual OTRA_TIENDA = new UsuarioActual(9L, "TechZone", "PROVEEDOR");
    private static final PreguntaRequest PREGUNTA = new PreguntaRequest(4L, " ¿Se puede congelar? ");

    @Mock
    private PreguntaRepository repository;

    @Mock
    private OfertasClient ofertasClient;

    @InjectMocks
    private PreguntaService service;

    private void hay(EstadoPregunta estado) {
        Pregunta p = new Pregunta();
        p.setId(1L);
        p.setProveedorId(ALMACEN.id());
        p.setEstado(estado);
        when(repository.findById(1L)).thenReturn(Optional.of(p));
    }

    @Test
    void la_pregunta_queda_pendiente_y_guarda_al_dueno_de_la_oferta() {
        when(ofertasClient.obtener(4L)).thenReturn(new OfertaRemota(4L, 8L, "APROBADA"));
        when(repository.save(any(Pregunta.class))).thenAnswer(inv -> inv.getArgument(0));

        Pregunta p = service.preguntar(PREGUNTA, CAMILA);

        assertEquals(EstadoPregunta.PENDIENTE, p.getEstado());
        assertEquals(8L, p.getProveedorId());
        assertEquals("Camila", p.getNombreUsuario()); // no se publica el apellido
        assertEquals("¿Se puede congelar?", p.getTexto());
    }

    @Test
    void no_se_permite_una_tercera_pregunta() {
        when(ofertasClient.obtener(4L)).thenReturn(new OfertaRemota(4L, 8L, "APROBADA"));
        when(repository.countByOfertaIdAndUsuarioIdAndEstadoNot(4L, 1L, EstadoPregunta.RECHAZADA)).thenReturn(2);

        assertThrows(ReglaNegocioException.class, () -> service.preguntar(PREGUNTA, CAMILA));
        verify(repository, never()).save(any());
    }

    @Test
    void no_se_puede_preguntar_por_una_oferta_sin_aprobar() {
        when(ofertasClient.obtener(4L)).thenReturn(new OfertaRemota(4L, 8L, "PENDIENTE"));

        assertThrows(ReglaNegocioException.class, () -> service.preguntar(PREGUNTA, CAMILA));
    }

    @Test
    void no_se_puede_preguntar_por_una_oferta_expirada() {
        when(ofertasClient.obtener(4L)).thenReturn(new OfertaRemota(4L, 8L, "APROBADA", 1L));

        assertThrows(ReglaNegocioException.class, () -> service.preguntar(PREGUNTA, CAMILA));
        verify(repository, never()).save(any());
    }

    @Test
    void solo_la_tienda_de_la_oferta_puede_responder() {
        hay(EstadoPregunta.APROBADA);
        when(repository.save(any(Pregunta.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThrows(SinPermisoException.class, () -> service.responder(1L, "Sí", OTRA_TIENDA));
        assertEquals("Sí", service.responder(1L, " Sí ", ALMACEN).getRespuesta());
    }

    @Test
    void una_pregunta_pendiente_no_se_puede_responder() {
        hay(EstadoPregunta.PENDIENTE);

        assertThrows(ReglaNegocioException.class, () -> service.responder(1L, "Sí", ALMACEN));
    }

    @Test
    void solo_se_moderan_preguntas_pendientes() {
        hay(EstadoPregunta.PENDIENTE);
        when(repository.save(any(Pregunta.class))).thenAnswer(inv -> inv.getArgument(0));

        assertEquals(EstadoPregunta.APROBADA, service.moderar(1L, EstadoPregunta.APROBADA).getEstado());
        // ya está aprobada: no se puede volver a moderar
        assertThrows(ReglaNegocioException.class, () -> service.moderar(1L, EstadoPregunta.RECHAZADA));
    }

    @Test
    void el_administrador_ve_todas_y_los_demas_solo_las_que_les_corresponden() {
        service.listar(CAMILA);
        verify(repository).findByEstadoOrUsuarioIdOrderByFechaAsc(EstadoPregunta.APROBADA, 1L);
        verify(repository, never()).findAll(any(Sort.class));

        service.listar(new UsuarioActual(2L, "Admin", "ADMIN"));
        verify(repository).findAll(any(Sort.class));
    }
}
