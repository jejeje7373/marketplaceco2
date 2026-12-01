package cl.costostock.usuarios.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.costostock.usuarios.client.VoucherRemoto;
import cl.costostock.usuarios.client.VouchersClient;
import cl.costostock.usuarios.dto.ResenaRequest;
import cl.costostock.usuarios.exception.ReglaNegocioException;
import cl.costostock.usuarios.exception.SinPermisoException;
import cl.costostock.usuarios.model.Resena;
import cl.costostock.usuarios.repository.ResenaRepository;
import cl.costostock.usuarios.seguridad.UsuarioActual;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Calificaciones: se mockea la base de datos y la llamada HTTP a ms-vouchers. */
@ExtendWith(MockitoExtension.class)
class ResenaServiceTest {

    private static final UsuarioActual CAMILA = new UsuarioActual(1L, "Camila Rojas", "COMPRADOR");
    private static final String CODIGO = "CS-ABCD-0001";

    @Mock
    private ResenaRepository repository;

    @Mock
    private VouchersClient vouchersClient;

    @InjectMocks
    private ResenaService service;

    private void compraDe(Long usuarioId, Long proveedorId, String estado) {
        when(vouchersClient.obtener(CODIGO, "token")).thenReturn(
                new VoucherRemoto(CODIGO, usuarioId, estado, List.of(new VoucherRemoto.Item(proveedorId))));
    }

    private Resena resena(Long usuarioId, int estrellas) {
        Resena r = new Resena();
        r.setUsuarioId(usuarioId);
        r.setCodigoVoucher(CODIGO);
        r.setEstrellas(estrellas);
        return r;
    }

    @Test
    void quien_compro_puede_calificar_la_tienda() {
        compraDe(1L, 8L, "RETIRADO");
        when(repository.findByCodigoVoucherAndProveedorId(CODIGO, 8L)).thenReturn(Optional.empty());
        when(repository.save(any(Resena.class))).thenAnswer(inv -> inv.getArgument(0));

        assertEquals(5, service.calificar(new ResenaRequest(CODIGO, 8L, 5), CAMILA, "token").estrellas());
    }

    @Test
    void calificar_de_nuevo_cambia_la_misma_resena() {
        Resena anterior = resena(1L, 2);
        compraDe(1L, 8L, "RETIRADO");
        when(repository.findByCodigoVoucherAndProveedorId(CODIGO, 8L)).thenReturn(Optional.of(anterior));
        when(repository.save(any(Resena.class))).thenAnswer(inv -> inv.getArgument(0));

        service.calificar(new ResenaRequest(CODIGO, 8L, 4), CAMILA, "token");

        ArgumentCaptor<Resena> guardada = ArgumentCaptor.forClass(Resena.class);
        verify(repository).save(guardada.capture());
        assertSame(anterior, guardada.getValue());
        assertEquals(4, anterior.getEstrellas());
    }

    @Test
    void no_se_puede_calificar_una_tienda_que_no_esta_en_la_compra() {
        compraDe(1L, 8L, "RETIRADO");

        assertThrows(SinPermisoException.class,
                () -> service.calificar(new ResenaRequest(CODIGO, 9L, 1), CAMILA, "token"));
        verify(repository, never()).save(any());
    }

    @Test
    void no_se_puede_calificar_antes_de_retirar() {
        compraDe(1L, 8L, "EMITIDO");

        assertThrows(ReglaNegocioException.class,
                () -> service.calificar(new ResenaRequest(CODIGO, 8L, 5), CAMILA, "token"));
        verify(repository, never()).save(any());
    }

    @Test
    void no_se_puede_calificar_con_la_compra_de_otra_persona() {
        compraDe(3L, 8L, "RETIRADO");

        assertThrows(SinPermisoException.class,
                () -> service.calificar(new ResenaRequest(CODIGO, 8L, 1), CAMILA, "token"));
        verify(repository, never()).save(any());
    }

    @Test
    void el_codigo_del_voucher_solo_se_muestra_a_su_dueno() {
        when(repository.findAll()).thenReturn(List.of(resena(1L, 5), resena(3L, 4)));

        var lista = service.listar(CAMILA);

        assertEquals(CODIGO, lista.get(0).codigoVoucher());
        assertNull(lista.get(1).codigoVoucher());
    }
}
