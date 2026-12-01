package cl.costostock.ofertas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import cl.costostock.ofertas.dto.ReponerStockRequest;
import cl.costostock.ofertas.exception.ReglaNegocioException;
import cl.costostock.ofertas.model.EstadoOferta;
import cl.costostock.ofertas.model.Oferta;
import cl.costostock.ofertas.repository.OfertaRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Prueba de integración con una base H2 en memoria: aquí no se mockea nada, porque el problema
 * de vender de más solo aparece cuando la base de datos recibe varias compras a la vez.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = "spring.datasource.url=jdbc:h2:mem:stock;DB_CLOSE_DELAY=-1")
class StockConcurrenteTest {

    @Autowired
    private OfertaService service;

    @Autowired
    private OfertaRepository repository;

    @Autowired
    private PlatformTransactionManager transacciones;

    private Oferta ofertaConStock(int stock) {
        Oferta oferta = repository.findAll().stream()
                .filter(o -> o.getEstado() == EstadoOferta.APROBADA)
                .findFirst().orElseThrow();
        oferta.setStock(stock);
        oferta.setVigenciaHasta(System.currentTimeMillis() + 3_600_000L);
        return repository.save(oferta);
    }

    /** Ejecuta la acción en varios hilos que parten al mismo tiempo y cuenta cuántas funcionaron. */
    private long ejecutarALaVez(int veces, Runnable accion) throws Exception {
        ExecutorService hilos = Executors.newFixedThreadPool(veces);
        try {
            CountDownLatch partida = new CountDownLatch(1);
            Callable<Boolean> tarea = () -> {
                partida.await();
                try {
                    accion.run();
                    return true;
                } catch (ReglaNegocioException sinStock) {
                    return false;
                }
            };
            List<Future<Boolean>> resultados = new ArrayList<>();
            for (int i = 0; i < veces; i++) resultados.add(hilos.submit(tarea));
            partida.countDown();
            long exitosas = 0;
            for (Future<Boolean> r : resultados) if (r.get()) exitosas++;
            return exitosas;
        } finally {
            hilos.shutdownNow();
        }
    }

    @Test
    void con_25_unidades_y_40_compras_a_la_vez_solo_se_venden_25() throws Exception {
        Long id = ofertaConStock(25).getId();

        long vendidas = ejecutarALaVez(40, () -> service.descontarStock(id, 1));

        assertEquals(25, vendidas);
        assertEquals(0, service.obtener(id).getStock());
    }

    /**
     * El administrador lee la oferta (stock 30), alguien compra 4 y recién entonces se guarda el
     * cambio de estado. Sin @DynamicUpdate, ese guardado volvería a escribir el stock antiguo.
     */
    @Test
    void cambiar_el_estado_no_pisa_una_venta_hecha_al_mismo_tiempo() {
        Long id = ofertaConStock(30).getId();
        TransactionTemplate administrador = new TransactionTemplate(transacciones);
        TransactionTemplate compra = new TransactionTemplate(transacciones);
        compra.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        administrador.executeWithoutResult(t1 -> {
            Oferta leida = service.obtener(id);
            compra.executeWithoutResult(t2 -> service.descontarStock(id, 4));
            leida.setEstado(EstadoOferta.RECHAZADA);
        });

        Oferta fin = service.obtener(id);
        assertEquals(EstadoOferta.RECHAZADA, fin.getEstado());
        assertEquals(26, fin.getStock());
    }

    @Test
    void reponer_omite_las_ofertas_eliminadas() {
        Long id = ofertaConStock(5).getId();

        service.reponerStock(List.of(
                new ReponerStockRequest.Item(999_999L, 2),
                new ReponerStockRequest.Item(id, 2)));

        assertEquals(7, service.obtener(id).getStock());
    }
}
