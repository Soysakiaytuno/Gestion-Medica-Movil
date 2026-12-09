package com.example.appmedica.repository

import com.google.firebase.auth.FirebaseAuthInvalidUserException
import kotlinx.coroutines.CancellationException

internal suspend fun comprobarCuentaActual(uid: String, uidActual: () -> String?, recargar: suspend () -> Unit): Boolean {
    if (uidActual() != uid) return false
    return try {
        recargar()
        uidActual() == uid
    } catch (e: CancellationException) {
        throw e
    } catch (_: FirebaseAuthInvalidUserException) {
        false
    } catch (_: Exception) {
        true
    }
}
