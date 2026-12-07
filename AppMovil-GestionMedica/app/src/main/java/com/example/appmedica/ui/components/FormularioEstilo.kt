package com.example.appmedica.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.appmedica.ui.theme.AzulPrincipal
import com.example.appmedica.ui.theme.FondoBlanco
import com.example.appmedica.ui.theme.TextoError
import com.example.appmedica.ui.theme.TextoOscuro

val FormaCampoFormulario = RoundedCornerShape(12.dp)

fun esquemaColorFormularioUnificado(): ColorScheme = lightColorScheme(
    primary = AzulPrincipal,
    onPrimary = FondoBlanco,
    primaryContainer = AzulPrincipal.copy(alpha = 0.08f),
    onPrimaryContainer = AzulPrincipal,
    secondary = AzulPrincipal,
    onSecondary = FondoBlanco,
    secondaryContainer = AzulPrincipal.copy(alpha = 0.12f),
    onSecondaryContainer = AzulPrincipal,
    tertiary = AzulPrincipal,
    onTertiary = FondoBlanco,
    background = FondoBlanco,
    onBackground = TextoOscuro,
    surface = FondoBlanco,
    onSurface = TextoOscuro,
    surfaceVariant = FondoBlanco,
    onSurfaceVariant = AzulPrincipal,
    outline = AzulPrincipal.copy(alpha = 0.45f),
    outlineVariant = AzulPrincipal.copy(alpha = 0.25f),
    error = TextoError,
    onError = FondoBlanco
)

@Composable
fun coloresCampoFormulario(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AzulPrincipal,
    unfocusedBorderColor = AzulPrincipal.copy(alpha = 0.45f),
    disabledBorderColor = AzulPrincipal.copy(alpha = 0.25f),
    focusedContainerColor = AzulPrincipal.copy(alpha = 0.06f),
    unfocusedContainerColor = FondoBlanco,
    disabledContainerColor = FondoBlanco,
    focusedLabelColor = AzulPrincipal,
    unfocusedLabelColor = AzulPrincipal,
    disabledLabelColor = AzulPrincipal.copy(alpha = 0.5f),
    focusedTextColor = TextoOscuro,
    unfocusedTextColor = TextoOscuro,
    disabledTextColor = TextoOscuro.copy(alpha = 0.6f),
    focusedTrailingIconColor = AzulPrincipal,
    unfocusedTrailingIconColor = AzulPrincipal,
    disabledTrailingIconColor = AzulPrincipal.copy(alpha = 0.4f),
    focusedPlaceholderColor = AzulPrincipal.copy(alpha = 0.6f),
    unfocusedPlaceholderColor = AzulPrincipal.copy(alpha = 0.6f),
    cursorColor = AzulPrincipal,
    selectionColors = TextSelectionColors(
        handleColor = AzulPrincipal,
        backgroundColor = AzulPrincipal.copy(alpha = 0.2f)
    ),
    errorBorderColor = TextoError,
    errorLabelColor = TextoError,
    errorSupportingTextColor = TextoError,
    errorCursorColor = TextoError
)
