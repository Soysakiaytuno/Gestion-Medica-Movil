package com.example.appmedica.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.appmedica.ui.screens.CrearCuentaScreen
import com.example.appmedica.ui.screens.LoginScreen
import com.example.appmedica.viewmodel.CrearCuentaViewModel
import com.example.appmedica.viewmodel.EstadoAutenticacion

private const val LOGIN = "login"
private const val CREAR_CUENTA = "crear_cuenta"

// Pantallas disponibles antes de iniciar sesión
@Composable
fun AccesoNavigation(
    estado: EstadoAutenticacion,
    onIniciarSesion: (String, String) -> Unit,
    onReenviarVerificacion: (String, String) -> Unit
) {
    val navController = rememberNavController()
    val volver: () -> Unit = { navController.popBackStack() }

    NavHost(navController = navController, startDestination = LOGIN) {
        composable(LOGIN) {
            LoginScreen(
                estado = estado,
                onCrearCuenta = { navController.navigate(CREAR_CUENTA) { launchSingleTop = true } },
                onReenviarVerificacion = onReenviarVerificacion,
                onIniciarSesion = onIniciarSesion
            )
        }

        composable(CREAR_CUENTA) {
            // Pantalla → CrearCuentaViewModel → AuthRepository → Firebase Auth
            val crearCuenta: CrearCuentaViewModel = viewModel { CrearCuentaViewModel() }
            val estadoCuenta by crearCuenta.estado.collectAsStateWithLifecycle()
            CrearCuentaScreen(
                estado = estadoCuenta,
                onFormularioChange = crearCuenta::actualizarFormulario,
                onCrearCuenta = crearCuenta::registrar,
                onVolver = volver
            )
        }
    }
}
