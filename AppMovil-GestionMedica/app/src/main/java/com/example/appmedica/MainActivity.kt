package com.example.appmedica

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import androidx.compose.runtime.remember
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.compose.ui.platform.LocalContext
import com.example.appmedica.model.PerfilUsuario
import com.example.appmedica.viewmodel.SesionMedicaViewModel
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.appmedica.model.EstadoCita
import com.example.appmedica.model.PerfilUsuario
import com.example.appmedica.model.RolUsuario
import com.example.appmedica.navigation.AccesoNavigation
import com.example.appmedica.navigation.AppNavigation
import com.example.appmedica.utils.EstadoNotificaciones
import com.example.appmedica.utils.Recordatorio
import com.example.appmedica.utils.RevisionCitas
import com.example.appmedica.viewmodel.AuthViewModel
import com.example.appmedica.viewmodel.EstadoAutenticacion
import com.example.appmedica.viewmodel.SesionMedicaViewModel

class MainActivity : ComponentActivity() {

    private val pedirPermisoNotificaciones =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            pedirPermisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            MaterialTheme {

                val authViewModel: AuthViewModel = viewModel {
                    AuthViewModel()
                }

                val estadoAuth by authViewModel.estado
                    .collectAsStateWithLifecycle()

                when (val estado = estadoAuth) {

                    is EstadoAutenticacion.Autenticado -> {

                        key(estado.sesion.perfil) {
                            SesionMedica(estado.sesion.perfil, authViewModel::cerrarSesion)
                        }
                    }

                    else -> {
                        AccesoNavigation(
                            estado = estado,
                            onIniciarSesion = authViewModel::iniciarSesion,
                            onReenviarVerificacion = authViewModel::reenviarVerificacion
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SesionMedica(perfil: PerfilUsuario, cerrarSesion: () -> Unit) {
    val context = LocalContext.current
    val owner = remember {
        object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
    }
    DisposableEffect(owner) {
        onDispose { owner.viewModelStore.clear() }
    }
    CompositionLocalProvider(
        LocalViewModelStoreOwner provides owner
    ) {
        val sesion: SesionMedicaViewModel = viewModel {
            SesionMedicaViewModel(context.applicationContext, perfil)
        }
        val sync by sesion.estado.collectAsStateWithLifecycle()
        val cicloDeVida = LocalLifecycleOwner.current.lifecycle
        LaunchedEffect(sesion, cicloDeVida) {
            cicloDeVida.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (isActive) {
                    sesion.actualizar()
                    delay(30_000)
                }
            }
        }

        // Guarda el perfil y activa la revisión periódica de avisos (cada ~15 min)
        LaunchedEffect(perfil) {
            EstadoNotificaciones.guardarPerfil(context, perfil.uid, perfil.rol, perfil.pacienteId)
            RevisionCitas.activar(context)
        }

        // Programa/cancela los recordatorios de las citas aceptadas del paciente
        LaunchedEffect(sesion) {
            val pacienteId = perfil.pacienteId?.takeIf { it.isNotBlank() }
            if (perfil.rol != RolUsuario.PACIENTE || pacienteId == null) return@LaunchedEffect
            var anteriores = emptySet<String>()
            sesion.citas.observarAgenda(null, pacienteId).collect { lista ->
                val aceptadas = lista.filter { it.estado == EstadoCita.ACEPTADA }
                aceptadas.forEach { Recordatorio.programarRecordatorios(context, it) }
                lista.filter { it.estado != EstadoCita.ACEPTADA }
                    .forEach { Recordatorio.cancelarRecordatorios(context, it.id) }
                val ids = aceptadas.map { it.id }.toSet()
                (anteriores - ids).forEach { Recordatorio.cancelarRecordatorios(context, it) }
                anteriores = ids
            }
        }

        // Al cerrar sesión: se detiene la revisión y se cancelan las alarmas de esta cuenta
        val cerrarSesionLimpio = {
            RevisionCitas.desactivar(context)
            Recordatorio.cancelarTodos(context)
            EstadoNotificaciones.borrarPerfil(context)
            cerrarSesion()
        }

        Column(Modifier.fillMaxSize().padding(WindowInsets.statusBars.asPaddingValues())) {
            if (sync.error.isNotBlank()) {
                Text(sync.error, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Box(Modifier.weight(1f)) {
                AppNavigation(sesion.pacientes, sesion.citas, perfil, sesion.historial, sesion.diagnosticos,
                    sync.cargando, sesion::actualizar, cerrarSesionLimpio)
            }
        }
    }
}