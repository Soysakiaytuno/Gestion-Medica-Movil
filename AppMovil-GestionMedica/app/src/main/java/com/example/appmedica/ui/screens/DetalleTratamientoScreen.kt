package com.example.appmedica.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.appmedica.model.ItemReceta
import com.example.appmedica.model.Receta
import com.example.appmedica.model.TipoMedicamento
import com.example.appmedica.model.dosis
import com.example.appmedica.ui.components.BotonVolver
import com.example.appmedica.ui.theme.*

/** A dónde llega el paciente cuando toca el recordatorio. */
@Composable
fun DetalleTratamientoScreen(
    nombre: String,
    tipo: TipoMedicamento?,
    item: ItemReceta?,
    receta: Receta?,
    onVolver: () -> Unit
) {
    Scaffold(
        containerColor = FondoBlanco,
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth().background(FondoEncabezadoHistorial)
                    .statusBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                BotonVolver(onClick = onVolver)
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Tu tratamiento", color = FondoBlanco,
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Detalle del medicamento", color = AzulPildora,
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    ) { padding ->
        if (item == null) {
            Box(Modifier.fillMaxSize().padding(padding).padding(24.dp), contentAlignment = Alignment.Center) {
                Text("Este tratamiento ya no está disponible. Desliza hacia abajo en el inicio " +
                    "para actualizar tus datos.", color = AzulMedio,
                    style = MaterialTheme.typography.bodyLarge)
            }
            return@Scaffold
        }
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)
                .verticalScroll(rememberScrollState()).padding(20.dp)
                .testTag("detalle_tratamiento"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(color = FondoTarjetaDiagnostico, shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(nombre, color = AzulPrincipal,
                        style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(item.dosis(tipo), color = AzulOscuro,
                        style = MaterialTheme.typography.titleMedium)
                    tipo?.nombre?.let {
                        Text(it, color = AzulMedio, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            BloqueDetalle("Cuándo tomarlo") {
                Text("Todos los días", color = TextoOscuro, style = MaterialTheme.typography.bodyLarge)
                // Las horas como pastillas: se leen de un vistazo mejor que en lista.
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item.horas.forEach { hora ->
                        Surface(color = AzulClaro, shape = RoundedCornerShape(12.dp)) {
                            Text(hora, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                color = AzulOscuro, style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            BloqueDetalle("Duración") {
                Text("Del ${item.fechaInicio} al ${item.fechaFin}", color = TextoOscuro,
                    style = MaterialTheme.typography.bodyLarge)
            }
            if (item.notas.isNotBlank()) {
                BloqueDetalle("Indicaciones") {
                    Text(item.notas, color = TextoOscuro, style = MaterialTheme.typography.bodyLarge)
                }
            }
            if (receta != null && receta.notas.isNotBlank()) {
                BloqueDetalle("Indicaciones generales") {
                    Text(receta.notas, color = TextoOscuro, style = MaterialTheme.typography.bodyLarge)
                }
            }
            if (receta != null) {
                Text("Recetado el ${receta.fecha}", color = AzulMedio,
                    style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun BloqueDetalle(titulo: String, contenido: @Composable ColumnScope.() -> Unit) {
    Surface(color = FondoBlanco, shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, AzulPildora),
        modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(titulo, color = AzulOscuro, style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold)
            contenido()
        }
    }
}
