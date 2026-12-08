package com.example.appmedica.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.appmedica.model.Diagnostico
import com.example.appmedica.model.EstadoReceta
import com.example.appmedica.model.Medicamento
import com.example.appmedica.model.Paciente
import com.example.appmedica.model.Receta
import com.example.appmedica.model.TipoMedicamento
import com.example.appmedica.model.calcularEdad
import com.example.appmedica.ui.components.BotonVolver
import com.example.appmedica.ui.theme.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HistorialMedicoScreen(
    paciente: Paciente?,
    onVolver: () -> Unit,
    onAgregarDiagnostico: (() -> Unit)? = null,
    onEditarDiagnostico: ((Diagnostico) -> Unit)? = null,
    diagnosticos: List<Diagnostico> = emptyList(),
    recetas: List<Receta> = emptyList(),
    medicamentos: List<Medicamento> = emptyList(),
    tipos: List<TipoMedicamento> = emptyList(),
    errorRecetas: String = "",
    onNuevaReceta: (() -> Unit)? = null,
    onEditarReceta: ((Receta) -> Unit)? = null,
    onCambiarEstadoReceta: ((Receta, EstadoReceta) -> Unit)? = null,
    onEliminarReceta: ((Receta) -> Unit)? = null
) {
    Scaffold(
        topBar = { TopBarHistorial(onVolver) },
        containerColor = FondoBlanco
    ) { padding ->
        if (paciente == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                OutlinedCard(
                    modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.outlinedCardColors(containerColor = FondoTarjetaDiagnostico.copy(alpha = 0.45f)),
                    border = BorderStroke(1.dp, AzulPildora.copy(alpha = 0.65f))
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(color = AzulClaro, shape = CircleShape, modifier = Modifier.size(48.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = AzulPrincipal,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Text(
                            text = "No se encontró información del paciente.",
                            color = AzulPrincipal,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    item { SeccionVistaPreviaPaciente(paciente, diagnosticos.size) }
                    if (onAgregarDiagnostico != null) {
                        item {
                            Button(
                                onClick = onAgregarDiagnostico,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AzulOscuro, contentColor = FondoBlanco)
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Registrar diagnóstico", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    item {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Historial de atenciones",
                                    modifier = Modifier.semantics { heading() },
                                    color = AzulPrincipal,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Más recientes primero",
                                    color = AzulOscuro.copy(alpha = 0.8f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Surface(
                                color = AzulClaro,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, AzulPildora.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    diagnosticos.size.toString(),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    color = AzulPrincipal,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    if (diagnosticos.isEmpty()) {
                        item {
                            OutlinedCard(
                                colors = CardDefaults.outlinedCardColors(
                                    containerColor = FondoTarjetaDiagnostico.copy(alpha = 0.45f)
                                ),
                                border = BorderStroke(1.dp, AzulPildora.copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "Un historial por comenzar",
                                        modifier = Modifier.semantics { heading() },
                                        color = AzulPrincipal,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Este paciente aún no tiene diagnósticos registrados.",
                                        color = AzulOscuro,
                                        style = MaterialTheme.typography.bodyMedium,
                                        lineHeight = 22.sp
                                    )
                                }
                            }
                        }
                    } else {
                        items(diagnosticos, key = { it.id }) { diagnostico ->
                            ItemDiagnosticoCard(
                                diagnostico,
                                onEditar = onEditarDiagnostico?.let { { it(diagnostico) } }
                            )
                        }
                    }
                    item { EncabezadoRecetas(recetas.size, onNuevaReceta) }
                    if (errorRecetas.isNotBlank()) {
                        item { ErrorRecetas(errorRecetas) }
                    }
                    if (recetas.isEmpty()) {
                        item { SinRecetas() }
                    } else {
                        items(recetas, key = { it.id }) { receta ->
                            TarjetaReceta(receta, medicamentos, tipos,
                                onEditar = onEditarReceta,
                                onCambiarEstado = onCambiarEstadoReceta,
                                onEliminar = onEliminarReceta)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TopBarHistorial(onVolver: () -> Unit) {
    Surface(
        color = FondoEncabezadoHistorial,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    BotonVolver(onClick = onVolver)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Historial médico",
                            modifier = Modifier.semantics { heading() },
                            color = FondoBlanco,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Registro de atenciones",
                            color = AzulPildora,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            HorizontalDivider(color = AzulOscuro.copy(alpha = 0.7f), thickness = 1.dp)
        }
    }
}

@Composable
fun SeccionVistaPreviaPaciente(paciente: Paciente, totalConsultas: Int) {
    Surface(
        color = AzulPrincipal,
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, AzulPildora.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    color = AzulOscuro,
                    shape = CircleShape,
                    border = BorderStroke(1.5.dp, AzulPildora.copy(alpha = 0.55f)),
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        val iniciales = "${paciente.nombre.firstOrNull() ?: ""}${paciente.apellidoPaterno.firstOrNull() ?: ""}".uppercase()
                        Text(
                            text = iniciales.ifEmpty { "P" },
                            color = FondoBlanco,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "PACIENTE",
                        color = AzulPildora,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = listOf(paciente.nombre, paciente.apellidoPaterno, paciente.apellidoMaterno)
                            .filter { it.isNotBlank() }
                            .joinToString(" "),
                        color = FondoBlanco,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 26.sp
                    )
                    Surface(
                        color = AzulOscuro,
                        shape = RoundedCornerShape(50.dp),
                        border = BorderStroke(1.dp, AzulPildora.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "CI: ${paciente.ci}",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            color = AzulClaro,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = AzulOscuro.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AzulPildora.copy(alpha = 0.22f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Nacimiento",
                            color = AzulPildora,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = fechaHistorial(paciente.fechaNacimiento.toString()),
                            color = FondoBlanco,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Surface(
                    color = AzulOscuro.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AzulPildora.copy(alpha = 0.22f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Edad",
                            color = AzulPildora,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${calcularEdad(paciente.fechaNacimiento)} años",
                            color = FondoBlanco,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Surface(
                color = AzulPildora.copy(alpha = 0.14f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, AzulPildora.copy(alpha = 0.24f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Email,
                            contentDescription = null,
                            tint = AzulClaro,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Email: ${paciente.email}",
                            color = FondoBlanco,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    HorizontalDivider(color = AzulPildora.copy(alpha = 0.18f))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Phone,
                            contentDescription = null,
                            tint = AzulClaro,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Celular: ${paciente.celular}",
                            color = FondoBlanco,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            Surface(
                color = AzulClaro,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Diagnósticos registrados: $totalConsultas",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    color = AzulPrincipal,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun ItemDiagnosticoCard(diagnostico: Diagnostico, onEditar: (() -> Unit)? = null) {
    var descripcionExpandida by rememberSaveable(diagnostico.id, diagnostico.descripcion) { mutableStateOf(false) }
    var descripcionRecortada by remember(diagnostico.id, diagnostico.descripcion) { mutableStateOf(false) }
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = FondoBlanco),
        elevation = CardDefaults.outlinedCardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, AzulPildora.copy(alpha = 0.7f))
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = FondoTarjetaDiagnostico,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AzulPildora.copy(alpha = 0.45f)),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Text(
                        text = "Fecha: ${fechaHistorial(diagnostico.fecha)}",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        color = AzulPrincipal,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (diagnostico.version > 1) {
                    Surface(
                        color = AzulClaro,
                        shape = RoundedCornerShape(50.dp),
                        border = BorderStroke(1.dp, AzulPildora)
                    ) {
                        Text(
                            text = "Editado",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            color = AzulOscuro,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Text(
                text = diagnostico.titulo,
                modifier = Modifier.semantics { heading() },
                color = AzulPrincipal,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                lineHeight = 28.sp
            )

            Surface(
                color = FondoTarjetaDiagnostico.copy(alpha = 0.35f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, AzulPildora.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .fillMaxHeight()
                            .background(AzulOscuro, RoundedCornerShape(4.dp))
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "DETALLE DE LA CONSULTA",
                            color = AzulOscuro,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp
                        )
                        Text(
                            text = diagnostico.descripcion,
                            color = TextoOscuro,
                            style = MaterialTheme.typography.bodyLarge,
                            lineHeight = 25.sp,
                            maxLines = if (descripcionExpandida) Int.MAX_VALUE else 4,
                            overflow = TextOverflow.Ellipsis,
                            onTextLayout = { resultado ->
                                if (!descripcionExpandida) descripcionRecortada = resultado.hasVisualOverflow
                            }
                        )
                    }
                }
            }

            if (descripcionRecortada || descripcionExpandida || onEditar != null) {
                HorizontalDivider(color = AzulPildora.copy(alpha = 0.45f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (descripcionRecortada || descripcionExpandida) {
                        TextButton(
                            onClick = { descripcionExpandida = !descripcionExpandida },
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = ButtonDefaults.textButtonColors(contentColor = AzulOscuro),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = if (descripcionExpandida) "Ver menos" else "Ver más",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }
                    if (onEditar != null) {
                        TextButton(
                            onClick = onEditar,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .semantics { contentDescription = "Editar diagnóstico: ${diagnostico.titulo}" },
                            colors = ButtonDefaults.textButtonColors(contentColor = AzulOscuro),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Editar diagnóstico", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

private fun fechaHistorial(fecha: String): String = runCatching {
    LocalDate.parse(fecha).format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.forLanguageTag("es")))
}.getOrDefault(fecha)

@Preview(showBackground = true)
@Composable
fun HistorialMedicoScreenPreview() {
    MaterialTheme { HistorialMedicoScreen(paciente = null, onVolver = {}) }
}

private fun pacientePreview() = Paciente(
    id = "pac-preview-1",
    nombre = "Lucía",
    apellidoPaterno = "Fernández",
    apellidoMaterno = "Vargas",
    ci = "8451230",
    email = "lucia.fernandez@ejemplo.com",
    celular = "71234567",
    fechaNacimiento = LocalDate.of(1994, 6, 18)
)

private fun diagnosticosPreview() = listOf(
    Diagnostico(
        id = "diag-2",
        fecha = "2026-11-28",
        titulo = "Control de hipertensión arterial",
        descripcion = "Paciente acude a control periódico con presión arterial estabilizada en 120/78 mmHg. Se mantiene esquema actual de losartán 50 mg cada 24 horas, se refuerza dieta hiposódica, actividad física moderada de 30 minutos diarios y control de laboratorio en cuatro semanas.",
        version = 2
    ),
    Diagnostico(
        id = "diag-1",
        fecha = "2026-10-12",
        titulo = "Evaluación clínica inicial",
        descripcion = "Consulta general por cefalea ocasional. Examen físico sin hallazgos agudos.",
        version = 1
    )
)

@Preview(showBackground = true, showSystemUi = true, name = "Medico con historial")
@Composable
fun HistorialMedicoDoctorPreview() {
    MaterialTheme {
        HistorialMedicoScreen(
            paciente = pacientePreview(),
            onVolver = {},
            onAgregarDiagnostico = {},
            onEditarDiagnostico = {},
            diagnosticos = diagnosticosPreview()
        )
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "Paciente solo lectura")
@Composable
fun HistorialMedicoPacienteSoloLecturaPreview() {
    MaterialTheme {
        HistorialMedicoScreen(
            paciente = pacientePreview(),
            onVolver = {},
            diagnosticos = diagnosticosPreview()
        )
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "Historial vacio")
@Composable
fun HistorialMedicoVacioPreview() {
    MaterialTheme {
        HistorialMedicoScreen(
            paciente = pacientePreview(),
            onVolver = {},
            onAgregarDiagnostico = {},
            diagnosticos = emptyList()
        )
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "Paciente no encontrado")
@Composable
fun HistorialMedicoPacienteNuloPreview() {
    MaterialTheme {
        HistorialMedicoScreen(
            paciente = null,
            onVolver = {}
        )
    }
}
