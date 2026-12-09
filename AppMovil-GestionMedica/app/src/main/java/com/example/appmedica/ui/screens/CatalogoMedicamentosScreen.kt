package com.example.appmedica.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.appmedica.ui.components.BotonVolver
import com.example.appmedica.ui.theme.AzulClaro
import com.example.appmedica.ui.theme.AzulOscuro
import com.example.appmedica.ui.theme.AzulPrincipal
import com.example.appmedica.ui.theme.FondoBlanco
import com.example.appmedica.ui.theme.TextoError
import com.example.appmedica.viewmodel.CatalogoMedicamentosEstado

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogoMedicamentosScreen(
    estado: CatalogoMedicamentosEstado,
    reintentar: () -> Unit,
    volver: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Consulta de medicamentos") },
                navigationIcon = { BotonVolver(onClick = volver, modifier = Modifier.padding(start = 8.dp)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AzulPrincipal,
                    titleContentColor = FondoBlanco
                )
            )
        },
        containerColor = FondoBlanco
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    "Fuente: openFDA, directorio público de medicamentos de Estados Unidos.",
                    color = AzulPrincipal
                )
                Text("Información de consulta. No sustituye la indicación de un profesional de salud.",
                    color = AzulOscuro, style = MaterialTheme.typography.bodySmall)
            }
            when (estado) {
                CatalogoMedicamentosEstado.Loading -> item {
                    CircularProgressIndicator(color = AzulOscuro)
                    Text("Cargando medicamentos…", color = AzulPrincipal)
                }
                is CatalogoMedicamentosEstado.Error -> item {
                    Text(estado.mensaje, color = TextoError)
                    Button(
                        onClick = reintentar,
                        colors = ButtonDefaults.buttonColors(containerColor = AzulOscuro, contentColor = FondoBlanco)
                    ) {
                        Text("Reintentar")
                    }
                }
                is CatalogoMedicamentosEstado.Success -> {
                    if (estado.medicamentos.isEmpty()) {
                        item { Text("No hay medicamentos disponibles para mostrar.", color = AzulPrincipal) }
                    }
                    items(estado.medicamentos) { medicamento ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = AzulClaro, contentColor = AzulPrincipal)
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(medicamento.nombreComercial, style = MaterialTheme.typography.titleMedium)
                                medicamento.nombreGenerico?.let { Text(it) }
                                Text("NDC: ${medicamento.codigoNdc}")
                            }
                        }
                    }
                }
            }
        }
    }
}
