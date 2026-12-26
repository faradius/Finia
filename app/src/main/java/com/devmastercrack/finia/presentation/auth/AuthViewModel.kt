package com.devmastercrack.finia.presentation.auth

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devmastercrack.finia.data.auth.AuthRepository
import com.devmastercrack.finia.data.auth.AuthUser
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val cargando: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class AuthViewModel @Inject constructor(private val auth: AuthRepository) : ViewModel() {

    val user: StateFlow<AuthUser?> = auth.user

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    /** [activityContext] tiene que ser la Activity: el selector de cuentas se muestra encima. */
    fun entrarConGoogle(activityContext: Context) {
        if (_state.value.cargando) return
        val clientId = webClientId(activityContext)
        if (clientId == null) {
            _state.update { it.copy(error = "El acceso con Google aún no está activado en Firebase") }
            return
        }
        _state.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            try {
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(GetSignInWithGoogleOption.Builder(clientId).build())
                    .build()
                val credential = CredentialManager.create(activityContext).getCredential(activityContext, request).credential
                if (credential !is CustomCredential || credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    throw IllegalStateException("Credencial inesperada: ${credential.type}")
                }
                auth.signInWithGoogle(GoogleIdTokenCredential.createFrom(credential.data).idToken)
                _state.value = AuthUiState()
            } catch (e: CancellationException) {
                throw e
            } catch (_: GetCredentialCancellationException) {
                // El usuario cerró el selector: no es un error.
            } catch (e: Exception) {
                Log.e("Finia", "Falló el acceso con Google", e)
                _state.update { it.copy(error = mensajeDeError(e)) }
            } finally {
                _state.update { it.copy(cargando = false) }
            }
        }
    }
}

/**
 * ID del cliente web de OAuth que genera el plugin de Google Services a partir de
 * google-services.json. Solo existe cuando Google está activado como proveedor en Firebase Auth;
 * se busca por nombre para que la app compile también sin él.
 */
@SuppressLint("DiscouragedApi")
private fun webClientId(context: Context): String? {
    val id = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    return if (id == 0) null else context.getString(id).takeIf { it.isNotBlank() }
}

private fun mensajeDeError(e: Exception): String = when (e) {
    is NoCredentialException -> "No hay una cuenta de Google en este teléfono. Agrégala en Ajustes e inténtalo de nuevo"
    is FirebaseAuthUserCollisionException -> "Ese correo ya tiene una cuenta con otro método de acceso"
    is FirebaseNetworkException -> "Sin conexión. Revisa tu internet e inténtalo de nuevo"
    is FirebaseTooManyRequestsException -> "Demasiados intentos. Espera unos minutos"
    else -> "No pudimos entrar con Google. Inténtalo más tarde"
}
