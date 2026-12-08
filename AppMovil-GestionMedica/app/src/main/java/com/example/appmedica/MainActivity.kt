
package com.example.appmedica

import android.Manifest
import android.content.pm.PackageManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.example.appmedica.model.RolUsuario
import com.example.appmedica.utils.RecordatorioMedicamento
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.appmedica.navigation.AccesoNavigation
import com.example.appmedica.navigation.AppNavigation
import com.example.appmedica.viewmodel.AuthViewModel
import com.example.appmedica.viewmodel.EstadoAutenticacion

class MainActivity : ComponentActivity() {

    /** Ítem de receta que pidió la notificación. Null cuando se abre normal. */
    private val tratamientoPedido = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        tratamientoPedido.value = intent?.getStringExtra(RecordatorioMedicamento.EXTRA_ITEM_RECETA)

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
                            SesionMedica(estado.sesion.perfil, authViewModel::cerrarSesion,
                                tratamientoPedido, ::tratamientoAtendido)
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

    /** La app ya estaba abierta: el destino llega por aquí. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        tratamientoPedido.value = intent.getStringExtra(RecordatorioMedicamento.EXTRA_ITEM_RECETA)
    }

    private fun tratamientoAtendido() { tratamientoPedido.value = null }
}

@Composable
private fun SesionMedica(
    perfil: PerfilUsuario,
    cerrarSesion: () -> Unit,
    tratamientoPedido: StateFlow<String?>,
    onTratamientoAtendido: () -> Unit
) {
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
        LaunchedEffect(sesion) { sesion.actualizar() }

        // Desde Android 13 las notificaciones no se muestran sin permiso del usuario.
        val pedirNotificaciones = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { }
        LaunchedEffect(perfil.rol) {
            if (perfil.rol == RolUsuario.PACIENTE &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                pedirNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        // Los recordatorios se rehacen cada vez que cambian las recetas del paciente:
        // al recetar, al editar, al suspender y al sincronizar con el servidor.
        LaunchedEffect(sesion) {
            val pacienteId = perfil.pacienteId?.takeIf { it.isNotBlank() }
            if (perfil.rol != RolUsuario.PACIENTE || pacienteId == null) return@LaunchedEffect
            combine(
                sesion.recetas.observarPorPaciente(pacienteId),
                sesion.recetas.observarMedicamentos(),
                sesion.recetas.observarTipos()
            ) { recetas, medicamentos, tipos ->
                RecordatorioMedicamento.avisosDe(recetas, medicamentos, tipos, LocalDate.now().toString())
            }.collect { avisos -> RecordatorioMedicamento.sincronizar(context, avisos) }
        }

        Column(Modifier.fillMaxSize().padding(WindowInsets.statusBars.asPaddingValues())) {
            if (sync.error.isNotBlank()) {
                Text(sync.error, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Box(Modifier.weight(1f)) {
                AppNavigation(sesion.pacientes, sesion.citas, perfil, sesion.historial, sesion.diagnosticos,
                    sesion.recetas, sync.cargando, sesion::actualizar, cerrarSesion,
                    tratamientoPedido, onTratamientoAtendido)
            }
        }
    }
}
