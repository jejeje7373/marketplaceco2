package cl.costostock.usuarios.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.costostock.usuarios.dto.LoginRequest;
import cl.costostock.usuarios.dto.RegistroRequest;
import cl.costostock.usuarios.dto.SesionResponse;
import cl.costostock.usuarios.exception.CredencialesInvalidasException;
import cl.costostock.usuarios.exception.ReglaNegocioException;
import cl.costostock.usuarios.model.Rol;
import cl.costostock.usuarios.model.Usuario;
import cl.costostock.usuarios.repository.UsuarioRepository;
import cl.costostock.usuarios.seguridad.TokenService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Login y registro. Se mockea la base de datos y el token; las contraseñas usan BCrypt de verdad. */
class AuthServiceTest {

    private final UsuarioRepository repository = mock(UsuarioRepository.class);
    private final TokenService tokenService = mock(TokenService.class);
    private final PasswordEncoder bcrypt = new BCryptPasswordEncoder(4); // costo bajo: pruebas rápidas
    private final AuthService service = new AuthService(repository, bcrypt, tokenService);

    @BeforeEach
    void preparar() {
        when(tokenService.crear(any())).thenReturn("token-de-prueba");
        when(repository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private RegistroRequest registro(Rol rol, String rut, String direccion, Double latitud, Double longitud) {
        return new RegistroRequest("Pedro Soto", " Nuevo@Correo.cl ", "+56912345678", "Clave1234", rol,
                "Almacén Central", rut, direccion, "Viña del Mar", latitud, longitud);
    }

    private RegistroRequest tienda() {
        return registro(Rol.PROVEEDOR, "76.123.456-0", "Av. Libertad 1150", -33.0128, -71.5502);
    }

    private Usuario guardado() {
        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(repository).saveAndFlush(captor.capture());
        return captor.getValue();
    }

    @Test
    void login_correcto_entrega_token_aunque_el_correo_tenga_mayusculas() {
        Usuario camila = new Usuario();
        camila.setRol(Rol.COMPRADOR);
        camila.setPasswordHash(bcrypt.encode("Comprador123"));
        when(repository.findByEmail("comprador@costostock.cl")).thenReturn(Optional.of(camila));

        SesionResponse sesion = service.login(new LoginRequest(" COMPRADOR@costostock.cl ", "Comprador123"));

        assertEquals("token-de-prueba", sesion.token());
        assertEquals(Rol.COMPRADOR, sesion.usuario().rol());
    }

    @Test
    void el_mensaje_es_igual_si_falla_el_correo_o_la_contrasena() {
        Usuario camila = new Usuario();
        camila.setPasswordHash(bcrypt.encode("Comprador123"));
        when(repository.findByEmail("existe@correo.cl")).thenReturn(Optional.of(camila));

        String claveMala = assertThrows(CredencialesInvalidasException.class,
                () -> service.login(new LoginRequest("existe@correo.cl", "otra"))).getMessage();
        String correoMalo = assertThrows(CredencialesInvalidasException.class,
                () -> service.login(new LoginRequest("nadie@correo.cl", "otra"))).getMessage();

        assertEquals(claveMala, correoMalo);
    }

    @Test
    void un_comprador_queda_activo_y_su_contrasena_no_se_guarda_en_texto_plano() {
        service.registrar(registro(Rol.COMPRADOR, null, null, null, null));

        Usuario u = guardado();
        assertTrue(u.isAprobado());
        assertEquals("nuevo@correo.cl", u.getEmail());
        assertNotEquals("Clave1234", u.getPasswordHash());
        assertTrue(bcrypt.matches("Clave1234", u.getPasswordHash()));
    }

    @Test
    void una_tienda_queda_pendiente_y_guarda_su_ubicacion_exacta() {
        service.registrar(tienda());

        Usuario u = guardado();
        assertFalse(u.isAprobado());
        assertEquals(-33.0128, u.getLatitud());
        assertEquals(-71.5502, u.getLongitud());
    }

    @Test
    void nadie_puede_registrarse_como_administrador() {
        assertThrows(ReglaNegocioException.class,
                () -> service.registrar(registro(Rol.ADMIN, null, null, null, null)));
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void no_acepta_tiendas_con_rut_direccion_o_ubicacion_invalidos() {
        // dígito verificador incorrecto, dirección sin número, Santiago y sin coordenadas
        assertThrows(ReglaNegocioException.class, () -> service.registrar(
                registro(Rol.PROVEEDOR, "76.123.456-1", "Av. Libertad 1150", -33.0128, -71.5502)));
        assertThrows(ReglaNegocioException.class, () -> service.registrar(
                registro(Rol.PROVEEDOR, "76.123.456-0", "Avenida Libertad", -33.0128, -71.5502)));
        assertThrows(ReglaNegocioException.class, () -> service.registrar(
                registro(Rol.PROVEEDOR, "76.123.456-0", "Av. Libertad 1150", -33.4489, -70.6693)));
        assertThrows(ReglaNegocioException.class, () -> service.registrar(
                registro(Rol.PROVEEDOR, "76.123.456-0", "Av. Libertad 1150", null, null)));
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void un_correo_repetido_se_rechaza_incluso_si_llegan_dos_registros_a_la_vez() {
        when(repository.existsByEmail("nuevo@correo.cl")).thenReturn(true);
        assertThrows(ReglaNegocioException.class, () -> service.registrar(tienda()));

        // el otro registro se guardó justo después de revisar: lo rechaza la columna única
        when(repository.existsByEmail("nuevo@correo.cl")).thenReturn(false);
        when(repository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("email"));
        assertThrows(ReglaNegocioException.class, () -> service.registrar(tienda()));
    }

    @Test
    void una_contrasena_que_bcrypt_no_admite_se_rechaza_con_un_mensaje() {
        RegistroRequest larga = new RegistroRequest("Pedro Soto", "nuevo@correo.cl", "+56912345678",
                "A1" + "ñ".repeat(60), Rol.COMPRADOR, null, null, null, null, null, null); // 122 bytes

        assertThrows(ReglaNegocioException.class, () -> service.registrar(larga));
    }

    @Test
    void renovar_falla_si_la_cuenta_ya_no_existe() {
        when(repository.findById(15L)).thenReturn(Optional.empty());

        assertThrows(CredencialesInvalidasException.class, () -> service.renovar(15L));
    }
}
