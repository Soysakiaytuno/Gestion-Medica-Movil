package com.example.appmedica.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.appmedica.R
import com.example.appmedica.model.PerfilUsuario
import com.example.appmedica.ui.components.BotonVolver
import com.example.appmedica.ui.theme.*

@Composable
internal fun PerfilMedicoScreen(perfil: PerfilUsuario, cerrarSesion: () -> Unit, volver: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(FondoBlanco).navigationBarsPadding()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        EncabezadoPerfilMedico(volver)
        Column(
            Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            PresentacionMedico(perfil)
            OutlinedButton(onClick = cerrarSesion, modifier = Modifier.fillMaxWidth()) {
                Text("Cerrar sesión", color = RojoEliminar)
            }
        }
    }
}

@Composable
private fun EncabezadoPerfilMedico(volver: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(AzulPrincipal).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BotonVolver(volver)
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_perfil_pulso), null, Modifier.size(22.dp), tint = FondoBlanco)
                Spacer(Modifier.width(6.dp))
                Text("Gestión Médica", style = MaterialTheme.typography.titleSmall, color = FondoBlanco)
            }
            Text("Mi perfil", Modifier.semantics { heading() }, color = FondoBlanco,
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        Icon(painterResource(R.drawable.ic_perfil_medico), null, Modifier.size(32.dp), tint = FondoBlanco)
    }
}

@Composable
private fun PresentacionMedico(perfil: PerfilUsuario) {
    val forma = RoundedCornerShape(20.dp)
    Box(Modifier.fillMaxWidth().clip(forma).background(AzulClaro)) {
        Icon(
            painterResource(R.drawable.ic_perfil_pulso), null,
            Modifier.align(Alignment.BottomEnd).offset(x = 6.dp, y = 14.dp).size(88.dp),
            tint = AzulPildora.copy(alpha = 0.35f)
        )
        Row(
            Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(76.dp).background(
                    Brush.linearGradient(listOf(FondoBlanco, AzulPildora)), CircleShape
                ).border(BorderStroke(2.dp, FondoBlanco), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(R.drawable.ic_perfil_medico), null, Modifier.size(52.dp), tint = AzulOscuro)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(perfil.nombre, color = AzulPrincipal, style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold)
                Text(perfil.correo, color = AzulOscuro, style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Médico",
                    Modifier.background(FondoBlanco.copy(alpha = 0.8f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    color = AzulOscuro, style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
