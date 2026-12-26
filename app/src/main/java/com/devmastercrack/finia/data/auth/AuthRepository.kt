package com.devmastercrack.finia.data.auth

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

data class AuthUser(val uid: String, val nombre: String, val email: String)

/**
 * La única forma de entrar es con Google. El uid de Firebase que se obtiene es siempre el mismo
 * para la misma cuenta de Google, así que los datos de `users/{uid}` lo siguen a cualquier
 * celular, reinstalación o ambiente (dev, qa y producción comparten proyecto).
 */
@Singleton
class AuthRepository @Inject constructor(private val auth: FirebaseAuth) {

    // FirebaseAuth restaura la sesión guardada de forma síncrona, así que el valor inicial ya es
    // el bueno: no hace falta un estado "cargando sesión".
    private val _user = MutableStateFlow(auth.currentUser?.toAuthUser())
    val user: StateFlow<AuthUser?> = _user.asStateFlow()

    init {
        auth.addAuthStateListener { _user.value = it.currentUser?.toAuthUser() }
    }

    /** Entra (o crea la cuenta la primera vez) con el token de Google que dio Credential Manager. */
    suspend fun signInWithGoogle(idToken: String) {
        auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
    }

    fun signOut() = auth.signOut()
}

private fun FirebaseUser.toAuthUser() = AuthUser(
    uid = uid,
    nombre = displayName?.takeIf { it.isNotBlank() } ?: email.orEmpty().substringBefore('@'),
    email = email.orEmpty(),
)
