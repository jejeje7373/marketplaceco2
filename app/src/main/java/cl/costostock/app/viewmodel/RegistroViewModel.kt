package cl.costostock.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.costostock.app.data.repository.AuthRepository
import cl.costostock.app.data.repository.DatosRegistro
import cl.costostock.app.domain.validation.CampoForm
import cl.costostock.app.domain.validation.Validators
import cl.costostock.app.model.Coordenada
import cl.costostock.app.model.DireccionSugerida
import cl.costostock.app.model.Rol
import cl.costostock.app.model.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegistroUiState(
    val rol: Rol = Rol.COMPRADOR,
    val nombre: CampoForm = CampoForm(),
    val email: CampoForm = CampoForm(),
    val telefono: CampoForm = CampoForm(),
    val password: CampoForm = CampoForm(),
    val confirmar: CampoForm = CampoForm(),
    val nombreComercial: CampoForm = CampoForm(),
    val rut: CampoForm = CampoForm(),
    val direccionTienda: CampoForm = CampoForm(),
    val comunaTienda: CampoForm = CampoForm(),
    /** Punto exacto elegido en el mapa; si es null, se usa el centro de la comuna. */
    val ubicacionTienda: Coordenada? = null,
    val terminosAceptados: Boolean = false,
    val errorTerminos: String? = null,
    val cargando: Boolean = false,
    val errorGeneral: String? = null,
    val intentosFallidos: Int = 0,
    val usuarioRegistrado: Usuario? = null
) {
    val esProveedor: Boolean get() = rol == Rol.PROVEEDOR

    /** Indicador de fortaleza de la contraseña (0..4) para la barra animada. */
    val fortalezaPassword: Int
        get() = listOf(
            password.valor.length >= 8,
            password.valor.any { it.isUpperCase() },
            password.valor.any { it.isDigit() },
            password.valor.any { !it.isLetterOrDigit() }
        ).count { it }
}

class RegistroViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(RegistroUiState())
    val uiState: StateFlow<RegistroUiState> = _uiState.asStateFlow()

    fun onRolChange(rol: Rol) = _uiState.update { it.copy(rol = rol) }

    fun onNombreChange(v: String) = _uiState.update { it.copy(nombre = it.nombre.conValor(v, Validators::nombre)) }

    fun onEmailChange(v: String) = _uiState.update {
        it.copy(email = it.email.conValor(v, Validators::email), errorGeneral = null)
    }

    fun onTelefonoChange(v: String) = _uiState.update { it.copy(telefono = it.telefono.conValor(v, Validators::telefono)) }

    fun onPasswordChange(v: String) = _uiState.update { estado ->
        val password = estado.password.conValor(v, Validators::password)
        // si ya escribió la confirmación, se revalida para que el error sea coherente
        val confirmar = if (estado.confirmar.tocado) {
            estado.confirmar.validar { Validators.confirmarPassword(v, it) }
        } else estado.confirmar
        estado.copy(password = password, confirmar = confirmar)
    }

    fun onConfirmarChange(v: String) = _uiState.update { estado ->
        estado.copy(confirmar = estado.confirmar.conValor(v) { Validators.confirmarPassword(estado.password.valor, it) })
    }

    fun onNombreComercialChange(v: String) = _uiState.update {
        it.copy(nombreComercial = it.nombreComercial.conValor(v, Validators::nombreComercial))
    }

    fun onRutChange(v: String) = _uiState.update { it.copy(rut = it.rut.conValor(v, Validators::rut)) }

    fun onDireccionTiendaChange(v: String) = _uiState.update {
        it.copy(direccionTienda = it.direccionTienda.conValor(v, Validators::direccion))
    }

    /** Guarda el punto exacto elegido en el mapa, que debe estar dentro de la V Región. */
    fun setUbicacionMapa(coordenada: Coordenada, direccion: String, comuna: String) {
        val enRegion = Validators.ubicacionEnRegion(coordenada)
        _uiState.update {
            if (!enRegion.esValido) it.copy(errorGeneral = enRegion.error)
            else it.copy(
                ubicacionTienda = coordenada,
                direccionTienda = it.direccionTienda.conValor(direccion, Validators::direccion),
                comunaTienda = it.comunaTienda.conValor(comuna, Validators::comunaRegion),
                errorGeneral = null
            )
        }
    }

    /** Al elegir otra dirección se descarta el punto anterior, porque ya no corresponde. */
    fun onSugerenciaElegida(sugerencia: DireccionSugerida) = _uiState.update {
        it.copy(
            ubicacionTienda = sugerencia.coordenada,
            direccionTienda = it.direccionTienda.conValor(sugerencia.direccion, Validators::direccion),
            comunaTienda = it.comunaTienda.conValor(sugerencia.comuna, Validators::comunaRegion)
        )
    }

    /** Si cambia la comuna, el punto elegido antes en el mapa deja de ser válido. */
    fun onComunaTiendaChange(v: String) = _uiState.update {
        it.copy(
            ubicacionTienda = it.ubicacionTienda.takeIf { _ -> v == it.comunaTienda.valor },
            comunaTienda = it.comunaTienda.conValor(v, Validators::comunaRegion)
        )
    }

    fun onTerminosChange(aceptados: Boolean) = _uiState.update {
        it.copy(terminosAceptados = aceptados, errorTerminos = Validators.terminos(aceptados).error)
    }

    fun registrar() {
        val s = _uiState.value
        val validado = s.copy(
            nombre = s.nombre.validar(Validators::nombre),
            email = s.email.validar(Validators::email),
            telefono = s.telefono.validar(Validators::telefono),
            password = s.password.validar(Validators::password),
            confirmar = s.confirmar.validar { Validators.confirmarPassword(s.password.valor, it) },
            nombreComercial = if (s.esProveedor) s.nombreComercial.validar(Validators::nombreComercial) else s.nombreComercial,
            rut = if (s.esProveedor) s.rut.validar(Validators::rut) else s.rut,
            direccionTienda = if (s.esProveedor) s.direccionTienda.validar(Validators::direccion) else s.direccionTienda,
            comunaTienda = if (s.esProveedor) s.comunaTienda.validar(Validators::comunaRegion) else s.comunaTienda,
            errorTerminos = Validators.terminos(s.terminosAceptados).error
        )
        val campos = buildList {
            addAll(listOf(validado.nombre, validado.email, validado.telefono, validado.password, validado.confirmar))
            if (s.esProveedor) {
                addAll(listOf(validado.nombreComercial, validado.rut, validado.direccionTienda, validado.comunaTienda))
            }
        }
        val hayErrores = campos.any { it.error != null } || validado.errorTerminos != null
        if (hayErrores) {
            _uiState.value = validado.copy(intentosFallidos = s.intentosFallidos + 1)
            return
        }
        _uiState.value = validado.copy(cargando = true, errorGeneral = null)
        viewModelScope.launch {
            authRepository.registrar(
                DatosRegistro(
                    nombre = validado.nombre.valor,
                    email = validado.email.valor,
                    telefono = validado.telefono.valor,
                    password = validado.password.valor,
                    rol = validado.rol,
                    nombreComercial = validado.nombreComercial.valor.takeIf { validado.esProveedor },
                    rut = validado.rut.valor.takeIf { validado.esProveedor },
                    direccion = validado.direccionTienda.valor.takeIf { validado.esProveedor },
                    comuna = validado.comunaTienda.valor.takeIf { validado.esProveedor },
                    ubicacion = validado.ubicacionTienda.takeIf { validado.esProveedor }
                )
            ).onSuccess { usuario ->
                _uiState.update { it.copy(cargando = false, usuarioRegistrado = usuario) }
            }.onFailure { e ->
                _uiState.update {
                    it.copy(cargando = false, errorGeneral = e.message, intentosFallidos = it.intentosFallidos + 1)
                }
            }
        }
    }
}
