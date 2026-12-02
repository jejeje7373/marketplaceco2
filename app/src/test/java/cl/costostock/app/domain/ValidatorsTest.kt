package cl.costostock.app.domain

import cl.costostock.app.domain.validation.CampoForm
import cl.costostock.app.domain.validation.Validators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth

class ValidatorsTest {

    @Test
    fun email_valido_e_invalido() {
        assertTrue(Validators.email("camila@costostock.cl").esValido)
        assertFalse(Validators.email("").esValido)
        assertFalse(Validators.email("camila@").esValido)
        assertFalse(Validators.email("camila.costostock.cl").esValido)
    }

    @Test
    fun password_exige_largo_mayuscula_y_numero() {
        assertTrue(Validators.password("Segura123").esValido)
        assertEquals("Mínimo 8 caracteres", Validators.password("Ab1").error)
        assertEquals("Máximo 64 caracteres", Validators.password("Ab1" + "x".repeat(62)).error)
        assertEquals("Debe incluir al menos una mayúscula", Validators.password("segura123").error)
        assertEquals("Debe incluir al menos un número", Validators.password("Seguraaaa").error)
    }

    @Test
    fun confirmar_password_debe_coincidir() {
        assertTrue(Validators.confirmarPassword("Segura123", "Segura123").esValido)
        assertFalse(Validators.confirmarPassword("Segura123", "Segura124").esValido)
    }

    @Test
    fun telefono_formato_chileno() {
        assertTrue(Validators.telefono("+56 9 1234 5678").esValido)
        assertTrue(Validators.telefono("912345678").esValido)
        assertFalse(Validators.telefono("12345").esValido)
        assertFalse(Validators.telefono("+56 2 1234 5678").esValido)
    }

    @Test
    fun rut_con_digito_verificador() {
        assertTrue(Validators.rut("76.123.456-0").esValido)
        assertTrue(Validators.rut("77654321-7").esValido)
        assertFalse(Validators.rut("76.123.456-1").esValido)
        assertEquals('K', Validators.calcularDv("10000013"))
    }

    @Test
    fun precio_oferta_debe_ser_menor_al_original() {
        assertTrue(Validators.precioOferta("4990", "6990").esValido)
        assertEquals("Debe ser menor al precio original", Validators.precioOferta("6990", "6990").error)
        assertFalse(Validators.precioOferta("abc", "6990").esValido)
    }

    @Test
    fun stock_y_vigencia_en_rango() {
        assertTrue(Validators.stock("10").esValido)
        assertFalse(Validators.stock("0").esValido)
        assertTrue(Validators.vigenciaHoras("24").esValido)
        assertFalse(Validators.vigenciaHoras("721").esValido)
    }

    @Test
    fun direccion_requiere_numeracion() {
        assertTrue(Validators.direccion("Av. Libertad 1150").esValido)
        assertFalse(Validators.direccion("Av. Libertad").esValido)
    }

    @Test
    fun maximo_dos_preguntas_por_producto() {
        assertTrue(Validators.pregunta("¿Tiene garantía?", preguntasRealizadas = 0).esValido)
        assertTrue(Validators.pregunta("¿Tiene garantía?", preguntasRealizadas = 1).esValido)
        assertFalse(Validators.pregunta("¿Tiene garantía?", preguntasRealizadas = 2).esValido)
        assertFalse(Validators.pregunta("Hola", preguntasRealizadas = 0).esValido)
    }

    @Test
    fun cantidad_no_supera_stock() {
        assertTrue(Validators.cantidad(3, 5).esValido)
        assertEquals("Solo quedan 5 unidades", Validators.cantidad(6, 5).error)
        assertFalse(Validators.cantidad(0, 5).esValido)
    }

    @Test
    fun tarjeta_luhn_vencimiento_y_cvv() {
        assertTrue(Validators.numeroTarjeta("4242 4242 4242 4242").esValido)
        assertFalse(Validators.numeroTarjeta("4242 4242 4242 4241").esValido)
        assertFalse(Validators.numeroTarjeta("4242").esValido)

        val hoy = YearMonth.of(2026, 10)
        assertTrue(Validators.vencimiento("12/28", hoy).esValido)
        assertTrue(Validators.vencimiento("10/26", hoy).esValido)
        assertEquals("La tarjeta está vencida", Validators.vencimiento("09/26", hoy).error)
        assertEquals("Mes inválido", Validators.vencimiento("13/28", hoy).error)

        assertTrue(Validators.cvv("123").esValido)
        assertFalse(Validators.cvv("12").esValido)
    }

    @Test
    fun campo_form_muestra_error_solo_al_tocarlo() {
        val inicial = CampoForm()
        assertFalse(inicial.mostrarError)

        val conError = inicial.conValor("x", Validators::email)
        assertTrue(conError.mostrarError)
        assertNotNull(conError.error)

        val valido = conError.conValor("a@b.cl", Validators::email)
        assertTrue(valido.esValido)
        assertNull(valido.error)
    }

    @Test
    fun limites_de_longitud_alineados_con_el_backend() {
        assertFalse(Validators.nombre("A".repeat(81)).esValido)
        assertFalse(Validators.email("a".repeat(116) + "@a.cl").esValido)
        assertFalse(Validators.nombreComercial("C".repeat(81)).esValido)
        assertFalse(Validators.direccion("Av. 1 " + "x".repeat(96)).esValido)
        assertFalse(Validators.respuesta("r".repeat(301)).esValido)
        assertFalse(Validators.password("Aa1" + "\uD83D\uDE00".repeat(20)).esValido)
    }
}
