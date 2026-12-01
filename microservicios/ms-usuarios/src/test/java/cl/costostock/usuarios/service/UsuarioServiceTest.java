package cl.costostock.usuarios.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.costostock.usuarios.exception.RecursoNoEncontradoException;
import cl.costostock.usuarios.exception.ReglaNegocioException;
import cl.costostock.usuarios.model.Rol;
import cl.costostock.usuarios.model.Usuario;
import cl.costostock.usuarios.repository.UsuarioRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Tiendas públicas y validación de proveedores. */
@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository repository;

    @InjectMocks
    private UsuarioService service;

    private Usuario cuenta(Rol rol, boolean aprobado) {
        Usuario u = new Usuario();
        u.setId(15L);
        u.setNombre("Diego Muñoz");
        u.setNombreComercial("PetWorld");
        u.setRol(rol);
        u.setAprobado(aprobado);
        return u;
    }

    @Test
    void las_tiendas_muestran_su_nombre_comercial_y_no_el_de_la_persona() {
        when(repository.findByRolAndAprobadoOrderByIdDesc(Rol.PROVEEDOR, true))
                .thenReturn(List.of(cuenta(Rol.PROVEEDOR, true)));

        assertEquals("PetWorld", service.tiendas().get(0).nombre());
    }

    @Test
    void aprobar_activa_la_tienda() {
        when(repository.findById(15L)).thenReturn(Optional.of(cuenta(Rol.PROVEEDOR, false)));
        when(repository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        assertTrue(service.aprobar(15L).aprobado());
    }

    @Test
    void rechazar_elimina_solo_cuentas_pendientes() {
        Usuario pendiente = cuenta(Rol.PROVEEDOR, false);
        when(repository.findById(15L)).thenReturn(Optional.of(pendiente));
        service.rechazar(15L);
        verify(repository).delete(pendiente);

        Usuario aprobada = cuenta(Rol.PROVEEDOR, true);
        Usuario comprador = cuenta(Rol.COMPRADOR, true);
        when(repository.findById(8L)).thenReturn(Optional.of(aprobada));
        when(repository.findById(1L)).thenReturn(Optional.of(comprador));
        assertThrows(ReglaNegocioException.class, () -> service.rechazar(8L));
        assertThrows(ReglaNegocioException.class, () -> service.rechazar(1L));
        verify(repository, never()).delete(aprobada);
        verify(repository, never()).delete(comprador);
    }

    @Test
    void aprobar_una_cuenta_que_no_existe_lanza_404() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> service.aprobar(99L));
    }
}
