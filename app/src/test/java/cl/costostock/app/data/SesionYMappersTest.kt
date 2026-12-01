package cl.costostock.app.data

import android.content.Context
import android.content.SharedPreferences
import cl.costostock.app.data.local.aModelo
import cl.costostock.app.data.local.entity.CompraConItems
import cl.costostock.app.data.local.entity.CompraEntity
import cl.costostock.app.data.local.entity.CompraItemEntity
import cl.costostock.app.data.local.entity.PreguntaEntity
import cl.costostock.app.data.local.entity.PreguntaPendiente
import cl.costostock.app.data.session.PasswordHasher
import cl.costostock.app.data.session.SessionManager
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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Contraseñas, sesión guardada, conversión de Room a modelos y reglas de los modelos. */
class SesionYMappersTest {

    // ---------- Contraseñas ----------

    @Test
    fun la_contrasena_se_verifica_sin_guardarla_en_texto_plano() {
        val salt = PasswordHasher.nuevoSalt()
        val hash = PasswordHasher.hash("Comprador123", salt)

        assertNotEquals("Comprador123", hash)
        assertTrue(PasswordHasher.verificar("Comprador123", salt, hash))
        assertFalse(PasswordHasher.verificar("otra", salt, hash))
    }

    @Test
    fun la_misma_contrasena_con_otro_salt_da_otro_hash() {
        val salt1 = PasswordHasher.nuevoSalt()
        val salt2 = PasswordHasher.nuevoSalt()

        assertNotEquals(salt1, salt2)
        assertNotEquals(PasswordHasher.hash("Clave1234", salt1), PasswordHasher.hash("Clave1234", salt2))
    }

    // ---------- Sesión (SharedPreferences mockeado) ----------

    private val editor = mockk<SharedPreferences.Editor>(relaxed = true)
    private val prefs = mockk<SharedPreferences>()
    private val context = mockk<Context>()

    private fun sesion(idGuardado: Long?): SessionManager {
        every { context.getSharedPreferences(any(), any()) } returns prefs
        every { prefs.contains("usuario_id") } returns (idGuardado != null)
        every { prefs.getLong("usuario_id", any()) } returns (idGuardado ?: -1L)
        every { prefs.edit() } returns editor
        every { editor.putLong(any(), any()) } returns editor
        every { editor.remove(any()) } returns editor
        return SessionManager(context)
    }

    @Test
    fun recupera_la_sesion_guardada_y_la_cierra() {
        val sesion = sesion(idGuardado = 8)
        assertEquals(8L, sesion.usuarioId.value)

        sesion.cerrar()

        assertNull(sesion.usuarioId.value)
        verify { editor.remove("usuario_id") }
    }

    @Test
    fun iniciar_sesion_guarda_solo_el_id() {
        val sesion = sesion(idGuardado = null)
        assertNull(sesion.usuarioId.value)

        sesion.iniciar(1)

        assertEquals(1L, sesion.usuarioId.value)
        verify { editor.putLong("usuario_id", 1) }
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
}
