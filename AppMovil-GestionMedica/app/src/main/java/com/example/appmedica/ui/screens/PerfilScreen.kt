package com.example.appmedica.ui.screens

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.appmedica.R
import com.example.appmedica.model.Paciente
import com.example.appmedica.model.PerfilUsuario
import com.example.appmedica.model.RolUsuario
import com.example.appmedica.model.calcularEdad
import com.example.appmedica.ui.theme.AzulOscuro
import com.example.appmedica.ui.theme.FondoBlanco

@Composable
fun PerfilScreen(
    perfil: PerfilUsuario,
    paciente: Paciente?,
    cerrarSesion: () -> Unit,
    volver: () -> Unit
) {
    if (perfil.rol == RolUsuario.MEDICO) {
        PerfilMedicoScreen(perfil = perfil, cerrarSesion = cerrarSesion, volver = volver)
        return
    }

    val nombreMostrado = paciente?.let { nombrePaciente(it, incluirMaterno = true) }
        ?.takeIf { it.isNotBlank() && it != "Paciente" }
        ?: perfil.nombre

    ContenedorPerfil(
        volver = volver,
        iconoEncabezado = {
            Icon(Icons.Outlined.Person, null, Modifier.size(32.dp), tint = FondoBlanco)
        },
        cerrarSesion = cerrarSesion
    ) {
        PresentacionPerfil(
            nombre = nombreMostrado,
            correo = perfil.correo,
            etiquetaRol = "Paciente",
            iconoAvatar = {
                Icon(Icons.Outlined.Person, null, Modifier.size(52.dp), tint = AzulOscuro)
            }
        )
        TarjetaInformacionPerfil {
            FilaInformacionPerfil(R.drawable.ic_login_correo, "Correo electrónico", perfil.correo, primera = true)
            if (paciente != null) {
                FilaInformacionPerfil(R.drawable.ic_perfil_matricula, "CI", paciente.ci)
                FilaInformacionPerfil(R.drawable.ic_perfil_telefono, "Celular", paciente.celular)
                FilaInformacionPerfil(R.drawable.ic_agenda, "Fecha de nacimiento", paciente.fechaNacimiento.toString())
                FilaInformacionPerfil(R.drawable.ic_perfil_pulso, "Edad", "${calcularEdad(paciente.fechaNacimiento)} años")
            }
        }
    }
}
