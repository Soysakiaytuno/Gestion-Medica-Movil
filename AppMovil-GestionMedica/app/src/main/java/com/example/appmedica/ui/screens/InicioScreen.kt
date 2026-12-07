package com.example.appmedica.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.appmedica.R
import com.example.appmedica.model.Paciente
import com.example.appmedica.model.calcularEdad
import com.example.appmedica.ui.theme.*
import com.example.appmedica.viewmodel.ResumenProxima
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun InicioScreen(
    nombre: String = "",
    query: String,
    pacientes: List<Paciente>,
    onQueryChange: (String) -> Unit,
    irAgregarPaciente: () -> Unit = {},
    irDetallesPaciente: (String) -> Unit = {},
    irAgendarCita: () -> Unit,
    irAgenda: () -> Unit,
    irCatalogo: () -> Unit = {},
    irDetalleCita: (String) -> Unit = {},
    irPerfil: () -> Unit = {},
    resumenCita: ResumenProxima = ResumenProxima(mensaje = "No hay próximas citas.")
) {
    BoxWithConstraints(
        Modifier.fillMaxSize().background(FondoBlanco).navigationBarsPadding().imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val apilar = maxWidth < 320.dp || LocalDensity.current.fontScale >= 1.4f
        LazyColumn(
            Modifier.widthIn(max = 720.dp).fillMaxSize().testTag("lista_inicio"),
            contentPadding = PaddingValues(bottom = 20.dp)
        ) {
            item { EncabezadoInicio(nombre, apilar, irAgendarCita, irCatalogo, irAgregarPaciente, irPerfil) }
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 12.dp, bottom = 8.dp)) {
                    Row(Modifier.fillMaxWidth().testTag("fila_proxima_cita"), verticalAlignment = Alignment.CenterVertically) {
                        TituloSeccion("Próxima cita", Modifier.weight(1f))
                        OutlinedButton(
                            onClick = irAgenda,
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, AzulPrincipal),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = FondoBlanco, contentColor = AzulPrincipal
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(painterResource(R.drawable.ic_agenda), null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Ver agenda", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.testTag("tarjeta_proxima_cita")) {
                        CardProximaCita(resumenCita, apilar, irDetalleCita)
                    }
                }
            }
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(R.drawable.ic_historial_carpeta), null, tint = AzulOscuro)
                        Spacer(Modifier.width(8.dp))
                        TituloSeccion("Historial médico")
                    }
                    Spacer(Modifier.height(10.dp))
                    TextField(
                        value = query, onValueChange = onQueryChange,
                        placeholder = { Text("Buscar nombre", color = AzulOscuro) },
                        trailingIcon = { Icon(Icons.Outlined.Search, "Buscar", tint = AzulPrincipal) },
                        singleLine = true, shape = RoundedCornerShape(16.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = FondoBusquedaInicio, unfocusedContainerColor = FondoBusquedaInicio,
                            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                            cursorColor = AzulPrincipal, focusedTextColor = AzulPrincipal, unfocusedTextColor = AzulPrincipal
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            if (pacientes.isEmpty()) {
                item {
                    Text(
                        if (query.isBlank()) "Aún no hay pacientes registrados." else "No se encontraron coincidencias.",
                        color = AzulOscuro, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                }
            }
            items(pacientes, key = { it.id }) { paciente ->
                FilaPaciente(paciente, apilar) { irDetallesPaciente(paciente.id) }
            }
        }
    }
}

@Composable
private fun TituloSeccion(texto: String, modifier: Modifier = Modifier) {
    Text(texto, modifier.semantics { heading() }, color = AzulPrincipal,
        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
}

@Composable
private fun EncabezadoInicio(
    nombre: String, apilar: Boolean, irAgendarCita: () -> Unit, irRecetar: () -> Unit,
    irAgregarPaciente: () -> Unit, irPerfil: () -> Unit
) {
    Column(
        Modifier.fillMaxWidth().testTag("encabezado_medico")
            .background(AzulPrincipal, RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp))
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val nombreMedico = nombre.trim().replace(Regex("^(?:(?:Dr|Dra)\\.?(?:\\s+|$))+", RegexOption.IGNORE_CASE), "").trim()
            Text("Dr. $nombreMedico".trimEnd(), Modifier.weight(1f), color = FondoBlanco,
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            IconButton(onClick = irPerfil, modifier = Modifier.size(48.dp).background(FondoBlanco, CircleShape)) {
                Icon(Icons.Outlined.Person, "Perfil del médico", Modifier.size(30.dp), tint = AzulPrincipal)
            }
        }
        Spacer(Modifier.height(20.dp))
        if (apilar) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                AccesoRapido("Agendar cita", R.drawable.ic_agenda, irAgendarCita, horizontal = true)
                AccesoRapido("Recetar", R.drawable.ic_recetar, irRecetar, horizontal = true)
                AccesoRapido("Agregar\npaciente", R.drawable.ic_agregar_paciente, irAgregarPaciente, horizontal = true)
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                AccesoRapido("Agendar cita", R.drawable.ic_agenda, irAgendarCita, Modifier.weight(1f))
                AccesoRapido("Recetar", R.drawable.ic_recetar, irRecetar, Modifier.weight(1f))
                AccesoRapido("Agregar\npaciente", R.drawable.ic_agregar_paciente, irAgregarPaciente, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AccesoRapido(
    texto: String, @DrawableRes icono: Int, onClick: () -> Unit, modifier: Modifier = Modifier,
    horizontal: Boolean = false
) {
    val accion = modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick)
    val imagen: @Composable () -> Unit = {
        Box(
            Modifier.size(if (horizontal) 48.dp else 58.dp).background(FondoBusquedaInicio, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(icono), null, Modifier.size(32.dp), tint = AzulPrincipal)
        }
    }
    if (horizontal) {
        Row(accion.fillMaxWidth().heightIn(min = 56.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            imagen()
            Text(texto, color = FondoBlanco, style = MaterialTheme.typography.bodyMedium)
        }
    } else {
        Column(accion, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            imagen()
            Text(texto, Modifier.heightIn(min = 44.dp), color = FondoBlanco,
                style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun CardProximaCita(resumen: ResumenProxima, apilar: Boolean, irDetalleCita: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().background(AzulClaro, RoundedCornerShape(20.dp)).padding(16.dp)) {
        val cita = resumen.cita
        if (cita == null) {
            Text(resumen.mensaje, color = AzulOscuro)
            return@Column
        }
        val paciente: @Composable () -> Unit = {
            Text(cita.paciente, color = AzulPrincipal, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(cita.motivo, color = AzulOscuro, style = MaterialTheme.typography.bodyMedium)
        }
        val horario: @Composable () -> Unit = {
            Text(horaCorta(cita.hora), color = AzulPrincipal, style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold)
            Text(fechaCorta(cita.fecha), color = AzulOscuro, style = MaterialTheme.typography.bodyMedium)
        }
        if (apilar) {
            paciente()
            Spacer(Modifier.height(8.dp))
            horario()
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) { paciente() }
                VerticalDivider(Modifier.height(38.dp), color = AzulPildora)
                Column(horizontalAlignment = Alignment.End) { horario() }
            }
        }
        Button(
            onClick = { irDetalleCita(cita.citaId) }, modifier = Modifier.align(Alignment.End),
            colors = ButtonDefaults.buttonColors(containerColor = AzulPrincipal, contentColor = FondoBlanco),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Text("Ver detalles")
            Spacer(Modifier.width(4.dp))
            Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, Modifier.size(16.dp))
        }
    }
}

@Composable
private fun FilaPaciente(paciente: Paciente, apilar: Boolean, abrir: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp)
            .background(AzulClaro.copy(alpha = 0.6f), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val iniciales = listOf(paciente.nombre, paciente.apellidoPaterno)
                .mapNotNull { it.trim().firstOrNull()?.uppercaseChar() }.joinToString("")
            Box(
                Modifier.background(AzulClaro, RoundedCornerShape(12.dp)).sizeIn(minWidth = 40.dp, minHeight = 38.dp)
                    .clearAndSetSemantics {}, contentAlignment = Alignment.Center
            ) {
                Text(iniciales, color = AzulPrincipal, fontWeight = FontWeight.Bold)
            }
            VerticalDivider(Modifier.height(30.dp), color = AzulPildora)
            Column(Modifier.weight(1f)) {
                Text(nombrePaciente(paciente), color = AzulPrincipal, style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold)
                Text("${calcularEdad(paciente.fechaNacimiento)} años", color = AzulOscuro,
                    style = MaterialTheme.typography.bodyMedium)
            }
            if (!apilar) BotonHistorial(abrir)
        }
        if (apilar) BotonHistorial(abrir, Modifier.align(Alignment.End))
    }
}

@Composable
private fun BotonHistorial(abrir: () -> Unit, modifier: Modifier = Modifier) {
    FilledTonalButton(
        onClick = abrir, modifier = modifier,
        colors = ButtonDefaults.filledTonalButtonColors(containerColor = AzulClaro, contentColor = AzulPrincipal),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp)
    ) { Text("Más detalles", style = MaterialTheme.typography.labelLarge) }
}

/** "08:30" → "8:30" */
private fun horaCorta(hora: String): String = runCatching {
    LocalTime.parse(hora).format(DateTimeFormatter.ofPattern("H:mm"))
}.getOrDefault(hora)

/** "2026-12-24" → "24 dic 2026" */
private fun fechaCorta(fecha: String): String = runCatching {
    LocalDate.parse(fecha)
        .format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("es")))
        .replace(".", "")
}.getOrDefault(fecha)

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun InicioScreenPreview() {
    MaterialTheme {
        InicioScreen(query = "", pacientes = emptyList(), onQueryChange = {}, irAgendarCita = {}, irAgenda = {})
    }
}
