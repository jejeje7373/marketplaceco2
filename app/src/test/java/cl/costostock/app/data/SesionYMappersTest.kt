package cl.costostock.app.data

import android.content.Context
import android.content.SharedPreferences
import cl.costostock.app.data.local.aModelo
import cl.costostock.app.data.local.entity.CompraConItems
import cl.costostock.app.data.local.entity.CompraEntity
import cl.costostock.app.data.local.entity.CompraItemEntity
import cl.costostock.app.data.local.entity.PreguntaEntity
import cl.costostock.app.data.local.entity.PreguntaPendiente
import cl.costostock.app.data.session.SessionManager
import cl.costostock.app.domain.validation.Validators
import cl.costostock.app.model.Catalogos
import cl.costostock.app.model.Coordenada
import cl.costostock.app.model.EstadoPublicacion
import cl.costostock.app.model.EstadoVoucher
import cl.costostock.app.model.formatoDistancia
import cl.costostock.app.testutil.Datos
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Sesión guardada, conversión de Room a modelos y reglas de los modelos. */
class SesionYMappersTest {

    // ---------- Sesión (SharedPreferences mockeado) ----------

    private val editor = mockk<SharedPreferences.Editor>(relaxed = true)
    private val prefs = mockk<SharedPreferences>()
    private val context = mockk<Context>()

    private fun sesion(idGuardado: Long?, tokenGuardado: String? = idGuardado?.let { "token-guardado" }): SessionManager {
        every { context.getSharedPreferences(any(), any()) } returns prefs
        every { prefs.contains("usuario_id") } returns (idGuardado != null)
        every { prefs.getLong("usuario_id", any()) } returns (idGuardado ?: -1L)
        every { prefs.getString("token", null) } returns tokenGuardado
        every { prefs.edit() } returns editor
        every { editor.putLong(any(), any()) } returns editor
        every { editor.putString(any(), any()) } returns editor
        every { editor.remove(any()) } returns editor
        return SessionManager(context)
    }

    @Test
    fun recupera_la_sesion_guardada_y_la_cierra() {
        val sesion = sesion(idGuardado = 8)
        assertEquals(8L, sesion.usuarioId.value)
        assertEquals("token-guardado", sesion.token)

        sesion.cerrar()

        assertNull(sesion.usuarioId.value)
        assertNull(sesion.token)
        verify { editor.remove("usuario_id") }
        verify { editor.remove("token") }
    }

    @Test
    fun una_sesion_antigua_sin_token_vuelve_al_login() {
        assertNull(sesion(idGuardado = 8, tokenGuardado = null).usuarioId.value)
    }

    @Test
    fun iniciar_sesion_guarda_el_id_y_el_token() {
        val sesion = sesion(idGuardado = null)
        assertNull(sesion.usuarioId.value)

        sesion.iniciar(1, "abc")

        assertEquals(1L, sesion.usuarioId.value)
        assertEquals("abc", sesion.token)
        verify { editor.putLong("usuario_id", 1) }
        verify { editor.putString("token", "abc") }
    }

    @Test
    fun solo_se_renueva_o_se_cierra_la_sesion_que_usa_ese_token() {
        val sesion = sesion(idGuardado = 1, tokenGuardado = "actual")

        assertFalse(sesion.renovar("otro", "nuevo"))
        sesion.cerrarSiEs("otro") // respuesta atrasada de una sesión anterior
        assertEquals("actual", sesion.token)

        assertTrue(sesion.renovar("actual", "nuevo"))
        assertEquals("nuevo", sesion.token)
        assertEquals(1L, sesion.usuarioId.value)

        sesion.cerrarSiEs("nuevo")
        assertNull(sesion.usuarioId.value)
    }

    // ---------- Room a modelos ----------

    private fun compra(estado: String) = CompraConItems(
        CompraEntity(1, 1, "CS-ABCD-0001", 0, 1980, 5.0, "4242", estado),
        listOf(CompraItemEntity(1, 1, 4, 8, "Pan", 2, 990, 5.0, "Av. Libertad 1150"))
    ).aModelo()

    @Test
    fun la_compra_conserva_sus_items_y_el_estado_del_voucher() {
        val retirada = compra("RETIRADO")

        assertEquals(EstadoVoucher.RETIRADO, retirada.estado)
        assertEquals("Pan", retirada.items.single().nombreProducto)
    }

    @Test
    fun un_estado_de_voucher_desconocido_no_cae_la_app() {
        assertEquals(EstadoVoucher.EMITIDO, compra("ALGO_NUEVO").estado)
    }

    @Test
    fun el_usuario_solo_tiene_ubicacion_si_estan_ambas_coordenadas() {
        val usuario = Datos.usuarioEntity()

        assertNull(usuario.copy(latitud = -33.0).aModelo().ubicacion)
        assertEquals(Coordenada(-33.0, -71.5), usuario.copy(latitud = -33.0, longitud = -71.5).aModelo().ubicacion)
    }

    @Test
    fun la_pregunta_pendiente_incluye_producto_y_tienda() {
        val pregunta = PreguntaEntity(5, 1, 3, "Ana", "¿Tiene garantía?", null, 0, "PENDIENTE")

        val modelo = PreguntaPendiente(pregunta, "Audífonos", "TechZone").aModelo()

        assertEquals(EstadoPublicacion.PENDIENTE, modelo.pregunta.estado)
        assertEquals("TechZone", modelo.nombreTienda)
    }

    // ---------- Reglas de los modelos ----------

    @Test
    fun una_oferta_esta_vigente_solo_con_tiempo_y_stock() {
        assertTrue(Datos.producto().estaVigente())
        assertFalse(Datos.producto(stock = 0).estaVigente())
        assertFalse(Datos.producto(vigenciaHasta = 1).estaVigente())
    }

    @Test
    fun el_descuento_no_falla_si_el_precio_original_es_cero() {
        assertEquals(64, Datos.producto().descuentoPorcentaje)
        assertEquals(0, Datos.producto().copy(precioOriginal = 0).descuentoPorcentaje)
    }

    @Test
    fun formatos_y_catalogo_de_comunas() {
        assertEquals("500 m", 0.5.formatoDistancia())
        assertEquals("2,5 km", 2.5.formatoDistancia())
        assertTrue(Catalogos.esComunaDeLaRegion("Viña del Mar"))
        assertFalse(Catalogos.esComunaDeLaRegion("Santiago"))
    }

    @Test
    fun todas_las_direcciones_sugeridas_pasan_la_validacion() {
        Catalogos.direccionesSugeridas.forEach {
            assertNull(it.direccion, Validators.direccion(it.direccion).error)
            assertNull(it.comuna, Validators.comunaRegion(it.comuna).error)
        }
    }
}
