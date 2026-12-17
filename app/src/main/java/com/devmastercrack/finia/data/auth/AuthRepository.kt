package com.devmastercrack.finia.data.auth

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.userProfileChangeRequest
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

data class AuthUser(val uid: String, val nombre: String, val email: String)

@Singleton
class AuthRepository @Inject constructor(private val auth: FirebaseAuth) {

    // FirebaseAuth restaura la sesión guardada de forma síncrona, así que el valor inicial ya es
    // el bueno: no hace falta un estado "cargando sesión".
    private val _user = MutableStateFlow(auth.currentUser?.toAuthUser())
    val user: StateFlow<AuthUser?> = _user.asStateFlow()

    init {
        auth.addAuthStateListener { _user.value = it.currentUser?.toAuthUser() }
    }

    suspend fun signIn(email: String, password: String) {
        auth.signInWithEmailAndPassword(email, password).await()
    }

    suspend fun signUp(nombre: String, email: String, password: String) {
        val user = auth.createUserWithEmailAndPassword(email, password).await().user ?: return
        // La cuenta ya existe en este punto: si falla guardar el nombre no se trata como un
        // registro fallido, solo se muestra el correo en su lugar.
        try {
            user.updateProfile(userProfileChangeRequest { displayName = nombre }).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
        // El listener de sesión se dispara antes de que exista el nombre; se vuelve a publicar.
        _user.value = auth.currentUser?.toAuthUser()
    }

    suspend fun sendPasswordReset(email: String) {
        auth.sendPasswordResetEmail(email).await()
    }

    fun signOut() = auth.signOut()
}

private fun FirebaseUser.toAuthUser() = AuthUser(
    uid = uid,
    nombre = displayName?.takeIf { it.isNotBlank() } ?: email.orEmpty().substringBefore('@'),
    email = email.orEmpty(),
)
