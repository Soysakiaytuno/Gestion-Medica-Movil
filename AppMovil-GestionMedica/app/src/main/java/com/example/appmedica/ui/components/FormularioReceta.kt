package com.example.appmedica.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.appmedica.ui.theme.*

/**
 * Mismo campo que usa el formulario de diagnóstico. Está aquí para que las
 * pantallas de receta no repitan la paleta; cuando se junten las ramas,
 * RegistrarDiagnosticoDialog puede pasar a usarlo y borrar su copia privada.
 */
@Composable
fun CampoFormulario(
    etiqueta: String,
    valor: String,
    placeholder: String,
    ayuda: String,
    error: String?,
    habilitado: Boolean,
    modifier: Modifier = Modifier,
    multilinea: Boolean = false,
    numerico: Boolean = false,
    soloLectura: Boolean = false,
    trailingIcon: @Composable (() -> Unit)? = null,
    onCambiar: (String) -> Unit
) {
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value = valor, onValueChange = onCambiar,
        modifier = modifier.fillMaxWidth(),
        label = { Text(etiqueta) },
        placeholder = { Text(placeholder) },
        supportingText = { Text(error ?: ayuda) },
        enabled = habilitado, isError = error != null, readOnly = soloLectura,
        trailingIcon = trailingIcon,
        singleLine = !multilinea, minLines = if (multilinea) 4 else 1, maxLines = if (multilinea) 8 else 1,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(
            keyboardType = if (numerico) KeyboardType.Decimal else KeyboardType.Text,
            imeAction = if (multilinea) ImeAction.Default else ImeAction.Next
        ),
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

/**
 * Armazón de cada paso: barra azul con título y subtítulo arriba, acciones
 * abajo. Es la misma forma del diálogo de diagnóstico.
 */
@Composable
fun PasoFormulario(
    titulo: String,
    subtitulo: String,
    icono: ImageVector,
    encabezado: String,
    descripcion: String,
    textoPrimario: String,
    primarioHabilitado: Boolean,
    ocupado: Boolean,
    mensajeError: String,
    onPrimario: () -> Unit,
    onVolver: () -> Unit,
    textoSecundario: String = "Cancelar",
    onSecundario: () -> Unit = onVolver,
    contenido: @Composable ColumnScope.() -> Unit
) {
    val focus = LocalFocusManager.current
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
                BotonVolver(onClick = onVolver)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(titulo, color = FondoBlanco,
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(subtitulo, color = AzulPildora, style = MaterialTheme.typography.bodyMedium)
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
                        onClick = { focus.clearFocus(); onPrimario() },
                        enabled = primarioHabilitado && !ocupado,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AzulOscuro,
                            contentColor = FondoBlanco, disabledContainerColor = AzulPildora,
                            disabledContentColor = AzulPrincipal)
                    ) {
                        if (ocupado) {
                            CircularProgressIndicator(Modifier.size(18.dp), color = AzulPrincipal, strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                        }
                        Text(if (ocupado) "Guardando…" else textoPrimario, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = { focus.clearFocus(); onSecundario() }, enabled = !ocupado,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, AzulPildora),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AzulOscuro)
                    ) { Text(textoSecundario, fontWeight = FontWeight.Medium) }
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
                        Icon(icono, contentDescription = null, tint = AzulOscuro)
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(encabezado, color = AzulPrincipal,
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(descripcion, color = AzulMedio, style = MaterialTheme.typography.bodyMedium)
                }
            }
            contenido()
            if (mensajeError.isNotBlank()) {
                Surface(color = TextoError.copy(alpha = .06f), shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()) {
                    Text(mensajeError, modifier = Modifier.padding(16.dp),
                        color = TextoError, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
