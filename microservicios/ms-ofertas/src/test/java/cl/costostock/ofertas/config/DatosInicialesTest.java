package cl.costostock.ofertas.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.costostock.ofertas.model.Oferta;
import cl.costostock.ofertas.repository.OfertaRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Carga inicial y renovación de las ofertas de demostración vencidas (la base de datos se mockea). */
@ExtendWith(MockitoExtension.class)
class DatosInicialesTest {

    private static final long VENCIDA = 1L;

    @Mock
    private OfertaRepository repository;

    @Captor
    private ArgumentCaptor<List<Oferta>> guardadas;

    private Oferta oferta(long proveedorId, String nombre, long vigencia) {
        Oferta o = new Oferta();
        o.setProveedorId(proveedorId);
        o.setNombre(nombre);
        o.setVigenciaHasta(vigencia);
        o.setStock(3);
        return o;
    }

    @Test
    void con_la_tabla_vacia_carga_las_21_ofertas() {
        when(repository.count()).thenReturn(0L);

        new DatosIniciales(repository, true).run();

        verify(repository).saveAll(guardadas.capture());
        assertEquals(21, guardadas.getValue().size());
    }

    @Test
    void renueva_solo_las_ofertas_ficticias_vencidas_sin_cambiar_el_stock() {
        long manana = System.currentTimeMillis() + 86_400_000L;
        Oferta ficticiaVencida = oferta(8, "Pan de molde integral", VENCIDA);
        Oferta ficticiaVigente = oferta(8, "Arroz grado 1 5kg", manana);
        Oferta deProveedorVencida = oferta(8, "Queso publicado desde la app", VENCIDA);
        when(repository.count()).thenReturn(3L);
        when(repository.findAll()).thenReturn(List.of(ficticiaVencida, ficticiaVigente, deProveedorVencida));

        new DatosIniciales(repository, true).run();

        verify(repository).saveAll(guardadas.capture());
        assertEquals(List.of(ficticiaVencida), guardadas.getValue());
        assertTrue(ficticiaVencida.getVigenciaHasta() > System.currentTimeMillis());
        assertEquals(3, ficticiaVencida.getStock());
        assertEquals(manana, ficticiaVigente.getVigenciaHasta());
        assertEquals(VENCIDA, deProveedorVencida.getVigenciaHasta());
    }

    @Test
    void si_esta_desactivado_no_modifica_nada() {
        when(repository.count()).thenReturn(3L);

        new DatosIniciales(repository, false).run();

        verify(repository, never()).findAll();
        verify(repository, never()).saveAll(anyIterable());
        verify(repository, never()).save(any());
    }
}
