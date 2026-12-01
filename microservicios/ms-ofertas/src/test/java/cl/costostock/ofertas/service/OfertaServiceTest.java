package cl.costostock.ofertas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.costostock.ofertas.dto.OfertaRequest;
import cl.costostock.ofertas.dto.ReponerStockRequest;
import cl.costostock.ofertas.exception.RecursoNoEncontradoException;
import cl.costostock.ofertas.exception.ReglaNegocioException;
import cl.costostock.ofertas.model.EstadoOferta;
import cl.costostock.ofertas.model.Oferta;
import cl.costostock.ofertas.repository.OfertaRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Prueba las reglas de negocio del servicio. El repositorio (base de datos) se reemplaza por un mock. */
@ExtendWith(MockitoExtension.class)
class OfertaServiceTest {

    @Mock
    private OfertaRepository repository;

    @InjectMocks
    private OfertaService service;

    private static final long EN_UNA_HORA = System.currentTimeMillis() + 3_600_000L;

    private OfertaRequest request(int original, int oferta) {
        return request(original, oferta, EN_UNA_HORA, "Viña del Mar", -33.01, -71.55);
    }

    private OfertaRequest request(int original, int oferta, long vigencia, String comuna, double lat, double lon) {
        return new OfertaRequest(8L, "Almacén Central", "Pan integral", "Pan de molde que vence mañana",
                "Alimentos", original, oferta, 10, vigencia, "Av. Libertad 1150", comuna,
                lat, lon, "categoria:Alimentos", 2.5, null);
    }

    private Oferta oferta(int stock, EstadoOferta estado, long vigencia) {
        Oferta o = new Oferta();
        o.setId(1L);
        o.setNombre("Pan integral");
        o.setStock(stock);
        o.setEstado(estado);
        o.setVigenciaHasta(vigencia);
        return o;
    }

    @Test
    void crear_guarda_la_oferta_aprobada() {
        when(repository.save(any(Oferta.class))).thenAnswer(inv -> inv.getArgument(0));

        Oferta creada = service.crear(request(2790, 990));

        assertEquals("Pan integral", creada.getNombre());
        assertEquals(EstadoOferta.APROBADA, creada.getEstado());
        assertEquals(990, creada.getPrecioOferta());
    }

    @Test
    void crear_rechaza_precio_de_oferta_mayor_al_original() {
        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> service.crear(request(1000, 1500)));

        assertEquals("El precio de oferta debe ser menor al precio original", error.getMessage());
        verify(repository, never()).save(any());
    }

    @Test
    void obtener_lanza_404_si_no_existe() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> service.obtener(99L));
    }

    @Test
    void listar_por_proveedor_usa_el_filtro_de_proveedor() {
        when(repository.findByProveedorIdOrderByCreadoEnDesc(8L)).thenReturn(List.of(new Oferta()));

        assertEquals(1, service.listar(null, 8L).size());
    }

    @Test
    void descontar_stock_usa_la_instruccion_atomica_y_no_save() {
        when(repository.descontarStock(eq(1L), eq(3), anyLong())).thenReturn(1);
        when(repository.findById(1L)).thenReturn(Optional.of(oferta(7, EstadoOferta.APROBADA, EN_UNA_HORA)));

        assertEquals(7, service.descontarStock(1L, 3).getStock());
        verify(repository, never()).save(any());
    }

    @Test
    void reponer_stock_actualiza_ordenado_por_id() {
        service.reponerStock(List.of(new ReponerStockRequest.Item(9L, 1), new ReponerStockRequest.Item(2L, 4)));

        InOrder orden = inOrder(repository);
        orden.verify(repository).reponerStock(2L, 4);
        orden.verify(repository).reponerStock(9L, 1);
    }

    private OfertaRequest con(long vigencia, String comuna, double latitud, double longitud) {
        return request(2790, 990, vigencia, comuna, latitud, longitud);
    }

    @Test
    void crear_rechaza_una_vigencia_pasada() {
        assertThrows(ReglaNegocioException.class, () -> service.crear(con(1L, "Viña del Mar", -33.01, -71.55)));
        verify(repository, never()).save(any());
    }

    @Test
    void crear_rechaza_comunas_y_coordenadas_fuera_de_la_region() {
        // Santiago por comuna, y Santiago por coordenadas aunque la comuna diga Viña del Mar
        assertThrows(ReglaNegocioException.class, () -> service.crear(con(EN_UNA_HORA, "Santiago", -33.01, -71.55)));
        assertThrows(ReglaNegocioException.class,
                () -> service.crear(con(EN_UNA_HORA, "Viña del Mar", -33.4489, -70.6693)));
    }

    @Test
    void se_puede_editar_una_oferta_vencida_pero_no_darle_otra_fecha_pasada() {
        when(repository.findById(1L)).thenAnswer(inv -> Optional.of(oferta(10, EstadoOferta.APROBADA, 1L)));
        when(repository.save(any(Oferta.class))).thenAnswer(inv -> inv.getArgument(0));

        assertEquals(990, service.actualizar(1L, con(1L, "Viña del Mar", -33.01, -71.55)).getPrecioOferta());
        assertThrows(ReglaNegocioException.class,
                () -> service.actualizar(1L, con(2L, "Viña del Mar", -33.01, -71.55)));
    }

    @Test
    void descontar_stock_falla_si_no_alcanza() {
        when(repository.findById(1L)).thenReturn(Optional.of(oferta(2, EstadoOferta.APROBADA, EN_UNA_HORA)));

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> service.descontarStock(1L, 3));
        assertEquals("Solo quedan 2 unidades de Pan integral", error.getMessage());
    }

    @Test
    void descontar_stock_falla_si_la_oferta_expiro() {
        when(repository.findById(1L)).thenReturn(Optional.of(oferta(10, EstadoOferta.APROBADA, 1L)));

        assertThrows(ReglaNegocioException.class, () -> service.descontarStock(1L, 1));
    }

    @Test
    void descontar_stock_falla_si_la_oferta_no_esta_aprobada() {
        when(repository.findById(1L)).thenReturn(Optional.of(oferta(10, EstadoOferta.PENDIENTE, EN_UNA_HORA)));

        assertThrows(ReglaNegocioException.class, () -> service.descontarStock(1L, 1));
    }

    @Test
    void eliminar_lanza_404_si_no_existe() {
        when(repository.existsById(5L)).thenReturn(false);

        assertThrows(RecursoNoEncontradoException.class, () -> service.eliminar(5L));
        verify(repository, never()).deleteById(any());
    }
}
