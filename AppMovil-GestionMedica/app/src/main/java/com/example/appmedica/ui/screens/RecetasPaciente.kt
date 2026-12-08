package com.example.appmedica.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.appmedica.model.EstadoReceta
import com.example.appmedica.model.EtiquetaReceta
import com.example.appmedica.model.ItemReceta
import com.example.appmedica.model.Medicamento
import com.example.appmedica.model.Receta
import com.example.appmedica.model.TipoMedicamento
import com.example.appmedica.model.TomaDelDia
import com.example.appmedica.model.etiqueta
import com.example.appmedica.model.sePuedeEditar
import com.example.appmedica.model.sePuedeEliminar
import com.example.appmedica.model.sePuedeReactivar
import com.example.appmedica.model.sinDecimalesInutiles
import com.example.appmedica.ui.theme.*
import java.time.LocalDate

/** Cabecera de la sección de recetas dentro del historial. */
@Composable
fun EncabezadoRecetas(cantidad: Int, onNueva: (() -> Unit)?) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Recetas", color = AzulPrincipal,
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Tratamientos con recordatorio", color = AzulMedio,
                    style = MaterialTheme.typography.bodySmall)
            }
            Surface(color = AzulClaro, shape = RoundedCornerShape(12.dp)) {
                Text(cantidad.toString(), modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    color = AzulOscuro, style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold)
            }
        }
        if (onNueva != null) {
            Button(
                onClick = onNueva,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AzulOscuro, contentColor = FondoBlanco)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Nueva receta", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun SinRecetas() {
    Surface(color = FondoTarjetaDiagnostico.copy(alpha = .45f), shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Sin tratamientos activos", color = AzulPrincipal,
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Este paciente todavía no tiene medicamentos recetados.", color = AzulOscuro,
                style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun TarjetaReceta(
    receta: Receta,
    medicamentos: List<Medicamento>,
    tipos: List<TipoMedicamento>,
    onEditar: ((Receta) -> Unit)?,
    onCambiarEstado: ((Receta, EstadoReceta) -> Unit)?,
    onEliminar: ((Receta) -> Unit)?
) {
    val hoy = LocalDate.now().toString()
    val etiqueta = receta.etiqueta(hoy)
    Surface(color = FondoTarjetaDiagnostico, shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().testTag("tarjeta_receta")) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(receta.fecha, Modifier.weight(1f), color = AzulPrincipal,
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                EtiquetaEstado(etiqueta)
            }
            receta.items.forEach { item ->
                LineaMedicamento(item, medicamentos, tipos)
            }
            if (receta.notas.isNotBlank()) {
                Text(receta.notas, color = AzulOscuro, style = MaterialTheme.typography.bodyMedium)
            }
            // Los botones siguen las mismas reglas que valida el servidor.
            val puedeEditar = receta.sePuedeEditar(hoy)
            val puedeEliminar = receta.sePuedeEliminar(hoy)
            if (onEditar != null || onCambiarEstado != null || onEliminar != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (onEditar != null && puedeEditar) {
                        TextButton(onClick = { onEditar(receta) }) { Text("Editar", color = AzulOscuro) }
                    }
                    if (onCambiarEstado != null) {
                        when (etiqueta) {
                            EtiquetaReceta.ACTIVA -> TextButton(
                                onClick = { onCambiarEstado(receta, EstadoReceta.SUSPENDIDA) }
                            ) { Text("Suspender", color = AzulOscuro) }
                            EtiquetaReceta.SUSPENDIDA -> if (receta.sePuedeReactivar(hoy)) {
                                TextButton(
                                    onClick = { onCambiarEstado(receta, EstadoReceta.ACTIVA) }
                                ) { Text("Reactivar", color = AzulOscuro) }
                            }
                            EtiquetaReceta.FINALIZADA -> Unit
                        }
                    }
                    if (onEliminar != null && puedeEliminar) {
                        TextButton(onClick = { onEliminar(receta) }) { Text("Eliminar", color = RojoEliminar) }
                    }
                }
            }
        }
    }
}

@Composable
private fun LineaMedicamento(item: ItemReceta, medicamentos: List<Medicamento>, tipos: List<TipoMedicamento>) {
    val medicamento = medicamentos.firstOrNull { it.id == item.medicamentoId }
    val tipo = tipos.firstOrNull { it.id == medicamento?.tipoId }
    val dosis = buildString {
        item.concentracion?.let {
            append(it.sinDecimalesInutiles()).append(" ").append(tipo?.unidadConcentracion.orEmpty()).append(" · ")
        }
        append(item.cantidad.sinDecimalesInutiles()).append(" ").append(tipo?.unidadCantidad.orEmpty())
    }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(medicamento?.nombre ?: "Medicamento no disponible", color = AzulPrincipal,
            style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
        Text(dosis, color = AzulOscuro, style = MaterialTheme.typography.bodySmall)
        Text("Todos los días a las ${item.horas.joinToString(", ")}",
            color = AzulMedio, style = MaterialTheme.typography.bodySmall)
        Text("Del ${item.fechaInicio} al ${item.fechaFin}",
            color = AzulMedio, style = MaterialTheme.typography.bodySmall)
        if (item.notas.isNotBlank()) {
            Text(item.notas, color = AzulMedio, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun EtiquetaEstado(etiqueta: EtiquetaReceta) {
    val (texto, fondo, tinta) = when (etiqueta) {
        EtiquetaReceta.ACTIVA -> Triple("Activa", AzulClaro, AzulOscuro)
        EtiquetaReceta.SUSPENDIDA -> Triple("Suspendida", AzulPildora, AzulPrincipal)
        EtiquetaReceta.FINALIZADA -> Triple("Finalizada", AvatarInicio, TextoOscuro)
    }
    Surface(color = fondo, shape = RoundedCornerShape(10.dp)) {
        Text(texto, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            color = tinta, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun ConfirmarEliminarReceta(receta: Receta, onConfirmar: () -> Unit, onCerrar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = FondoBlanco,
        title = { Text("Eliminar receta", color = AzulPrincipal, fontWeight = FontWeight.Bold) },
        text = {
            Text("Se eliminará la receta del ${receta.fecha} con sus ${receta.items.size} " +
                "medicamento(s) y sus horarios. Esta acción no se puede deshacer.",
                color = TextoOscuro)
        },
        confirmButton = {
            TextButton(onClick = onConfirmar) {
                Text("Eliminar", color = RojoEliminar, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar", color = AzulMedio) } }
    )
}

/** Barra de error de las acciones sobre recetas. */
@Composable
fun ErrorRecetas(mensaje: String) {
    if (mensaje.isBlank()) return
    Surface(color = TextoError.copy(alpha = .06f), shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()) {
        Text(mensaje, modifier = Modifier.padding(16.dp), color = TextoError,
            style = MaterialTheme.typography.bodyMedium)
    }
}


/**
 * Lo que el paciente ve al abrir la app después del recordatorio: qué le toca
 * hoy y a qué hora. La próxima toma va resaltada.
 */
@Composable
fun CardTomasDeHoy(tomas: List<TomaDelDia>, ahora: String, onVerToma: (String) -> Unit) {
    val proxima = tomas.firstOrNull { it.hora >= ahora }
    Surface(
        color = if (tomas.isEmpty()) FondoBlanco else FondoTarjetaDiagnostico,
        shape = RoundedCornerShape(20.dp),
        border = if (tomas.isEmpty()) BorderStroke(1.dp, AzulPildora) else null,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).testTag("tomas_de_hoy")
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (tomas.isEmpty()) {
                Text("No tienes medicamentos para hoy.", color = AzulOscuro,
                    style = MaterialTheme.typography.bodyMedium)
                return@Column
            }
            tomas.forEach { toma ->
                val esProxima = toma === proxima
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onVerToma(toma.itemRecetaId) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(toma.hora,
                        color = if (esProxima) AzulPrincipal else AzulMedio,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (esProxima) FontWeight.Bold else FontWeight.Normal)
                    Column(Modifier.weight(1f)) {
                        Text(toma.medicamento, color = AzulPrincipal,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (esProxima) FontWeight.SemiBold else FontWeight.Normal)
                        Text(toma.dosis, color = AzulOscuro, style = MaterialTheme.typography.bodySmall)
                    }
                    if (esProxima) {
                        Surface(color = AzulClaro, shape = RoundedCornerShape(8.dp)) {
                            Text("Siguiente", Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                color = AzulOscuro, style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
