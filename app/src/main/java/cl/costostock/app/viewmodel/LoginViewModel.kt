package cl.costostock.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.costostock.app.data.repository.AuthRepository
import cl.costostock.app.domain.validation.CampoForm
import cl.costostock.app.domain.validation.Validators
import cl.costostock.app.model.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: CampoForm = CampoForm(),
    val password: CampoForm = CampoForm(),
    val cargando: Boolean = false,
    val errorGeneral: String? = null,
    val intentosFallidos: Int = 0,      // dispara la animación de sacudida
    val usuarioIngresado: Usuario? = null
)

class LoginViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onEmailChange(valor: String) = _uiState.update {
        it.copy(email = it.email.conValor(valor, Validators::email), errorGeneral = null)
    }

    fun onPasswordChange(valor: String) = _uiState.update {
        it.copy(password = it.password.conValor(valor, Validators::passwordLogin), errorGeneral = null)
    }

    fun ingresar() {
        val estado = _uiState.value
        val email = estado.email.validar(Validators::email)
        val password = estado.password.validar(Validators::passwordLogin)
        if (email.error != null || password.error != null) {
            _uiState.update {
                it.copy(email = email, password = password, intentosFallidos = it.intentosFallidos + 1)
            }
            return
        }
        _uiState.update { it.copy(email = email, password = password, cargando = true, errorGeneral = null) }
        viewModelScope.launch {
            authRepository.login(email.valor, password.valor)
                .onSuccess { usuario -> _uiState.update { it.copy(cargando = false, usuarioIngresado = usuario) } }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(cargando = false, errorGeneral = e.message, intentosFallidos = it.intentosFallidos + 1)
                    }
                }
        }
    }

    /** Rellena una cuenta de prueba (datos ficticios del seed) para la demostración. */
    fun usarCuentaDemo(email: String, password: String) {
        onEmailChange(email)
        onPasswordChange(password)
    }
}
