package com.example.appmedica.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.example.appmedica.model.*
import com.example.appmedica.ui.components.BotonVolver
import com.example.appmedica.ui.components.FormaCampoFormulario
import com.example.appmedica.ui.components.coloresCampoFormulario
import com.example.appmedica.ui.components.esquemaColorFormularioUnificado
import com.example.appmedica.ui.theme.*
import com.example.appmedica.viewmodel.AgendaDatos
import com.example.appmedica.viewmodel.CitasEstado
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MarcoCitas(
    titulo: String,
    volver: () -> Unit,
    colorScheme: ColorScheme = lightColorScheme(
        primary = AzulOscuro, onPrimary = FondoBlanco,
        primaryContainer = AzulClaro, onPrimaryContainer = AzulPrincipal,
        secondaryContainer = AzulPildora, onSecondaryContainer = AzulPrincipal,
        surface = FondoBlanco, onSurface = TextoOscuro
    ),
    botones: (@Composable ColumnScope.() -> Unit)? = null,
    contenido: @Composable ColumnScope.() -> Unit
) {
    // Tema local que reutiliza la paleta; no modifica las pantallas existentes.
    MaterialTheme(colorScheme = colorScheme) {
        Scaffold(
            topBar = { TopAppBar(
                title = { Text(titulo, fontWeight = FontWeight.Bold) },
                navigationIcon = { BotonVolver(onClick = volver, modifier = Modifier.padding(start = 8.dp)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AzulPrincipal, titleContentColor = FondoBlanco)
            ) },
            containerColor = FondoBlanco
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
                // Contenido: ocupa el espacio disponible y hace scroll
                Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp), content = contenido)
                // Botones: fijos abajo (mismas medidas que en Registrar Paciente)
                if (botones != null) {
                    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 48.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp), content = botones)
                }
            }
        }
    }
}

internal fun nombrePaciente(p: Paciente, incluirMaterno: Boolean = false): String =
    listOfNotNull(p.nombre, p.apellidoPaterno, p.apellidoMaterno.takeIf { incluirMaterno })
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .joinToString(" ")
        .ifEmpty { "Paciente" }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BuscadorPaciente(
    pacientes: List<Paciente>,
    coincidencias: List<Paciente>,
    busqueda: String,
    seleccionado: String,
    enabled: Boolean,
    onBusquedaChange: (String) -> Unit,
    onSeleccionar: (String) -> Unit
) {
    val focus = LocalFocusManager.current
    var abierto by remember { mutableStateOf(false) }
    val pacienteSeleccionado = pacientes.find { it.id == seleccionado }
    // Al editar una cita, muestra en el campo el paciente que ya tiene asignado
    LaunchedEffect(pacienteSeleccionado) {
        pacienteSeleccionado?.let { onBusquedaChange(nombrePaciente(it)) }
    }
    ExposedDropdownMenuBox(expanded = abierto && enabled, onExpandedChange = { abierto = it }) {
        OutlinedTextField(
            value = busqueda,
            onValueChange = { texto ->
                onBusquedaChange(texto)
                // Si se escribe sobre un paciente ya elegido, la selección se quita
                if (seleccionado.isNotEmpty()) onSeleccionar("")
                abierto = true
            },
            label = { Text("Paciente") },
            placeholder = { Text("Buscar paciente") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = abierto && enabled) },
            singleLine = true,
            enabled = enabled,
            shape = FormaCampoFormulario,
            colors = coloresCampoFormulario(),
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
        )
        ExposedDropdownMenu(
            expanded = abierto && enabled,
            onDismissRequest = { abierto = false },
            containerColor = FondoBlanco
        ) {
            if (coincidencias.isEmpty()) {
                DropdownMenuItem(
                    text = { Text("No se encontraron pacientes") },
                    onClick = {},
                    enabled = false,
                    colors = MenuDefaults.itemColors(
                        textColor = TextoOscuro,
                        disabledTextColor = AzulPrincipal.copy(alpha = 0.6f)
                    )
                )
            }
            coincidencias.forEach { p ->
                DropdownMenuItem(
                    text = { Text("${nombrePaciente(p)} (CI: ${p.ci})") },
                    onClick = {
                        abierto = false
                        focus.clearFocus()
                        onBusquedaChange(nombrePaciente(p))
                        onSeleccionar(p.id)
                    },
                    colors = MenuDefaults.itemColors(
                        textColor = TextoOscuro,
                        disabledTextColor = AzulPrincipal.copy(alpha = 0.6f)
                    ),
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                )
            }
        }
    }
}

@Composable
internal fun MensajeOperacion(estado: CitasEstado) {
    if (estado.ocupado) { LinearProgressIndicator(Modifier.fillMaxWidth()); Text("Guardando cambios…") }
    if (estado.error.isNotBlank()) Text(estado.error, color = TextoError)
}

@Composable
fun AgendaCitasScreen(
    datos: AgendaDatos, estado: CitasEstado,
    onFiltro: (EstadoCita?) -> Unit,
    onNueva: () -> Unit, onDetalle: (String) -> Unit, onVolver: () -> Unit
) {
    val esMedico = estado.rol == RolUsuario.MEDICO
    val titulo = if (estado.rol == RolUsuario.PACIENTE) "Mis Citas" else "Tu Agenda de Consultas"
    MarcoCitas(titulo, onVolver) {
        val consultaActual = datos.consulta == estado.consulta
        val cargando = datos.cargando || !consultaActual
        if (esMedico) {
            Button(
                onClick = onNueva,
                enabled = !estado.ocupado && !datos.cargando && datos.pacientes.isNotEmpty(),
                modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AzulPrincipal, contentColor = FondoBlanco)
            ) {
                Icon(Icons.Default.Add, null, Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Crear cita")
            }
            if (!cargando && datos.error.isEmpty() && datos.pacientes.isEmpty()) Text("Primero agrega un paciente desde el inicio.")
        }
        FiltrosCita(estado.filtro, onFiltro, esMedico)
        if (cargando) CircularProgressIndicator()
        if (consultaActual && datos.error.isNotEmpty()) Text(datos.error, color = TextoError)
        MensajeOperacion(estado)
        val visibles = if (consultaActual) datos.citas else emptyList()
        if (!cargando && datos.error.isEmpty() && visibles.isEmpty()) {
            Text(
                if (estado.filtro != null) "No hay citas con este estado." else "No hay citas para mostrar.",
                color = AzulPrincipal
            )
        }
        visibles.forEach { cita ->
            if (esMedico) {
                TarjetaAgendaMedica(cita, datos.pacientes.find { it.id == cita.pacienteId }) { onDetalle(cita.id) }
            } else {
            Card(onClick = { onDetalle(cita.id) }, modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = AzulClaro)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val p = datos.pacientes.find { it.id == cita.pacienteId }
                    Text(p?.let { nombrePaciente(it) } ?: "Paciente", style = MaterialTheme.typography.titleMedium)
                    Text("${cita.fecha} · ${cita.hora}")
                    Text(cita.motivo)
                    Text("Estado: ${cita.estado.etiqueta}")
                    Row(Modifier.align(Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                        Text("Ver cita", color = AzulOscuro)
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            tint = AzulOscuro,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun FiltrosCita(seleccion: EstadoCita?, onFiltro: (EstadoCita?) -> Unit, esMedico: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val opciones = listOf(null to "Todas", EstadoCita.PENDIENTE to "Pendientes",
            EstadoCita.ACEPTADA to "Aceptadas", EstadoCita.RECHAZADA to "Rechazadas")
        opciones.forEach { (estado, texto) ->
            FilterChip(selected = seleccion == estado, onClick = { onFiltro(estado) },
                label = { Text(texto) },
                colors = if (esMedico) FilterChipDefaults.filterChipColors(
                    containerColor = FondoBlanco, labelColor = AzulPrincipal,
                    selectedContainerColor = AzulPrincipal, selectedLabelColor = FondoBlanco
                ) else FilterChipDefaults.filterChipColors())
        }
    }
}

@Composable
fun FormularioCitaScreen(
    datos: AgendaDatos, estado: CitasEstado,
    busqueda: String, coincidencias: List<Paciente>, onBusquedaChange: (String) -> Unit,
    onCambio: (FormularioCita) -> Unit, onGuardar: () -> Unit, onVolver: () -> Unit
) {
    val f = estado.formulario
    val focus = LocalFocusManager.current
    val esMedico = estado.rol == RolUsuario.MEDICO
    MarcoCitas(
        titulo = if (f.id == null) "Nueva Cita" else "Editar Cita",
        volver = onVolver,
        colorScheme = esquemaColorFormularioUnificado(),
        botones = {
            if (esMedico) {
                Button(
                    onClick = {
                        focus.clearFocus()
                        onGuardar()
                    },
                    enabled = !estado.ocupado,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AzulPrincipal,
                        contentColor = FondoBlanco
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Guardar Cita") }
                OutlinedButton(
                    onClick = {
                        focus.clearFocus()
                        onVolver()
                    },
                    border = BorderStroke(1.dp, AzulPrincipal),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = FondoBlanco,
                        contentColor = AzulPrincipal
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Cancelar", color = AzulPrincipal) }
            }
        }
    ) {
        if (!esMedico) {
            Text("Solo el médico puede crear o editar citas.")
        } else {
            BuscadorPaciente(
                pacientes = datos.pacientes,
                coincidencias = coincidencias,
                busqueda = busqueda,
                seleccionado = f.pacienteId,
                enabled = !estado.ocupado,
                onBusquedaChange = onBusquedaChange,
                onSeleccionar = { onCambio(f.copy(pacienteId = it)) }
            )
            OutlinedTextField(
                value = f.fecha,
                onValueChange = { onCambio(f.copy(fecha = it)) },
                label = { Text("Fecha (AAAA-MM-DD)") },
                singleLine = true,
                enabled = !estado.ocupado,
                shape = FormaCampoFormulario,
                colors = coloresCampoFormulario(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = f.hora,
                onValueChange = { onCambio(f.copy(hora = it)) },
                label = { Text("Hora (HH:mm)") },
                singleLine = true,
                enabled = !estado.ocupado,
                shape = FormaCampoFormulario,
                colors = coloresCampoFormulario(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = f.motivo,
                onValueChange = { onCambio(f.copy(motivo = it)) },
                label = { Text("Motivo de la cita") },
                minLines = 2,
                enabled = !estado.ocupado,
                shape = FormaCampoFormulario,
                colors = coloresCampoFormulario(),
                modifier = Modifier.fillMaxWidth()
            )
            MensajeOperacion(estado)
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun FormularioCitaScreenPreview() {
    val pacientePreview = Paciente(
        id = "pac-preview-1",
        nombre = "Lucía",
        apellidoPaterno = "Fernández",
        apellidoMaterno = "Vargas",
        ci = "8451230",
        email = "lucia.fernandez@ejemplo.com",
        celular = "71234567",
        fechaNacimiento = LocalDate.of(1994, 6, 18)
    )
    FormularioCitaScreen(
        datos = AgendaDatos(pacientes = listOf(pacientePreview), cargando = false),
        estado = CitasEstado(
            rol = RolUsuario.MEDICO,
            formulario = FormularioCita(
                pacienteId = pacientePreview.id,
                fecha = "2026-12-20",
                hora = "10:30",
                motivo = "Control médico general"
            )
        ),
        busqueda = "Lucía Fernández",
        coincidencias = listOf(pacientePreview),
        onBusquedaChange = {},
        onCambio = {},
        onGuardar = {},
        onVolver = {}
    )
}
