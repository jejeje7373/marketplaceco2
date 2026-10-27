package cl.costostock.app.domain

import cl.costostock.app.domain.validation.Validators
import cl.costostock.app.model.Catalogos
import cl.costostock.app.model.Coordenada
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** El alcance del proyecto es la V Región: se prueban los límites y las reglas que lo aplican. */
class RegionValparaisoTest {

    @Test
    fun todas_las_comunas_del_catalogo_estan_dentro_de_la_region() {
        Catalogos.comunas.forEach { (comuna, centro) ->
            assertTrue("$comuna debería estar en la región", RegionValparaiso.contiene(centro))
        }
    }

    @Test
    fun ciudades_de_otras_regiones_quedan_fuera() {
        assertFalse(RegionValparaiso.contiene(Coordenada(-33.4489, -70.6693))) // Santiago
        assertFalse(RegionValparaiso.contiene(Coordenada(-33.0800, -70.9300))) // Til Til (RM)
        assertFalse(RegionValparaiso.contiene(Coordenada(-33.6890, -71.2150))) // Melipilla (RM)
        assertFalse(RegionValparaiso.contiene(Coordenada(-36.8270, -73.0503))) // Concepción
        assertFalse(RegionValparaiso.contiene(Coordenada(37.4220, -122.0841))) // fuera de Chile
    }

    @Test
    fun comuna_debe_ser_de_la_region() {
        assertTrue(Validators.comunaRegion("Viña del Mar").esValido)
        assertFalse(Validators.comunaRegion("").esValido)
        assertFalse(Validators.comunaRegion("Providencia").esValido)
    }

    @Test
    fun ubicacion_gps_fuera_de_la_region_se_rechaza() {
        assertTrue(Validators.ubicacionEnRegion(Coordenada(-33.0245, -71.5518)).esValido)
        assertFalse(Validators.ubicacionEnRegion(Coordenada(-33.4489, -70.6693)).esValido)
    }

    @Test
    fun calificacion_solo_de_1_a_5_estrellas() {
        assertTrue(Validators.calificacion(1).esValido)
        assertTrue(Validators.calificacion(5).esValido)
        assertFalse(Validators.calificacion(0).esValido)
        assertFalse(Validators.calificacion(6).esValido)
    }

    @Test
    fun distancia_entre_vina_y_valparaiso_es_cercana() {
        val km = Geo.distanciaKm(Catalogos.comunas.getValue("Viña del Mar"), Catalogos.comunas.getValue("Valparaíso"))
        assertEquals(6.4, km, 1.0)
    }
}
