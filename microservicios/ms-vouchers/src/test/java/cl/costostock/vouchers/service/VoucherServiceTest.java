package cl.costostock.vouchers.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.costostock.vouchers.client.OfertaRemota;
import cl.costostock.vouchers.client.OfertasClient;
import cl.costostock.vouchers.dto.CrearVoucherRequest;
import cl.costostock.vouchers.dto.VoucherResponse;
import cl.costostock.vouchers.exception.RecursoNoEncontradoException;
import cl.costostock.vouchers.exception.ReglaNegocioException;
import cl.costostock.vouchers.exception.ServicioNoDisponibleException;
import cl.costostock.vouchers.exception.SinPermisoException;
import cl.costostock.vouchers.model.EstadoVoucher;
import cl.costostock.vouchers.model.Voucher;
import cl.costostock.vouchers.model.VoucherItem;
import cl.costostock.vouchers.repository.VoucherRepository;
import cl.costostock.vouchers.seguridad.UsuarioActual;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;

/**
 * Prueba la emisión y el ciclo de vida de los vouchers.
 * Se mockean la base de datos (VoucherRepository) y la llamada HTTP a ms-ofertas (OfertasClient).
 */
@ExtendWith(MockitoExtension.class)
class VoucherServiceTest {

    @Mock
    private VoucherRepository repository;

    @Mock
    private OfertasClient ofertasClient;

    @InjectMocks
    private VoucherService service;

    private static final UsuarioActual CAMILA = new UsuarioActual(1L, "Camila Rojas", "COMPRADOR");
    private static final UsuarioActual ANA = new UsuarioActual(3L, "Ana Fuentes", "COMPRADOR");

    private final OfertaRemota pan = new OfertaRemota(1L, 8L, "Pan integral", 990, 30, "Av. Libertad 1150", "Viña del Mar", 2.5);
    private final OfertaRemota arroz = new OfertaRemota(2L, 8L, "Arroz 5kg", 4590, 25, "Av. Libertad 1150", "Viña del Mar", 1.8);

    private Voucher voucher(EstadoVoucher estado) {
        Voucher v = new Voucher();
        v.setCodigo("CS-ABCD-0001");
        v.setUsuarioId(CAMILA.id());
        v.setEstado(estado);
        VoucherItem item = new VoucherItem();
        item.setOfertaId(1L);
        item.setCantidad(2);
        v.agregarItem(item);
        return v;
    }

    @Test
    void crear_calcula_total_y_co2_con_los_precios_del_servidor() {
        when(ofertasClient.obtener(1L)).thenReturn(pan);
        when(ofertasClient.obtener(2L)).thenReturn(arroz);
        when(repository.existsByCodigo(anyString())).thenReturn(false);
        when(repository.saveAndFlush(any(Voucher.class))).thenAnswer(inv -> inv.getArgument(0));

        VoucherResponse r = service.crear(new CrearVoucherRequest(List.of(
                new CrearVoucherRequest.Item(1L, 2),
                new CrearVoucherRequest.Item(2L, 1))), CAMILA);

        assertEquals(990 * 2 + 4590, r.total());
        assertEquals(2.5 * 2 + 1.8, r.co2TotalKg(), 0.001);
        assertEquals(EstadoVoucher.EMITIDO, r.estado());
        assertEquals(CAMILA.id(), r.usuarioId()); // el comprador sale del token
        assertTrue(r.codigo().matches("CS-[A-Z]{4}-\\d{4}"));
        verify(ofertasClient).descontarStock(1L, 2);
        verify(ofertasClient).descontarStock(2L, 1);
    }

    @Test
    void crear_suma_cantidades_de_la_misma_oferta() {
        when(ofertasClient.obtener(1L)).thenReturn(pan);
        when(repository.existsByCodigo(anyString())).thenReturn(false);
        when(repository.saveAndFlush(any(Voucher.class))).thenAnswer(inv -> inv.getArgument(0));

        VoucherResponse r = service.crear(new CrearVoucherRequest(List.of(
                new CrearVoucherRequest.Item(1L, 1),
                new CrearVoucherRequest.Item(1L, 2))), CAMILA);

        assertEquals(1, r.items().size());
        assertEquals(3, r.items().get(0).cantidad());
        verify(ofertasClient).descontarStock(1L, 3);
    }

    @Test
    void crear_devuelve_el_stock_si_una_oferta_falla() {
        when(ofertasClient.obtener(1L)).thenReturn(pan);
        when(ofertasClient.obtener(2L)).thenReturn(arroz);
        // lenient: el mock también recibe la llamada de la oferta 1, que no debe fallar
        org.mockito.Mockito.lenient()
                .doThrow(new ReglaNegocioException("Solo quedan 0 unidades de Arroz 5kg"))
                .when(ofertasClient).descontarStock(2L, 1);

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> service.crear(new CrearVoucherRequest(List.of(
                        new CrearVoucherRequest.Item(1L, 2),
                        new CrearVoucherRequest.Item(2L, 1))), CAMILA));

        assertEquals("Solo quedan 0 unidades de Arroz 5kg", error.getMessage());
        verify(ofertasClient).reponerStock(Map.of(1L, 2)); // compensación del primer descuento
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void crear_devuelve_el_stock_si_no_se_puede_guardar_el_voucher() {
        when(ofertasClient.obtener(1L)).thenReturn(pan);
        when(repository.existsByCodigo(anyString())).thenReturn(false);
        when(repository.saveAndFlush(any(Voucher.class))).thenThrow(new DataIntegrityViolationException("texto largo"));

        assertThrows(DataIntegrityViolationException.class, () -> service.crear(
                new CrearVoucherRequest(List.of(new CrearVoucherRequest.Item(1L, 2))), CAMILA));

        verify(ofertasClient).reponerStock(Map.of(1L, 2));
    }

    @Test
    void si_la_compensacion_tambien_falla_se_informa_el_error_original() {
        when(ofertasClient.obtener(1L)).thenReturn(pan);
        when(repository.existsByCodigo(anyString())).thenReturn(false);
        when(repository.saveAndFlush(any(Voucher.class))).thenThrow(new DataIntegrityViolationException("original"));
        doThrow(new ServicioNoDisponibleException("caído")).when(ofertasClient).reponerStock(Map.of(1L, 2));

        assertThrows(DataIntegrityViolationException.class, () -> service.crear(
                new CrearVoucherRequest(List.of(new CrearVoucherRequest.Item(1L, 2))), CAMILA));
    }

    @Test
    void crear_rechaza_un_total_demasiado_alto_y_devuelve_el_stock() {
        when(ofertasClient.obtener(1L)).thenReturn(
                new OfertaRemota(1L, 8L, "Caro", 10_000_000, 9_999, "Av. Libertad 1150", "Viña del Mar", 2.5));
        when(repository.existsByCodigo(anyString())).thenReturn(false);

        assertThrows(ReglaNegocioException.class, () -> service.crear(
                new CrearVoucherRequest(List.of(new CrearVoucherRequest.Item(1L, 9_999))), CAMILA));

        verify(ofertasClient).reponerStock(Map.of(1L, 9_999));
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void crear_es_idempotente_si_llega_la_misma_idempotency_key() {
        Voucher existente = voucher(EstadoVoucher.EMITIDO);
        existente.setIdempotencyKey("clave-123");
        when(repository.findByIdempotencyKey("clave-123")).thenReturn(Optional.of(existente));

        VoucherResponse r = service.crear(
                new CrearVoucherRequest(List.of(new CrearVoucherRequest.Item(1L, 2)), "clave-123"), CAMILA);

        assertEquals("CS-ABCD-0001", r.codigo());
        verify(ofertasClient, never()).descontarStock(any(), any(Integer.class));
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void crear_compensa_si_descontar_falla_por_timeout_o_servicio_no_disponible() {
        when(ofertasClient.obtener(1L)).thenReturn(pan);
        when(ofertasClient.descontarStock(1L, 2)).thenThrow(new ServicioNoDisponibleException("timeout"));

        assertThrows(ServicioNoDisponibleException.class, () -> service.crear(
                new CrearVoucherRequest(List.of(new CrearVoucherRequest.Item(1L, 2))), CAMILA));

        verify(ofertasClient).reponerStock(Map.of(1L, 2));
    }

    @Test
    void marcar_retirado_cambia_el_estado() {
        when(repository.buscarParaModificar("CS-ABCD-0001")).thenReturn(Optional.of(voucher(EstadoVoucher.EMITIDO)));
        when(repository.save(any(Voucher.class))).thenAnswer(inv -> inv.getArgument(0));

        assertEquals(EstadoVoucher.RETIRADO, service.cambiarEstado("CS-ABCD-0001", EstadoVoucher.RETIRADO, CAMILA).estado());
    }

    @Test
    void no_se_puede_retirar_dos_veces() {
        when(repository.buscarParaModificar("CS-ABCD-0001")).thenReturn(Optional.of(voucher(EstadoVoucher.RETIRADO)));

        assertThrows(ReglaNegocioException.class,
                () -> service.cambiarEstado("CS-ABCD-0001", EstadoVoucher.RETIRADO, CAMILA));
    }

    @Test
    void anular_repone_stock_y_borra() {
        Voucher v = voucher(EstadoVoucher.EMITIDO);
        when(repository.buscarParaModificar("CS-ABCD-0001")).thenReturn(Optional.of(v));

        service.anular("CS-ABCD-0001", CAMILA);

        // primero se borra (flush) y después se repone: si ms-ofertas falla, el borrado se deshace
        InOrder orden = inOrder(repository, ofertasClient);
        orden.verify(repository).delete(v);
        orden.verify(repository).flush();
        orden.verify(ofertasClient).reponerStock(Map.of(1L, 2));
    }

    @Test
    void no_se_puede_anular_un_voucher_retirado() {
        when(repository.buscarParaModificar("CS-ABCD-0001")).thenReturn(Optional.of(voucher(EstadoVoucher.RETIRADO)));

        assertThrows(ReglaNegocioException.class, () -> service.anular("CS-ABCD-0001", CAMILA));
        verify(ofertasClient, never()).reponerStock(any());
    }

    @Test
    void obtener_lanza_404_si_no_existe() {
        when(repository.findByCodigo("NO-EXISTE")).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> service.obtener("NO-EXISTE", CAMILA));
    }

    @Test
    void nadie_puede_ver_retirar_ni_anular_el_voucher_de_otra_persona() {
        when(repository.findByCodigo("CS-ABCD-0001")).thenReturn(Optional.of(voucher(EstadoVoucher.EMITIDO)));
        when(repository.buscarParaModificar("CS-ABCD-0001")).thenReturn(Optional.of(voucher(EstadoVoucher.EMITIDO)));

        assertThrows(SinPermisoException.class, () -> service.obtener("CS-ABCD-0001", ANA));
        assertThrows(SinPermisoException.class,
                () -> service.cambiarEstado("CS-ABCD-0001", EstadoVoucher.RETIRADO, ANA));
        assertThrows(SinPermisoException.class, () -> service.anular("CS-ABCD-0001", ANA));
        verify(repository, never()).delete(any());
        verify(ofertasClient, never()).reponerStock(any());

        // el administrador sí puede consultarlo
        assertEquals("CS-ABCD-0001", service.obtener("CS-ABCD-0001", new UsuarioActual(2L, "Admin", "ADMIN")).codigo());
    }

    @Test
    void cada_perfil_lista_solo_lo_que_le_corresponde() {
        service.listar(CAMILA);
        verify(repository).findByUsuarioIdOrderByFechaDesc(1L);

        service.listar(new UsuarioActual(8L, "Almacén Central", "PROVEEDOR"));
        verify(repository).buscarPorProveedor(8L);

        verify(repository, never()).findAll(any(Sort.class));
        service.listar(new UsuarioActual(2L, "Admin", "ADMIN"));
        verify(repository).findAll(any(Sort.class));
    }
}
