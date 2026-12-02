package cl.costostock.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.costostock.app.data.repository.AuthRepository
import cl.costostock.app.data.repository.CompraRepository
import cl.costostock.app.domain.validation.CampoForm
import cl.costostock.app.domain.validation.Validators
import cl.costostock.app.domain.Geo
import cl.costostock.app.domain.co2.Co2Calculator
import cl.costostock.app.model.Coordenada
import cl.costostock.app.model.ItemCarrito
import cl.costostock.app.nativo.NotificacionHelper
import cl.costostock.app.nativo.UbicacionHelper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FormPago(
    val titular: CampoForm = CampoForm(),
    val numero: CampoForm = CampoForm(),        // solo dígitos; la UI los agrupa de a 4
    val vencimiento: CampoForm = CampoForm(),   // solo dígitos MMAA; la UI agrega la "/"
    val cvv: CampoForm = CampoForm(),
    val procesando: Boolean = false,
    val errorGeneral: String? = null,
    val intentosFallidos: Int = 0,
    val compraExitosaId: Long? = null
)

data class CheckoutUiState(
    val items: List<ItemCarrito> = emptyList(),
    val form: FormPago = FormPago(),
    val distanciaKm: Double = 3.5,
    val co2TransporteKg: Double = Co2Calculator.co2TransporteAuto(3.5)
) {
    val total: Int get() = items.sumOf { it.subtotal }
    val co2Total: Double get() = items.sumOf { it.co2Kg }
    val co2Neto: Double get() = (co2Total - co2TransporteKg).coerceAtLeast(0.0)
}

/** Pasarela de pago simulada: valida la tarjeta de prueba y emite el voucher. */
@OptIn(ExperimentalCoroutinesApi::class)
class CheckoutViewModel(
    private val compraRepository: CompraRepository,
    private val authRepository: AuthRepository,
    private val notificaciones: NotificacionHelper,
    private val ubicacionHelper: UbicacionHelper
) : ViewModel() {

    private val form = MutableStateFlow(FormPago())

    val uiState: StateFlow<CheckoutUiState> = combine(
        authRepository.usuarioActual.flatMapLatest { u ->
            if (u == null) flowOf(emptyList()) else compraRepository.carrito(u.id)
        },
        form
    ) { items, f ->
        val userLoc = ubicacionHelper.ultimaUbicacion
        val storeCoord = items.firstOrNull()?.producto?.let { Coordenada(it.latitud, it.longitud) }
        val distancia = if (userLoc != null && storeCoord != null) {
            Geo.distanciaKm(userLoc, storeCoord)
        } else {
            3.5
        }
        val co2Transporte = Co2Calculator.co2TransporteAuto(distancia)
        CheckoutUiState(items, f, distancia, co2Transporte)
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CheckoutUiState())

    private fun vencimientoConBarra(digitos: String) =
        if (digitos.length > 2) digitos.take(2) + "/" + digitos.drop(2) else digitos

    private val reglaVencimiento: (String) -> cl.costostock.app.domain.validation.ValidationResult =
        { Validators.vencimiento(vencimientoConBarra(it)) }

    fun onTitularChange(v: String) = form.update {
        it.copy(titular = it.titular.conValor(v, Validators::titularTarjeta))
    }

    fun onNumeroChange(v: String) = form.update {
        it.copy(numero = it.numero.conValor(v.filter(Char::isDigit).take(16), Validators::numeroTarjeta))
    }

    fun onVencimientoChange(v: String) = form.update {
        it.copy(vencimiento = it.vencimiento.conValor(v.filter(Char::isDigit).take(4), reglaVencimiento))
    }

    fun onCvvChange(v: String) = form.update {
        it.copy(cvv = it.cvv.conValor(v.filter(Char::isDigit).take(3), Validators::cvv))
    }

    fun pagar() {
        val f = form.value
        val validado = f.copy(
            titular = f.titular.validar(Validators::titularTarjeta),
            numero = f.numero.validar(Validators::numeroTarjeta),
            vencimiento = f.vencimiento.validar(reglaVencimiento),
            cvv = f.cvv.validar(Validators::cvv),
            errorGeneral = null
        )
        val hayErrores = listOf(validado.titular, validado.numero, validado.vencimiento, validado.cvv)
            .any { it.error != null }
        if (hayErrores) {
            form.value = validado.copy(intentosFallidos = f.intentosFallidos + 1)
            return
        }
        form.value = validado.copy(procesando = true)
        viewModelScope.launch {
            val usuario = authRepository.usuarioActual.first() ?: return@launch
            // Por privacidad solo se guardan los últimos 4 dígitos de la tarjeta
            compraRepository.pagar(usuario.id, validado.numero.valor.takeLast(4))
                .onSuccess { compraId ->
                    val compra = compraRepository.compra(compraId).first()
                    if (compra != null) {
                        notificaciones.notificarVoucher(compra.id, compra.codigoVoucher, compra.co2TotalKg)
                    }
                    notificaciones.vibrar()
                    form.update { it.copy(procesando = false, compraExitosaId = compraId) }
                }
                .onFailure { e ->
                    form.update {
                        it.copy(procesando = false, errorGeneral = e.message, intentosFallidos = it.intentosFallidos + 1)
                    }
                }
        }
    }
}
