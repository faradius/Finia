package com.devmastercrack.finia.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devmastercrack.finia.data.auth.AuthRepository
import com.devmastercrack.finia.data.auth.AuthUser
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val MIN_PASSWORD = 8

data class AuthUiState(
    val registrando: Boolean = false,
    val nombre: String = "",
    val email: String = "",
    val password: String = "",
    val cargando: Boolean = false,
    val error: String? = null,
    val aviso: String? = null,
)

@HiltViewModel
class AuthViewModel @Inject constructor(private val auth: AuthRepository) : ViewModel() {

    val user: StateFlow<AuthUser?> = auth.user

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun setRegistrando(value: Boolean) = _state.update { it.copy(registrando = value, error = null, aviso = null) }
    fun onNombreChange(value: String) = _state.update { it.copy(nombre = value, error = null) }
    fun onEmailChange(value: String) = _state.update { it.copy(email = value, error = null) }
    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, error = null) }

    fun submit() {
        val s = _state.value
        val error = validar(s)
        if (error != null) {
            _state.update { it.copy(error = error, aviso = null) }
            return
        }
        ejecutar {
            val email = s.email.trim()
            if (s.registrando) auth.signUp(s.nombre.trim(), email, s.password) else auth.signIn(email, s.password)
            // La contraseña no se queda en memoria ni reaparece al cerrar sesión.
            _state.value = AuthUiState()
        }
    }

    fun recuperarPassword() {
        val email = _state.value.email.trim()
        if (!pareceEmail(email)) {
            _state.update { it.copy(error = "Escribe tu correo para enviarte el enlace", aviso = null) }
            return
        }
        ejecutar {
            try {
                auth.sendPasswordReset(email)
            } catch (_: FirebaseAuthInvalidUserException) {
                // Mismo mensaje exista o no la cuenta, para no revelar qué correos están registrados.
            }
            _state.update { it.copy(aviso = "Si $email tiene cuenta, recibirá un enlace para cambiar la contraseña") }
        }
    }

    private fun ejecutar(accion: suspend () -> Unit) {
        if (_state.value.cargando) return
        _state.update { it.copy(cargando = true, error = null, aviso = null) }
        viewModelScope.launch {
            try {
                accion()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = mensajeDeError(e)) }
            } finally {
                _state.update { it.copy(cargando = false) }
            }
        }
    }
}

private fun pareceEmail(email: String) = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(email)

internal fun validar(s: AuthUiState): String? = when {
    s.registrando && s.nombre.isBlank() -> "Escribe tu nombre"
    !pareceEmail(s.email.trim()) -> "Escribe un correo válido"
    s.password.isEmpty() -> "Escribe tu contraseña"
    s.registrando && s.password.length < MIN_PASSWORD -> "La contraseña debe tener al menos $MIN_PASSWORD caracteres"
    else -> null
}

private fun mensajeDeError(e: Exception): String = when (e) {
    // WeakPassword hereda de InvalidCredentials: tiene que ir antes.
    is FirebaseAuthWeakPasswordException -> "Elige una contraseña más segura"
    is FirebaseAuthInvalidCredentialsException, is FirebaseAuthInvalidUserException -> "Correo o contraseña incorrectos"
    is FirebaseAuthUserCollisionException -> "Ya existe una cuenta con ese correo"
    is FirebaseNetworkException -> "Sin conexión. Revisa tu internet e inténtalo de nuevo"
    is FirebaseTooManyRequestsException -> "Demasiados intentos. Espera unos minutos"
    else -> "No pudimos completar la operación. Inténtalo más tarde"
}
