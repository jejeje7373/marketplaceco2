package cl.costostock.ofertas.config;

import cl.costostock.ofertas.model.EstadoOferta;
import cl.costostock.ofertas.model.Oferta;
import cl.costostock.ofertas.repository.OfertaRepository;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Carga las ofertas ficticias la primera vez que arranca el microservicio (tabla vacía).
 * Son las mismas que trae la app, con los mismos ids de proveedor, para que ambos calcen.
 *
 * En los arranques siguientes renueva la vigencia de las ofertas ficticias que ya vencieron,
 * para que siempre haya catálogo en una demostración. No cambia su precio ni su stock, no recrea
 * las que se eliminaron y no toca las ofertas publicadas por proveedores.
 */
@Component
public class DatosIniciales implements CommandLineRunner {

    private static final long HORA = 3_600_000L;

    /** kg de CO2 evitados por unidad, igual que Co2Calculator en la app. */
    private static final Map<String, Double> CO2 = Map.of(
            "Alimentos", 2.5, "Despensa", 1.8, "Hogar y Muebles", 25.0,
            "Juguetería y Bebés", 4.0, "Limpieza", 1.2, "Mascotas", 3.0,
            "Moda y Calzado", 8.0, "Tecnología", 30.0, "Otros", 2.0);

    private record Tienda(long id, String nombre, String direccion, String comuna, double lat, double lon) {
    }

    private final OfertaRepository repository;
    private final boolean renovarVencidas;

    public DatosIniciales(OfertaRepository repository,
                          @Value("${costostock.demo.renovar-vencidas:true}") boolean renovarVencidas) {
        this.repository = repository;
        this.renovarVencidas = renovarVencidas;
    }

    @Override
    public void run(String... args) {
        List<Oferta> ficticias = ofertasFicticias();
        if (repository.count() == 0) {
            repository.saveAll(ficticias);
        } else if (renovarVencidas) {
            renovarVencidas(ficticias);
        }
    }

    /** Busca cada oferta guardada entre las ficticias (proveedor + nombre) y, si venció, la renueva. */
    private void renovarVencidas(List<Oferta> ficticias) {
        long ahora = System.currentTimeMillis();
        Map<String, Long> nuevaVigencia = new HashMap<>();
        ficticias.forEach(o -> nuevaVigencia.put(clave(o), o.getVigenciaHasta()));

        List<Oferta> renovadas = repository.findAll().stream()
                .filter(o -> o.getVigenciaHasta() <= ahora && nuevaVigencia.containsKey(clave(o)))
                .toList();
        renovadas.forEach(o -> o.setVigenciaHasta(nuevaVigencia.get(clave(o))));
        repository.saveAll(renovadas);
    }

    private String clave(Oferta o) {
        return o.getProveedorId() + "|" + o.getNombre();
    }

    private List<Oferta> ofertasFicticias() {
        Tienda almacen = new Tienda(8, "Almacén Central", "Av. Libertad 1150", "Viña del Mar", -33.0128, -71.5502);
        Tienda tech = new Tienda(9, "TechZone", "Av. Pedro Montt 2010", "Valparaíso", -33.0490, -71.6115);
        Tienda bodega = new Tienda(10, "Bodega Puerto", "Blanco 1131", "Valparaíso", -33.0395, -71.6280);
        Tienda casa = new Tienda(11, "Casa & Deco", "Av. Los Carrera 880", "Quilpué", -33.0470, -71.4410);
        Tienda outlet = new Tienda(12, "Outlet Concón", "Av. Borgoño 21300", "Concón", -32.9360, -71.5420);
        Tienda mascotas = new Tienda(13, "Mascotas Feliz", "Av. Valparaíso 650", "Villa Alemana", -33.0430, -71.3720);
        Tienda frutos = new Tienda(14, "Frutos del Valle", "O'Higgins 220", "Quillota", -32.8805, -71.2475);

        return List.of(
                oferta(almacen, "Yogurt natural pack 6", "Pack de 6 yogures naturales, vencen en 3 días. Mantener refrigerado.", "Alimentos", 4990, 2490, 18, 0.75),
                oferta(almacen, "Arroz grado 1 5kg", "Saco de arroz de 5 kg con envase levemente dañado, producto en perfecto estado.", "Despensa", 6990, 4590, 25, 30),
                oferta(almacen, "Set de limpieza hogar", "Kit con detergente, cloro y limpiavidrios. Fin de temporada de la marca.", "Limpieza", 12990, 8990, 12, 52),
                oferta(almacen, "Pan de molde integral", "Pan de molde integral que vence mañana. Ideal para congelar.", "Alimentos", 2790, 990, 30, 5),
                oferta(almacen, "Aceite maravilla 1L pack 3", "Tres botellas de aceite de 1 litro, cambio de etiqueta del fabricante.", "Despensa", 8490, 5990, 20, 72),
                oferta(tech, "Audífonos Bluetooth", "Audífonos inalámbricos de temporada anterior, nuevos y sellados.", "Tecnología", 29990, 15990, 9, 20),
                oferta(tech, "Cable USB-C 2m", "Cable de carga rápida USB-C, sobrestock de importación.", "Tecnología", 7990, 3990, 40, 120),
                oferta(tech, "Parlante portátil", "Parlante Bluetooth resistente al agua, caja con detalles.", "Tecnología", 24990, 14990, 6, 36),
                pendiente(oferta(tech, "Mouse inalámbrico", "Mouse ergonómico inalámbrico, publicación esperando aprobación.", "Tecnología", 14990, 8990, 15, 48)),
                oferta(bodega, "Fideos spaghetti pack 10", "Diez paquetes de 400 g con fecha de consumo preferente próxima.", "Despensa", 9990, 5490, 30, 26),
                oferta(bodega, "Atún en lata pack 6", "Conservas de atún en agua, sobrestock de temporada.", "Despensa", 10990, 6990, 22, 90),
                oferta(bodega, "Galletas surtidas caja", "Caja de galletas surtidas, envase exterior dañado.", "Alimentos", 5990, 2990, 15, 8),
                oferta(casa, "Escritorio plegable", "Escritorio de melamina plegable, embalaje abierto de exhibición.", "Hogar y Muebles", 69990, 45990, 3, 96),
                oferta(casa, "Set de toallas 4 piezas", "Toallas de algodón, colección de la temporada pasada.", "Hogar y Muebles", 19990, 11990, 10, 64),
                oferta(casa, "Peluche conejo", "Peluche de 40 cm, fin de temporada de Pascua.", "Juguetería y Bebés", 19990, 12500, 7, 44),
                oferta(outlet, "Zapatillas urbanas", "Zapatillas urbanas talla 38 a 42, colección pasada.", "Moda y Calzado", 49990, 27990, 10, 60),
                oferta(outlet, "Chaqueta cortaviento", "Chaqueta liviana impermeable, tallas S a XL.", "Moda y Calzado", 39990, 19990, 8, 80),
                oferta(mascotas, "Comida para gato 10kg", "Alimento seco para gatos adultos, cambio de etiqueta del fabricante.", "Mascotas", 34990, 24990, 6, 70),
                oferta(mascotas, "Arena sanitaria 10kg", "Arena aglomerante con envase reforzado tras daño en bodega.", "Mascotas", 12990, 7990, 14, 100),
                oferta(frutos, "Caja de paltas 2kg", "Paltas Hass maduras, listas para consumir hoy o mañana.", "Alimentos", 8990, 4490, 12, 10),
                oferta(frutos, "Mermelada casera pack 3", "Mermeladas de frutilla, damasco y mora. Excedente de producción.", "Despensa", 9990, 6490, 9, 110)
        );
    }

    private Oferta oferta(Tienda t, String nombre, String descripcion, String categoria,
                          int original, int precio, int stock, double horas) {
        long ahora = System.currentTimeMillis();
        Oferta o = new Oferta();
        o.setProveedorId(t.id());
        o.setNombreProveedor(t.nombre());
        o.setNombre(nombre);
        o.setDescripcion(descripcion);
        o.setCategoria(categoria);
        o.setPrecioOriginal(original);
        o.setPrecioOferta(precio);
        o.setStock(stock);
        o.setVigenciaHasta(ahora + (long) (horas * HORA));
        o.setPuntoRetiro(t.direccion());
        o.setComuna(t.comuna());
        o.setLatitud(t.lat());
        o.setLongitud(t.lon());
        o.setImagen("categoria:" + categoria); // la app dibuja una ilustración local
        o.setCo2PorUnidadKg(CO2.getOrDefault(categoria, 2.0));
        o.setEstado(EstadoOferta.APROBADA);
        o.setCreadoEn(ahora - (long) (horas * 1000));
        return o;
    }

    private Oferta pendiente(Oferta o) {
        o.setEstado(EstadoOferta.PENDIENTE);
        return o;
    }
}
