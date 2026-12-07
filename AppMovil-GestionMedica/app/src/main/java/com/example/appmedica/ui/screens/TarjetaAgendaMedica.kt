package com.example.appmedica.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.ui.unit.dp
import com.example.appmedica.R
import com.example.appmedica.model.*
import com.example.appmedica.ui.theme.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun TarjetaAgendaMedica(cita: Cita, paciente: Paciente?, abrir: () -> Unit) {
    Card(onClick = abrir, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AzulClaro)) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(14.dp)) {
            val apilar = maxWidth < 250.dp || LocalDensity.current.fontScale >= 1.4f
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(paciente?.let { nombrePaciente(it) } ?: "Paciente", Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = AzulPrincipal)
                    if (!apilar) {
                        VerticalDivider(Modifier.height(32.dp), color = AzulPildora)
                        Text(cita.hora, style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold, color = AzulPrincipal)
                    }
                }
                if (apilar) Text(cita.hora, style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold, color = AzulPrincipal)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_agenda), null, Modifier.size(18.dp), tint = AzulOscuro)
                    val fecha = runCatching { LocalDate.parse(cita.fecha)
                        .format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("es")))
                        .replace(".", "") }.getOrDefault(cita.fecha)
                    Text(fecha, color = AzulOscuro)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                    Icon(painterResource(R.drawable.ic_perfil_matricula), null, Modifier.size(18.dp), tint = AzulOscuro)
                    Text(cita.motivo, color = AzulOscuro)
                }
                if (apilar) {
                    EtiquetaEstado(cita.estado)
                    TextButton(onClick = abrir, modifier = Modifier.align(Alignment.End)) { AccionVerCita() }
                } else {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        EtiquetaEstado(cita.estado)
                        TextButton(onClick = abrir) { AccionVerCita() }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccionVerCita() {
    Text("Ver cita", color = AzulPrincipal, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.width(6.dp))
    Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, Modifier.size(18.dp), tint = AzulPrincipal)
}

@Composable
private fun EtiquetaEstado(estado: EstadoCita) {
    val (fondo, texto) = when (estado) {
        EstadoCita.PENDIENTE -> Color(0xFFFFE5C2) to Color(0xFF974500)
        EstadoCita.ACEPTADA -> Color(0xFFC8F0DB) to Color(0xFF146B38)
        EstadoCita.RECHAZADA -> Color(0xFFFFD8D8) to RojoEliminar
    }
    Surface(shape = RoundedCornerShape(50), color = fondo, contentColor = texto) {
        Text(estado.etiqueta, Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
    }
}
