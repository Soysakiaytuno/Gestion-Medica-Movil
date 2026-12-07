package com.example.appmedica.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.appmedica.model.FormularioDiagnostico
import com.example.appmedica.ui.components.BotonVolver
import com.example.appmedica.ui.theme.*
import com.example.appmedica.viewmodel.RegistroDiagnosticoEstado

@Composable
fun RegistrarDiagnosticoDialog(
    estado: RegistroDiagnosticoEstado,
    onCambiar: ((FormularioDiagnostico) -> FormularioDiagnostico) -> Unit,
    onGuardar: () -> Unit,
    onCerrar: () -> Unit
) {
    val focus = LocalFocusManager.current
    Dialog(
        onDismissRequest = onCerrar,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(color = AzulPrincipal, modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding(),
                containerColor = FondoBlanco,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    Row(
                        modifier = Modifier.fillMaxWidth().background(AzulPrincipal)
                            .padding(horizontal = 20.dp, vertical = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        BotonVolver(onClick = onCerrar)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(if (estado.editando) "Editar diagnóstico" else "Registrar diagnóstico", color = FondoBlanco,
                                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(if (estado.editando) "Actualizar atención médica" else "Nueva atención médica", color = AzulPildora,
                                style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                },
                bottomBar = {
                    Surface(color = FondoBlanco, shadowElevation = 8.dp) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { focus.clearFocus(); onGuardar() },
                                enabled = !estado.guardando,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AzulOscuro,
                                    contentColor = FondoBlanco, disabledContainerColor = AzulPildora,
                                    disabledContentColor = AzulPrincipal)
                            ) {
                                if (estado.guardando) {
                                    CircularProgressIndicator(Modifier.size(18.dp), color = AzulPrincipal, strokeWidth = 2.dp)
                                    Spacer(Modifier.width(10.dp))
                                }
                                Text(if (estado.guardando) "Guardando…" else if (estado.editando) "Guardar cambios" else "Guardar diagnóstico",
                                    fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = { focus.clearFocus(); onCerrar() }, enabled = !estado.guardando,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, AzulPildora),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = AzulOscuro)
                            ) { Text("Cancelar", fontWeight = FontWeight.Medium) }
                        }
                    }
                }
            ) { padding ->
                Column(
                    modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)
                        .verticalScroll(rememberScrollState()).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(22.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = AzulClaro, shape = RoundedCornerShape(14.dp), modifier = Modifier.size(48.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Edit, contentDescription = null, tint = AzulOscuro)
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Datos de la atención", color = AzulPrincipal,
                                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(if (estado.editando) "Revisa y corrige los datos de esta atención."
                                else "Completa los tres campos para agregar esta visita al historial.",
                                color = AzulMedio, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    CampoDiagnostico(
                        etiqueta = "Fecha de atención (AAAA-MM-DD)", valor = estado.formulario.fecha,
                        placeholder = "Ej. 2026-12-07", ayuda = "Fecha en la que se atendió al paciente.",
                        error = estado.errores.fecha, habilitado = !estado.guardando,
                        onCambiar = { valor -> onCambiar { it.copy(fecha = valor) } }
                    )
                    CampoDiagnostico(
                        etiqueta = "Título del diagnóstico", valor = estado.formulario.titulo,
                        placeholder = "Ej. Control médico general", ayuda = "Un título breve para identificar esta atención.",
                        error = estado.errores.titulo, habilitado = !estado.guardando,
                        onCambiar = { valor -> onCambiar { it.copy(titulo = valor) } }
                    )
                    CampoDiagnostico(
                        etiqueta = "Descripción de la atención", valor = estado.formulario.descripcion,
                        placeholder = "Describe los hallazgos, la evaluación y las indicaciones de esta visita…",
                        ayuda = "Incluye los detalles relevantes de la consulta.",
                        error = estado.errores.descripcion, habilitado = !estado.guardando, multilinea = true,
                        onCambiar = { valor -> onCambiar { it.copy(descripcion = valor) } }
                    )
                    if (estado.mensajeError.isNotBlank()) {
                        Surface(color = TextoError.copy(alpha = .06f), shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()) {
                            Text(estado.mensajeError, modifier = Modifier.padding(16.dp),
                                color = TextoError, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CampoDiagnostico(
    etiqueta: String,
    valor: String,
    placeholder: String,
    ayuda: String,
    error: String?,
    habilitado: Boolean,
    multilinea: Boolean = false,
    onCambiar: (String) -> Unit
) {
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value = valor, onValueChange = onCambiar,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(etiqueta) },
        placeholder = { Text(placeholder) },
        supportingText = { Text(error ?: ayuda) },
        enabled = habilitado, isError = error != null,
        singleLine = !multilinea, minLines = if (multilinea) 6 else 1, maxLines = if (multilinea) 10 else 1,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(imeAction = if (multilinea) ImeAction.Default else ImeAction.Next),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = AzulClaro.copy(alpha = .35f),
            unfocusedContainerColor = AzulClaro.copy(alpha = .2f),
            disabledContainerColor = AzulClaro.copy(alpha = .2f),
            focusedBorderColor = AzulOscuro, unfocusedBorderColor = AzulPildora,
            focusedLabelColor = AzulOscuro, unfocusedLabelColor = AzulOscuro,
            focusedTextColor = TextoOscuro, unfocusedTextColor = TextoOscuro,
            focusedPlaceholderColor = AzulMedio, unfocusedPlaceholderColor = AzulMedio,
            focusedSupportingTextColor = AzulMedio, unfocusedSupportingTextColor = AzulMedio,
            cursorColor = AzulPrincipal, errorBorderColor = TextoError,
            errorLabelColor = TextoError, errorSupportingTextColor = TextoError,
            errorTextColor = TextoOscuro, errorContainerColor = AzulClaro.copy(alpha = .2f)
        )
    )
}
