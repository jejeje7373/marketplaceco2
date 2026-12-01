package cl.costostock.usuarios.config;

import cl.costostock.usuarios.model.EstadoPregunta;
import cl.costostock.usuarios.model.Pregunta;
import cl.costostock.usuarios.model.Resena;
import cl.costostock.usuarios.model.Rol;
import cl.costostock.usuarios.model.Usuario;
import cl.costostock.usuarios.repository.PreguntaRepository;
import cl.costostock.usuarios.repository.ResenaRepository;
import cl.costostock.usuarios.repository.UsuarioRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Carga datos ficticios la primera vez que arranca el microservicio (tabla vacía).
 * Los usuarios se guardan en orden, por eso las tiendas reciben los ids 8 a 14, los mismos
 * que usan las ofertas iniciales de ms-ofertas. No contiene información personal real.
 */
@Component
public class DatosIniciales implements CommandLineRunner {

    private static final long HORA = 3_600_000L;
    private static final long DIA = 24 * HORA;

    private final UsuarioRepository usuarios;
    private final ResenaRepository resenas;
    private final PreguntaRepository preguntas;
    private final PasswordEncoder passwordEncoder;

    public DatosIniciales(UsuarioRepository usuarios, ResenaRepository resenas,
                          PreguntaRepository preguntas, PasswordEncoder passwordEncoder) {
        this.usuarios = usuarios;
        this.resenas = resenas;
        this.preguntas = preguntas;
        this.passwordEncoder = passwordEncoder;
    }

    /** Con @Transactional se guardan todos los datos o ninguno. */
    @Override
    @Transactional
    public void run(String... args) {
        if (usuarios.count() > 0) return;
        usuarios.saveAll(usuariosFicticios());
        resenas.saveAll(resenasFicticias());
        preguntas.saveAll(preguntasFicticias());
    }

    private List<Usuario> usuariosFicticios() {
        List<Usuario> lista = new ArrayList<>();
        lista.add(persona("Camila Rojas", "comprador@costostock.cl", "Comprador123", Rol.COMPRADOR)); // id 1
        lista.add(persona("Admin Costo Stock", "admin@costostock.cl", "Admin1234", Rol.ADMIN));       // id 2
        List<String> clientes = List.of("Ana Fuentes", "Jorge Vidal", "Valentina Araya", "Matías Torres", "Sofía Reyes");
        for (int i = 0; i < clientes.size(); i++) { // ids 3 a 7
            lista.add(persona(clientes.get(i), "cliente" + (i + 1) + "@costostock.cl", "Cliente123", Rol.COMPRADOR));
        }
        // ids 8 a 14: tiendas aprobadas
        lista.add(tienda("Pedro Soto", "proveedor@costostock.cl", "Almacén Central", "76.123.456-0", "Av. Libertad 1150", "Viña del Mar", -33.0128, -71.5502));
        lista.add(tienda("Laura Pérez", "techzone@costostock.cl", "TechZone", "77.654.321-7", "Av. Pedro Montt 2010", "Valparaíso", -33.0490, -71.6115));
        lista.add(tienda("Rodrigo Lagos", "bodegapuerto@costostock.cl", "Bodega Puerto", "76.555.111-0", "Blanco 1131", "Valparaíso", -33.0395, -71.6280));
        lista.add(tienda("Marcela Díaz", "casadeco@costostock.cl", "Casa & Deco", "77.222.333-1", "Av. Los Carrera 880", "Quilpué", -33.0470, -71.4410));
        lista.add(tienda("Felipe Navarro", "outlet@costostock.cl", "Outlet Concón", "76.888.999-6", "Av. Borgoño 21300", "Concón", -32.9360, -71.5420));
        lista.add(tienda("Daniela Silva", "mascotas@costostock.cl", "Mascotas Feliz", "77.444.555-2", "Av. Valparaíso 650", "Villa Alemana", -33.0430, -71.3720));
        lista.add(tienda("Andrés Bravo", "frutos@costostock.cl", "Frutos del Valle", "76.333.444-9", "O'Higgins 220", "Quillota", -32.8805, -71.2475));
        // id 15: espera que el administrador la valide
        Usuario petWorld = tienda("Diego Muñoz", "petworld@costostock.cl", "PetWorld", "78.111.222-4", "Av. Urmeneta 400", "Limache", -32.9850, -71.2750);
        petWorld.setAprobado(false);
        lista.add(petWorld);
        return lista;
    }

    private Usuario persona(String nombre, String email, String password, Rol rol) {
        Usuario u = new Usuario();
        u.setNombre(nombre);
        u.setEmail(email);
        u.setTelefono("+56900000000");
        u.setPasswordHash(passwordEncoder.encode(password));
        u.setRol(rol);
        return u;
    }

    private Usuario tienda(String contacto, String email, String comercio, String rut,
                           String direccion, String comuna, double latitud, double longitud) {
        Usuario u = persona(contacto, email, "Proveedor123", Rol.PROVEEDOR);
        u.setNombreComercial(comercio);
        u.setRut(rut);
        u.setDireccion(direccion);
        u.setComuna(comuna);
        u.setLatitud(latitud);
        u.setLongitud(longitud);
        return u;
    }

    /** Calificaciones de los clientes ficticios (ids 3 a 7) a cada tienda. */
    private List<Resena> resenasFicticias() {
        List<Resena> lista = new ArrayList<>();
        calificaciones(lista, 8, 5, 5, 5, 4, 5, 4, 5, 5, 4, 5, 5, 4);
        calificaciones(lista, 9, 5, 4, 4, 3, 5, 4, 5, 4);
        calificaciones(lista, 10, 5, 4, 5, 4, 4, 5, 4, 5, 4);
        calificaciones(lista, 11, 4, 3, 5, 4, 4);
        calificaciones(lista, 12, 5, 5, 4, 5, 4, 5);
        calificaciones(lista, 13, 5, 5, 5, 4, 5, 5, 4);
        calificaciones(lista, 14, 4, 5, 3, 4);
        return lista;
    }

    private void calificaciones(List<Resena> lista, long tiendaId, int... estrellas) {
        for (int valor : estrellas) {
            int numero = lista.size() + 1;
            Resena r = new Resena();
            r.setProveedorId(tiendaId);
            r.setUsuarioId(3L + numero % 5);
            r.setCodigoVoucher(String.format("CS-HIST-%04d", numero));
            r.setEstrellas(valor);
            r.setFecha(System.currentTimeMillis() - numero * DIA);
            lista.add(r);
        }
    }

    /** Una pregunta publicada y dos esperando moderación. Los ids son de las ofertas de ms-ofertas. */
    private List<Pregunta> preguntasFicticias() {
        long ahora = System.currentTimeMillis();
        Pregunta yogurt = pregunta(1, 8, 3, "Ana", "¿Tiene azúcar añadida?", ahora - 2 * HORA);
        yogurt.setEstado(EstadoPregunta.APROBADA);
        yogurt.setRespuesta("No, es natural sin azúcar. ¡Ideal para postres!");
        return List.of(
                yogurt,
                pregunta(6, 9, 4, "Jorge", "¿Tienen garantía? ¿Puedo probarlos al retirar?", ahora - HORA),
                pregunta(2, 8, 5, "Valentina", "¿El saco está roto o solo la etiqueta?", ahora - HORA / 2));
    }

    private Pregunta pregunta(long ofertaId, long proveedorId, long usuarioId, String nombre, String texto, long fecha) {
        Pregunta p = new Pregunta();
        p.setOfertaId(ofertaId);
        p.setProveedorId(proveedorId);
        p.setUsuarioId(usuarioId);
        p.setNombreUsuario(nombre);
        p.setTexto(texto);
        p.setFecha(fecha);
        return p;
    }
}
