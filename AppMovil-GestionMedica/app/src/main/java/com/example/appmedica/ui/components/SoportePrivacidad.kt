package com.example.appmedica.ui.components

import android.content.ActivityNotFoundException
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.appmedica.ui.theme.*
import com.example.appmedica.R

object EnlacesSoporte {
    const val PRIVACIDAD = "https://sites.google.com/view/appmedica-soporte/pol%C3%ADtica-de-privacidad"
    const val ELIMINAR_CUENTA = "https://sites.google.com/view/appmedica-soporte/eliminar-cuenta"
}

@Composable
fun SoportePrivacidad() {
    val navegador = LocalUriHandler.current
    var error by remember { mutableStateOf(false) }
    val abrir: (String) -> Unit = { url ->
        error = false
        try { navegador.openUri(url) }
        catch (_: ActivityNotFoundException) { error = true }
        catch (_: IllegalArgumentException) { error = true }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Soporte y privacidad", modifier = Modifier.semantics { heading() }, color = AzulPrincipal,
            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        OutlinedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.outlinedCardColors(containerColor = FondoBlanco),
            border = BorderStroke(1.dp, FondoBusquedaInicio)) {
            EnlaceSoporte("Política de privacidad", "Conoce cómo protegemos tus datos.", Icons.Outlined.Info) {
                abrir(EnlacesSoporte.PRIVACIDAD)
            }
            HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = FondoBusquedaInicio)
            EnlaceSoporte("Solicitar eliminación de cuenta", "Envía una solicitud al equipo.", Icons.Outlined.Delete) {
                abrir(EnlacesSoporte.ELIMINAR_CUENTA)
            }
        }
        if (error) Text("No se pudo abrir el enlace. Comprueba que tengas un navegador instalado.",
            color = TextoError, style = MaterialTheme.typography.bodySmall)
        Text(stringResource(R.string.aviso_demo), color = AzulOscuro, style = MaterialTheme.typography.bodySmall)
        Text(stringResource(R.string.aviso_salud), color = AzulOscuro, style = MaterialTheme.typography.bodySmall)
        Text(stringResource(R.string.aviso_recordatorios), color = AzulOscuro, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun PrivacidadAntesDeIngresar() {
    val navegador = LocalUriHandler.current
    var error by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.aviso_demo), color = AzulOscuro, style = MaterialTheme.typography.bodySmall)
        TextButton(onClick = {
            error = false
            try { navegador.openUri(EnlacesSoporte.PRIVACIDAD) }
            catch (_: ActivityNotFoundException) { error = true }
            catch (_: IllegalArgumentException) { error = true }
        }, colors = ButtonDefaults.textButtonColors(contentColor = AzulOscuro)) {
            Text("Política de privacidad")
        }
        if (error) Text("No se pudo abrir el enlace. Comprueba que tengas un navegador instalado.",
            color = TextoError, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun EnlaceSoporte(titulo: String, detalle: String, icono: ImageVector, abrir: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClickLabel = "Abrir en el navegador", onClick = abrir)
        .heightIn(min = 64.dp).padding(14.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(color = AzulClaro, shape = RoundedCornerShape(10.dp)) {
            Icon(icono, contentDescription = null, tint = AzulOscuro, modifier = Modifier.padding(9.dp).size(20.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(titulo, color = AzulPrincipal, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(detalle, color = AzulOscuro, style = MaterialTheme.typography.bodySmall)
        }
        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = AzulOscuro,
            modifier = Modifier.size(18.dp))
    }
}
