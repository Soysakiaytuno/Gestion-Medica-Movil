
package com.example.appmedica.repository

import com.example.appmedica.data.remote.SupabaseClient
import com.example.appmedica.model.PerfilUsuario
import com.example.appmedica.model.RolUsuario
import com.example.appmedica.model.SesionUsuario
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import retrofit2.HttpException
import java.io.IOException

/** La cuenta existe en Firebase, pero el paciente aún no abrió el enlace de verificación. */
class CorreoNoVerificado : IllegalStateException("Verifica tu correo electrónico para continuar.")

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    suspend fun iniciarSesion(
        correo: String,
        contrasena: String
    ): SesionUsuario {

        if (correo.isBlank()) throw ErrorOperacion("Ingresa tu correo electrónico.")
        if (contrasena.isBlank()) throw ErrorOperacion("Ingresa tu contraseña.")

        // 1. Autenticar las credenciales con Firebase
        val resultado = auth.signInWithEmailAndPassword(
            correo.trim(),
            contrasena
        ).await()

        try {
            val usuario = resultado.user
                ?: throw ErrorOperacion("No se pudo iniciar sesión. Vuelve a intentarlo.")

            // 2. Consultar el perfil utilizando el UID autenticado
            val documento = firestore.collection("perfiles")
                .document(usuario.uid)
                .get()
                .await()

            if (!documento.exists()) {
                // Paciente que creó su propia cuenta: no tiene perfil en Firestore
                return sesionPacienteNuevo(usuario)
            }

            // 3. Convertir el rol de Firestore a nuestro enum
            val rol = when (documento.getString("rol")) {
                "MEDICO" -> RolUsuario.MEDICO
                "PACIENTE" -> RolUsuario.PACIENTE
                else -> throw ErrorOperacion("Tu cuenta necesita ser revisada antes de ingresar. Contacta al responsable.")
            }

            if (documento.getBoolean("activo") != true) {
                throw ErrorOperacion("Tu cuenta está desactivada. Contacta al responsable de la aplicación.")
            }

            val nombre = documento.getString("nombre")
                ?.takeIf { it.isNotBlank() }
                ?: throw ErrorOperacion("Faltan datos de tu cuenta. Contacta al responsable para completarlos.")

            val correoPerfil = documento.getString("correo")
                ?.takeIf { it.isNotBlank() }
                ?: throw ErrorOperacion("Faltan datos de tu cuenta. Contacta al responsable para completarlos.")

            val pacienteId = documento.getString("pacienteId")
                ?.takeIf { it.isNotBlank() }

            if (rol == RolUsuario.PACIENTE && pacienteId == null) {
                throw ErrorOperacion("Tu cuenta aún no está vinculada a una ficha de paciente. Contacta al responsable.")
            }

            // 4. Construir el perfil
            val perfil = PerfilUsuario(
                uid = usuario.uid,
                nombre = nombre,
                correo = correoPerfil,
                rol = rol,
                activo = true,
                pacienteId = pacienteId
            )

            // 5. Devolver la sesión autenticada
            return SesionUsuario(
                perfil = perfil,
                correoVerificado = usuario.isEmailVerified
            )

        } catch (excepcion: Exception) {
            // No conservar una sesión sin perfil válido
            auth.signOut()
            throw excepcion
        }
    }

    // Crear la cuenta de un paciente: Firebase Auth guarda el correo y la contraseña
    suspend fun registrarCuenta(
        correo: String,
        contrasena: String
    ) {
        val resultado = auth.createUserWithEmailAndPassword(
            correo,
            contrasena
        ).await()

        try {
            val usuario = resultado.user
                ?: throw ErrorOperacion("No se pudo crear la cuenta. Vuelve a intentarlo.")

            // Firebase envía al correo el enlace para verificarlo, en español
            auth.setLanguageCode("es")
            usuario.sendEmailVerification().await()

        } finally {
            // Firebase inicia sesión al crear la cuenta; se cierra para que
            // el paciente entre desde el login una vez verificado su correo
            auth.signOut()
        }
    }

    // Volver a enviar el enlace a una cuenta que aún no verificó su correo
    suspend fun reenviarVerificacion(
        correo: String,
        contrasena: String
    ) {
        val resultado = auth.signInWithEmailAndPassword(
            correo.trim(),
            contrasena
        ).await()

        try {
            val usuario = resultado.user
                ?: throw ErrorOperacion("No se pudo reenviar el correo. Vuelve a intentarlo.")

            auth.setLanguageCode("es")
            usuario.sendEmailVerification().await()

        } finally {
            auth.signOut()
        }
    }

    // Paciente sin perfil en Firestore: el servidor busca su ficha
    // (la que registró el médico) por el correo verificado de la cuenta
    private suspend fun sesionPacienteNuevo(usuario: FirebaseUser): SesionUsuario {
        if (!usuario.isEmailVerified) throw CorreoNoVerificado()

        val ficha = try {
            SupabaseClient.crear().vincularCuenta(SupabaseClient.token(usuario.uid))
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            val mensaje = when (e.code()) {
                403 -> "Tu cuenta aún no está vinculada a una ficha de paciente. Pide a tu médico que te registre con este mismo correo."
                404 -> "La vinculación de cuentas todavía no está disponible. Inténtalo más tarde."
                else -> "No se pudo vincular tu cuenta. Inténtalo más tarde."
            }
            throw ErrorOperacion(mensaje, e)
        } catch (e: IOException) {
            throw ErrorOperacion("No hay conexión. Revisa tu internet y vuelve a intentarlo.", e)
        }

        val perfil = PerfilUsuario(
            uid = usuario.uid,
            nombre = ficha.nombre,
            correo = usuario.email.orEmpty(),
            rol = RolUsuario.PACIENTE,
            activo = true,
            pacienteId = ficha.pacienteId
        )

        return SesionUsuario(
            perfil = perfil,
            correoVerificado = true
        )
    }

    suspend fun sesionSigueDisponible(uid: String): Boolean = comprobarCuentaActual(
        uid, { auth.currentUser?.uid }, { auth.currentUser?.reload()?.await() }
    )

    fun cerrarSesion() {
        auth.signOut()
    }

}
