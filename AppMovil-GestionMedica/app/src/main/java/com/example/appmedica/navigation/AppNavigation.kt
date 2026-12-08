package com.example.appmedica.navigation

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.appmedica.data.remote.RetrofitClient
import com.example.appmedica.model.PerfilUsuario
import com.example.appmedica.model.EstadoReceta
import com.example.appmedica.model.tomasDelDia
import com.example.appmedica.model.Receta
import com.example.appmedica.model.RolUsuario
import com.example.appmedica.repository.CatalogoMedicamentosRepository
import com.example.appmedica.repository.HistorialRepository
import com.example.appmedica.repository.DiagnosticoRepository
import com.example.appmedica.repository.PacienteRepository
import com.example.appmedica.repository.RecetaRepository
import com.example.appmedica.ui.components.ContenidoActualizable
import com.example.appmedica.viewmodel.CatalogoMedicamentosEstado
import com.example.appmedica.ui.components.BotonVolver
import com.example.appmedica.ui.screens.CatalogoMedicamentosScreen
import com.example.appmedica.ui.screens.HistorialMedicoScreen
import com.example.appmedica.ui.screens.InicioPacienteScreen
import com.example.appmedica.ui.screens.InicioScreen
import com.example.appmedica.ui.screens.PerfilScreen
import com.example.appmedica.ui.screens.RegistrarDiagnosticoDialog
import com.example.appmedica.ui.screens.RegistrarPacienteScreen
import com.example.appmedica.ui.screens.RecetarScreen
import com.example.appmedica.ui.screens.ConfirmarEliminarReceta
import com.example.appmedica.ui.screens.DetalleTratamientoScreen
import com.example.appmedica.ui.screens.TopBarHistorial
import com.example.appmedica.ui.theme.AzulPrincipal
import com.example.appmedica.ui.theme.FondoBlanco
import com.example.appmedica.ui.theme.TextoOscuro
import com.example.appmedica.viewmodel.BuscarPacienteViewModel
import com.example.appmedica.viewmodel.CatalogoMedicamentosViewModel
import com.example.appmedica.viewmodel.HistorialViewModel
import com.example.appmedica.viewmodel.RegistroViewModel
import com.example.appmedica.viewmodel.RecetarViewModel
import com.example.appmedica.viewmodel.RecetasPacienteViewModel
import com.example.appmedica.repository.CitaRepository
import com.example.appmedica.viewmodel.CitasViewModel
import com.example.appmedica.viewmodel.DetalleCitaDatos
import com.example.appmedica.ui.screens.AgendaCitasScreen
import com.example.appmedica.ui.screens.FormularioCitaScreen
import com.example.appmedica.ui.screens.DetalleCitaScreen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private const val INICIO = "inicio"
private const val INICIO_PACIENTE = "inicio_paciente"
private const val REGISTRAR_PACIENTE = "registrar_paciente"
private const val HISTORIAL_MEDICO = "historial_medico"
private const val PACIENTE_ID = "pacienteId"
private const val CATALOGO_MEDICAMENTOS = "catalogo_medicamentos"
private const val RECETAR = "recetar"
private const val RECETAR_PACIENTE = "recetar_paciente"
private const val RECETAR_EDITAR = "recetar_editar"
private const val RECETA_ID = "recetaId"
private const val TRATAMIENTO = "tratamiento"
private const val ITEM_ID = "itemId"

@Composable
fun AppNavigation(repository: PacienteRepository, citasRepository: CitaRepository, perfil: PerfilUsuario,
    historialRepository: HistorialRepository, diagnosticosRepository: DiagnosticoRepository,
    recetasRepository: RecetaRepository,
    actualizando: Boolean = false, onActualizar: () -> Unit = {}, cerrarSesion: () -> Unit = {},
    tratamientoPedido: StateFlow<String?> = MutableStateFlow(null),
    onTratamientoAtendido: () -> Unit = {}) {
    val navController = rememberNavController()
    val esPaciente = perfil.rol == RolUsuario.PACIENTE
    val esMedico = perfil.rol == RolUsuario.MEDICO
    val startDestination = if (esPaciente) INICIO_PACIENTE else INICIO
    val agenda: CitasViewModel = viewModel(
        key = "citas-${perfil.uid}-${perfil.rol.name}-${perfil.pacienteId.orEmpty()}"
    ) {
        CitasViewModel(citasRepository, repository, perfil)
    }
    val datosAgenda by agenda.datos.collectAsStateWithLifecycle()
    val estadoAgenda by agenda.estado.collectAsStateWithLifecycle()
    val volver: () -> Unit = { navController.popBackStack() }
    val nuevaCita: () -> Unit = {
        if (esMedico) {
            agenda.prepararFormulario()
            navController.navigate("formulario_cita") { launchSingleTop = true }
        }
    }
    val redirigirAlInicio: () -> Unit = {
        val destino = if (esPaciente) INICIO_PACIENTE else INICIO
        navController.navigate(destino) {
            popUpTo(destino) { inclusive = false }
            launchSingleTop = true
        }
    }
    val registrar: () -> Unit = {
        navController.navigate(REGISTRAR_PACIENTE) { launchSingleTop = true }
    }
    val abrirHistorial: (String) -> Unit = { pacienteId ->
        navController.navigate("$HISTORIAL_MEDICO/${Uri.encode(pacienteId)}") {
            launchSingleTop = true
        }
    }

    val abrirTratamiento: (String) -> Unit = { itemId ->
        navController.navigate("$TRATAMIENTO/${Uri.encode(itemId)}") { launchSingleTop = true }
    }
    // La notificación pide abrir un medicamento concreto.
    val tratamientoNotificado by tratamientoPedido.collectAsStateWithLifecycle()
    LaunchedEffect(tratamientoNotificado) {
        val itemId = tratamientoNotificado?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        abrirTratamiento(itemId)
        onTratamientoAtendido()
    }

    NavHost(navController = navController, startDestination = startDestination) {
        composable(INICIO_PACIENTE) {
            if (!esPaciente) {
                RutaRestringida(
                    mensaje = "Esta sección es exclusiva para pacientes.",
                    alRedirigir = redirigirAlInicio,
                    onVolver = volver
                )
            } else {
                val resumenProxima by agenda.resumenProxima.collectAsStateWithLifecycle()
                val pacienteId = perfil.pacienteId?.takeIf { it.isNotBlank() }
                val paciente by remember(pacienteId) {
                    pacienteId?.let(repository::observarPaciente) ?: flowOf(null)
                }.collectAsStateWithLifecycle(initialValue = null)
                val diagnosticos by remember(pacienteId) {
                    pacienteId?.let(diagnosticosRepository::observarPorPaciente) ?: flowOf(emptyList())
                }.collectAsStateWithLifecycle(initialValue = emptyList())
                val nombreSaludo = paciente?.nombre?.trim()?.takeIf { it.isNotBlank() }
                    ?: perfil.nombre.trim().ifBlank { "Paciente" }

                ContenidoActualizable(actualizando, onActualizar) {
                    val recetasPropias by remember(pacienteId) {
                        pacienteId?.let(recetasRepository::observarPorPaciente) ?: flowOf(emptyList())
                    }.collectAsStateWithLifecycle(initialValue = emptyList())
                    val catalogoInicio by remember { recetasRepository.observarMedicamentos() }
                        .collectAsStateWithLifecycle(initialValue = emptyList())
                    val tiposInicio by remember { recetasRepository.observarTipos() }
                        .collectAsStateWithLifecycle(initialValue = emptyList())
                    InicioPacienteScreen(
                        nombre = nombreSaludo,
                        resumenCita = resumenProxima,
                        tomasDeHoy = tomasDelDia(recetasPropias, catalogoInicio, tiposInicio,
                            LocalDate.now().toString()),
                        ahora = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
                        irDetalleToma = abrirTratamiento,
                        totalDiagnosticos = diagnosticos.size,
                        ultimoDiagnostico = diagnosticos.firstOrNull(),
                        irMisCitas = { navController.navigate("citas") { launchSingleTop = true } },
                        irMiHistorial = { pacienteId?.let(abrirHistorial) },
                        irPerfil = { navController.navigate("perfil") },
                        irDetalleCita = { id ->
                            if (id.isNotBlank()) {
                                agenda.limpiarError()
                                navController.navigate("cita/${Uri.encode(id)}") { launchSingleTop = true }
                            }
                        }
                    )
                }
            }
        }

        composable(INICIO) {
            if (!esMedico) {
                RutaRestringida(
                    mensaje = "Esta sección es exclusiva para personal médico.",
                    alRedirigir = redirigirAlInicio,
                    onVolver = volver
                )
            } else {
                val resumenProxima by agenda.resumenProxima.collectAsStateWithLifecycle()
                val busqueda: BuscarPacienteViewModel = viewModel { BuscarPacienteViewModel(repository) }
                val query by busqueda.query.collectAsStateWithLifecycle()
                val pacientes by busqueda.pacientes.collectAsStateWithLifecycle()
                ContenidoActualizable(actualizando, onActualizar) {
                    InicioScreen(
                        nombre = perfil.nombre,
                        query = query,
                        pacientes = pacientes,
                        onQueryChange = busqueda::onQueryChange,
                        irAgregarPaciente = registrar,
                        irDetallesPaciente = abrirHistorial,
                        irAgendarCita = nuevaCita,
                        irAgenda = { navController.navigate("citas") { launchSingleTop = true } },
                        irCatalogo = { navController.navigate(RECETAR) { launchSingleTop = true } },
                        irDetalleCita = { id ->
                            agenda.limpiarError()
                            navController.navigate("cita/${Uri.encode(id)}") { launchSingleTop = true}
                        },
                        irPerfil = { navController.navigate("perfil") },
                        resumenCita = resumenProxima
                    )
                }
            }
        }

        composable(RECETAR) {
            if (!esMedico) {
                RutaRestringida(
                    mensaje = "Solo el personal médico puede recetar.",
                    alRedirigir = redirigirAlInicio,
                    onVolver = volver
                )
            } else {
                val recetar: RecetarViewModel = viewModel {
                    RecetarViewModel(recetasRepository, repository)
                }
                LaunchedEffect(recetar) { recetar.empezar() }
                RecetarScreen(
                    vm = recetar,
                    onCancelar = volver,
                    onGuardada = volver,
                    onVerCatalogoOpenFda = {
                        navController.navigate(CATALOGO_MEDICAMENTOS) { launchSingleTop = true }
                    }
                )
            }
        }

        composable(
            route = "$RECETAR_PACIENTE/{$PACIENTE_ID}",
            arguments = listOf(navArgument(PACIENTE_ID) { type = NavType.StringType })
        ) { entrada ->
            val pacienteDestino = entrada.arguments?.getString(PACIENTE_ID).orEmpty()
            if (!esMedico) {
                RutaRestringida("Solo el personal médico puede recetar.", redirigirAlInicio, volver)
            } else {
                val recetar: RecetarViewModel = viewModel {
                    RecetarViewModel(recetasRepository, repository)
                }
                LaunchedEffect(pacienteDestino) { recetar.empezar(pacienteDestino) }
                RecetarScreen(recetar, onCancelar = volver, onGuardada = volver,
                    onVerCatalogoOpenFda = {
                        navController.navigate(CATALOGO_MEDICAMENTOS) { launchSingleTop = true }
                    })
            }
        }

        composable(
            route = "$RECETAR_EDITAR/{$RECETA_ID}",
            arguments = listOf(navArgument(RECETA_ID) { type = NavType.StringType })
        ) { entrada ->
            val recetaDestino = entrada.arguments?.getString(RECETA_ID).orEmpty()
            if (!esMedico) {
                RutaRestringida("Solo el personal médico puede editar recetas.", redirigirAlInicio, volver)
            } else {
                val recetar: RecetarViewModel = viewModel {
                    RecetarViewModel(recetasRepository, repository)
                }
                LaunchedEffect(recetaDestino) { recetar.cargarParaEditar(recetaDestino) }
                RecetarScreen(recetar, onCancelar = volver, onGuardada = volver,
                    onVerCatalogoOpenFda = {
                        navController.navigate(CATALOGO_MEDICAMENTOS) { launchSingleTop = true }
                    })
            }
        }

        composable(
            route = "$TRATAMIENTO/{$ITEM_ID}",
            arguments = listOf(navArgument(ITEM_ID) { type = NavType.StringType })
        ) { entrada ->
            val itemId = entrada.arguments?.getString(ITEM_ID).orEmpty()
            val todas by remember { recetasRepository.observarTodas() }
                .collectAsStateWithLifecycle(initialValue = emptyList())
            val catalogoDetalle by remember { recetasRepository.observarMedicamentos() }
                .collectAsStateWithLifecycle(initialValue = emptyList())
            val tiposDetalle by remember { recetasRepository.observarTipos() }
                .collectAsStateWithLifecycle(initialValue = emptyList())
            val receta = todas.firstOrNull { r -> r.items.any { it.id == itemId } }
            val item = receta?.items?.firstOrNull { it.id == itemId }
            val medicamento = catalogoDetalle.firstOrNull { it.id == item?.medicamentoId }
            ContenidoActualizable(actualizando, onActualizar) {
                DetalleTratamientoScreen(
                    nombre = medicamento?.nombre.orEmpty(),
                    tipo = tiposDetalle.firstOrNull { it.id == medicamento?.tipoId },
                    item = item, receta = receta, onVolver = volver)
            }
        }

        composable(CATALOGO_MEDICAMENTOS) {
            if (!esMedico) {
                RutaRestringida(
                    mensaje = "Esta sección es exclusiva para personal médico.",
                    alRedirigir = redirigirAlInicio,
                    onVolver = volver
                )
            } else {
                val catalogo: CatalogoMedicamentosViewModel = viewModel {
                    CatalogoMedicamentosViewModel(CatalogoMedicamentosRepository(RetrofitClient.apiService))
                }
                val estado by catalogo.estado.collectAsStateWithLifecycle()
                ContenidoActualizable(estado is CatalogoMedicamentosEstado.Loading, catalogo::cargar) {
                    CatalogoMedicamentosScreen(estado, reintentar = catalogo::cargar, volver = volver)
                }
            }
        }

        composable("citas") {
            ContenidoActualizable(actualizando, onActualizar) {
                AgendaCitasScreen(datosAgenda, estadoAgenda,
                    onFiltro = agenda::seleccionarFiltro,
                    onNueva = nuevaCita,
                    onDetalle = { id ->
                        agenda.limpiarError()
                        navController.navigate("cita/${Uri.encode(id)}") { launchSingleTop = true }
                    }, onVolver = volver)
            }
        }
        composable("perfil") {
            val paciente by remember(perfil.pacienteId) {
                perfil.pacienteId?.let(repository::observarPaciente) ?: flowOf(null)
            }.collectAsStateWithLifecycle(initialValue = null)
            PerfilScreen(
                perfil = perfil,
                paciente = paciente,
                cerrarSesion = cerrarSesion,
                volver = volver
            )
        }

        composable("formulario_cita") { entrada ->
            if (!esMedico) {
                RutaRestringida(
                    mensaje = "Esta sección es exclusiva para personal médico.",
                    alRedirigir = redirigirAlInicio,
                    onVolver = volver
                )
            } else {
                val busqueda: BuscarPacienteViewModel = viewModel { BuscarPacienteViewModel(repository) }
                val consulta by busqueda.query.collectAsStateWithLifecycle()
                val coincidencias by busqueda.pacientes.collectAsStateWithLifecycle()
                FormularioCitaScreen(datosAgenda, estadoAgenda,
                    busqueda = consulta,
                    coincidencias = coincidencias,
                    onBusquedaChange = busqueda::onQueryChange,
                    onCambio = agenda::cambiarFormulario,
                    onGuardar = { agenda.guardar { if (navController.currentBackStackEntry == entrada) volver() } },
                    onVolver = volver)
            }
        }
        composable("cita/{citaId}", arguments = listOf(navArgument("citaId") { type = NavType.StringType })) { entrada ->
            val id = entrada.arguments?.getString("citaId").orEmpty()
            val detalle by remember(agenda, id) { agenda.observarDetalle(id) }
                .collectAsStateWithLifecycle(initialValue = DetalleCitaDatos())
            ContenidoActualizable(actualizando, onActualizar) {
                DetalleCitaScreen(id, detalle, datosAgenda.pacientes, estadoAgenda,
                    onEditar = { cita ->
                        if (esMedico) {
                            agenda.prepararFormulario(cita)
                            navController.navigate("formulario_cita") { launchSingleTop = true }
                        }
                    },
                    onResponder = { respuesta, justificativo ->
                        agenda.responder(id, respuesta, justificativo)
                    },
                    onEliminar = {
                        if (esMedico) {
                            agenda.eliminar(id) { if (navController.currentBackStackEntry == entrada) volver() }
                        }
                    },
                    onVolver = volver)
            }
        }

        composable(REGISTRAR_PACIENTE) { entrada ->
            if (!esMedico) {
                RutaRestringida(
                    mensaje = "Esta sección es exclusiva para personal médico.",
                    alRedirigir = redirigirAlInicio,
                    onVolver = volver
                )
            } else {
                val registro: RegistroViewModel = viewModel { RegistroViewModel(repository) }
                val estado by registro.estado.collectAsStateWithLifecycle()
                RegistrarPacienteScreen(
                    formulario = estado.formulario,
                    mensajeError = estado.mensajeError,
                    errores = estado.errores,
                    guardando = estado.guardando,
                    onFormularioChange = registro::actualizarFormulario,
                    onGuardar = {
                        registro.guardar {
                            if (navController.currentBackStackEntry == entrada) volver()
                        }
                    },
                    onVolver = volver
                )
            }
        }

        composable(
            route = "$HISTORIAL_MEDICO/{$PACIENTE_ID}",
            arguments = listOf(navArgument(PACIENTE_ID) { type = NavType.StringType })
        ) { entrada ->
            val solicitado = entrada.arguments?.getString(PACIENTE_ID)
            val propioId = perfil.pacienteId?.takeIf { it.isNotBlank() }
            val autorizado = esMedico || (propioId != null && solicitado == propioId)
            if (!autorizado) {
                Scaffold(
                    topBar = { TopBarHistorial(onVolver = volver) },
                    containerColor = FondoBlanco
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No tienes permiso para ver este historial médico.",
                            color = TextoOscuro
                        )
                    }
                }
            } else {
                val historial: HistorialViewModel = viewModel(
                    key = "historial-${perfil.uid}-${solicitado.orEmpty()}"
                ) {
                    HistorialViewModel(historialRepository, diagnosticosRepository, solicitado, esMedico)
                }
                val datosHistorial by historial.historial.collectAsStateWithLifecycle()
                val registroDiagnostico by historial.registro.collectAsStateWithLifecycle()
                val accionesRecetas: RecetasPacienteViewModel = viewModel(
                    key = "recetas-${perfil.uid}-${solicitado.orEmpty()}"
                ) { RecetasPacienteViewModel(recetasRepository) }
                val errorRecetas by accionesRecetas.error.collectAsStateWithLifecycle()
                val recetasPaciente by remember(solicitado) {
                    solicitado?.let(recetasRepository::observarPorPaciente) ?: flowOf(emptyList())
                }.collectAsStateWithLifecycle(initialValue = emptyList())
                val catalogoMedicamentos by remember { recetasRepository.observarMedicamentos() }
                    .collectAsStateWithLifecycle(initialValue = emptyList())
                val catalogoTipos by remember { recetasRepository.observarTipos() }
                    .collectAsStateWithLifecycle(initialValue = emptyList())
                val recetaAEliminar = remember { mutableStateOf<Receta?>(null) }
                ContenidoActualizable(actualizando, onActualizar) {
                    HistorialMedicoScreen(paciente = datosHistorial?.paciente, onVolver = volver,
                        diagnosticos = datosHistorial?.diagnosticos.orEmpty(),
                        onAgregarDiagnostico = if (esMedico) historial::abrirRegistro else null,
                        onEditarDiagnostico = if (esMedico) historial::abrirEdicion else null,
                        recetas = recetasPaciente,
                        medicamentos = catalogoMedicamentos,
                        tipos = catalogoTipos,
                        errorRecetas = errorRecetas,
                        onNuevaReceta = if (!esMedico) null else ({
                            navController.navigate("$RECETAR_PACIENTE/${Uri.encode(solicitado.orEmpty())}") {
                                launchSingleTop = true
                            }
                        }),
                        onEditarReceta = if (!esMedico) null else ({ receta: Receta ->
                            navController.navigate("$RECETAR_EDITAR/${Uri.encode(receta.id)}") {
                                launchSingleTop = true
                            }
                        }),
                        onCambiarEstadoReceta = if (!esMedico) null else ({ receta: Receta, estado: EstadoReceta ->
                            accionesRecetas.cambiarEstado(receta.id, estado)
                        }),
                        onEliminarReceta = if (!esMedico) null else ({ receta: Receta ->
                            recetaAEliminar.value = receta
                        }))
                }
                recetaAEliminar.value?.let { receta ->
                    ConfirmarEliminarReceta(receta,
                        onConfirmar = {
                            accionesRecetas.eliminar(receta.id)
                            recetaAEliminar.value = null
                        },
                        onCerrar = { recetaAEliminar.value = null })
                }
                if (esMedico && registroDiagnostico.abierto) {
                    RegistrarDiagnosticoDialog(registroDiagnostico, historial::actualizarFormulario,
                        historial::guardarDiagnostico, historial::cerrarRegistro)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RutaRestringida(
    mensaje: String,
    alRedirigir: () -> Unit,
    onVolver: () -> Unit
) {
    LaunchedEffect(Unit) {
        alRedirigir()
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Acceso restringido") },
                navigationIcon = { BotonVolver(onClick = onVolver, modifier = Modifier.padding(start = 8.dp)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AzulPrincipal,
                    titleContentColor = FondoBlanco
                )
            )
        },
        containerColor = FondoBlanco
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(text = mensaje, color = TextoOscuro)
        }
    }
}
