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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.annotation.DrawableRes
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.appmedica.R
import com.example.appmedica.model.PerfilUsuario
import com.example.appmedica.ui.components.SoportePrivacidad
import com.example.appmedica.ui.components.BotonVolver
import com.example.appmedica.ui.theme.*

@Composable
internal fun PerfilMedicoScreen(perfil: PerfilUsuario, cerrarSesion: () -> Unit, volver: () -> Unit) {
    ContenedorPerfil(
        volver = volver,
        iconoEncabezado = {
            Icon(painterResource(R.drawable.ic_perfil_medico), null, Modifier.size(32.dp), tint = FondoBlanco)
        },
        cerrarSesion = cerrarSesion
    ) {
        PresentacionPerfil(
            nombre = perfil.nombre,
            correo = perfil.correo,
            etiquetaRol = "Médico",
            iconoAvatar = {
                Icon(painterResource(R.drawable.ic_perfil_medico), null, Modifier.size(52.dp), tint = AzulOscuro)
            }
        )
        InformacionMedico(perfil.correo)
    }
}

@Composable
internal fun ContenedorPerfil(
    volver: () -> Unit,
    iconoEncabezado: @Composable () -> Unit,
    cerrarSesion: () -> Unit,
    contenido: @Composable ColumnScope.() -> Unit
) {
    Column(
        Modifier.fillMaxSize().background(FondoBlanco).navigationBarsPadding()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        EncabezadoPerfil(volver, iconoEncabezado)
        Column(
            Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            contenido()
            SoportePrivacidad()
            OutlinedButton(
                onClick = cerrarSesion,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, RojoEliminar),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = RojoEliminar)
            ) {
                Icon(painterResource(R.drawable.ic_perfil_salir), null, Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text("Cerrar sesión", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
internal fun EncabezadoPerfil(volver: () -> Unit, iconoRol: @Composable () -> Unit) {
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
        iconoRol()
    }
}

@Composable
internal fun PresentacionPerfil(
    nombre: String,
    correo: String,
    etiquetaRol: String,
    iconoAvatar: @Composable () -> Unit
) {
    val forma = RoundedCornerShape(20.dp)
    BoxWithConstraints(Modifier.fillMaxWidth().clip(forma).background(AzulClaro)) {
        val apilar = maxWidth < 280.dp || LocalDensity.current.fontScale >= 1.5f
        Icon(
            painterResource(R.drawable.perfil_ondas), null,
            Modifier.align(Alignment.BottomEnd).size(width = 168.dp, height = 110.dp),
            tint = AzulPildora
        )
        Icon(
            painterResource(R.drawable.ic_perfil_pulso), null,
            Modifier.align(Alignment.BottomEnd).padding(end = 8.dp).size(38.dp),
            tint = FondoBlanco.copy(alpha = 0.85f)
        )
        if (apilar) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AvatarPerfil(iconoAvatar)
                IdentidadPerfil(nombre, correo, etiquetaRol)
            }
        } else {
            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                AvatarPerfil(iconoAvatar)
                IdentidadPerfil(nombre, correo, etiquetaRol)
            }
        }
    }
}

@Composable
private fun AvatarPerfil(icono: @Composable () -> Unit) {
    Box(
        Modifier.size(76.dp).background(Brush.linearGradient(listOf(FondoBlanco, AzulPildora)), CircleShape)
            .border(BorderStroke(2.dp, FondoBlanco), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        icono()
    }
}

@Composable
private fun IdentidadPerfil(nombre: String, correo: String, etiquetaRol: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(nombre, color = AzulPrincipal, style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold)
        Text(correo, color = AzulOscuro, style = MaterialTheme.typography.bodyMedium)
        Text(etiquetaRol, Modifier.background(FondoBlanco.copy(alpha = 0.8f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 4.dp),
            color = AzulOscuro, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun TarjetaInformacionPerfil(contenido: @Composable ColumnScope.() -> Unit) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = FondoBlanco),
        border = BorderStroke(1.dp, FondoBusquedaInicio)
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 4.dp), content = contenido)
    }
}

@Composable
private fun InformacionMedico(correo: String) {
    TarjetaInformacionPerfil {
        FilaInformacionPerfil(R.drawable.ic_login_correo, "Correo electrónico", correo, primera = true)
        // El perfil autenticado todavía no proporciona estos datos profesionales.
        FilaInformacionPerfil(R.drawable.ic_perfil_telefono, "Teléfono")
        FilaInformacionPerfil(R.drawable.ic_perfil_especialidad, "Especialidad")
        FilaInformacionPerfil(R.drawable.ic_perfil_matricula, "Matrícula")
        FilaInformacionPerfil(R.drawable.ic_perfil_consultorio, "Consultorio")
    }
}

@Composable
internal fun FilaInformacionPerfil(
    @DrawableRes icono: Int,
    etiqueta: String,
    valor: String? = null,
    primera: Boolean = false
) {
    if (!primera) {
        HorizontalDivider(Modifier.padding(start = 50.dp), color = FondoBusquedaInicio)
    }
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(38.dp).background(AzulClaro, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(icono), null, Modifier.size(22.dp), tint = AzulOscuro)
        }
        Column {
            Text(etiqueta, color = AzulPrincipal, style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold)
            Text(valor ?: "Sin información", color = AzulOscuro, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
