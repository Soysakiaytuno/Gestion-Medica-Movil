package com.example.appmedica.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.appmedica.R
import com.example.appmedica.ui.components.PrivacidadAntesDeIngresar
import com.example.appmedica.ui.theme.LoginBordeCampo
import com.example.appmedica.ui.theme.LoginBotonDeshabilitado
import com.example.appmedica.ui.theme.LoginCampoFondo
import com.example.appmedica.ui.theme.LoginErrorFondo
import com.example.appmedica.ui.theme.LoginErrorTexto
import com.example.appmedica.ui.theme.LoginFondo
import com.example.appmedica.ui.theme.LoginIndicacion
import com.example.appmedica.ui.theme.LoginFondoAviso
import com.example.appmedica.ui.theme.LoginOndaSecundaria
import com.example.appmedica.ui.theme.LoginPrimario
import com.example.appmedica.ui.theme.LoginTexto
import com.example.appmedica.ui.theme.LoginTextoSecundario
import com.example.appmedica.viewmodel.CrearCuentaEstado
import com.example.appmedica.viewmodel.CrearCuentaFormulario

@Composable
fun CrearCuentaScreen(
    estado: CrearCuentaEstado,
    onFormularioChange: ((CrearCuentaFormulario) -> CrearCuentaFormulario) -> Unit,
    onCrearCuenta: () -> Unit,
    onVolver: () -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize().background(LoginFondo)) {
        val compacto = maxHeight < 600.dp || WindowInsets.ime.getBottom(LocalDensity.current) > 0
        val margenHorizontal = if (maxWidth < 360.dp) 16.dp else 24.dp
        DecoracionLogin(Modifier.matchParentSize())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = margenHorizontal, vertical = if (compacto) 16.dp else 32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (estado.correoEnviado.isNotBlank()) {
                    ConfirmacionCorreo(
                        correo = estado.correoEnviado,
                        compacto = compacto,
                        onVolver = onVolver
                    )
                } else {
                    FormularioCuenta(
                        estado = estado,
                        compacto = compacto,
                        onFormularioChange = onFormularioChange,
                        onCrearCuenta = onCrearCuenta,
                        onVolver = onVolver
                    )
                    PrivacidadAntesDeIngresar()
                }
            }
        }
    }
}

@Composable
private fun FormularioCuenta(
    estado: CrearCuentaEstado,
    compacto: Boolean,
    onFormularioChange: ((CrearCuentaFormulario) -> CrearCuentaFormulario) -> Unit,
    onCrearCuenta: () -> Unit,
    onVolver: () -> Unit
) {
    val formulario = estado.formulario
    var contrasenaVisible by rememberSaveable { mutableStateOf(false) }

    val focusManager = LocalFocusManager.current
    val teclado = LocalSoftwareKeyboardController.current
    val registrando = estado.registrando
    val puedeCrearCuenta = !registrando && formulario.correo.isNotBlank() &&
        formulario.contrasena.isNotBlank() && formulario.confirmacion.isNotBlank()

    fun crearCuenta() {
        if (puedeCrearCuenta) {
            focusManager.clearFocus()
            teclado?.hide()
            onCrearCuenta()
        }
    }

    val etiquetaCorreo = stringResource(R.string.login_correo)
    // Mismos colores de campo que el login
    val coloresCampo = OutlinedTextFieldDefaults.colors(
        focusedTextColor = LoginTexto,
        unfocusedTextColor = LoginTexto,
        disabledTextColor = LoginTextoSecundario.copy(alpha = 0.6f),
        focusedContainerColor = LoginCampoFondo,
        unfocusedContainerColor = LoginCampoFondo,
        disabledContainerColor = LoginCampoFondo,
        focusedBorderColor = LoginPrimario,
        unfocusedBorderColor = LoginBordeCampo,
        disabledBorderColor = LoginBordeCampo.copy(alpha = 0.65f),
        focusedLeadingIconColor = LoginPrimario,
        unfocusedLeadingIconColor = LoginIndicacion,
        disabledLeadingIconColor = LoginIndicacion.copy(alpha = 0.6f),
        focusedTrailingIconColor = LoginPrimario,
        unfocusedTrailingIconColor = LoginIndicacion,
        disabledTrailingIconColor = LoginIndicacion.copy(alpha = 0.6f),
        focusedPlaceholderColor = LoginIndicacion,
        unfocusedPlaceholderColor = LoginIndicacion,
        disabledPlaceholderColor = LoginIndicacion.copy(alpha = 0.6f),
        cursorColor = LoginPrimario,
        selectionColors = TextSelectionColors(LoginPrimario, LoginPrimario.copy(alpha = 0.2f))
    )

    EncabezadoCuenta(
        titulo = stringResource(R.string.crear_cuenta_titulo),
        subtitulo = stringResource(R.string.crear_cuenta_subtitulo),
        compacto = compacto
    )

    Spacer(modifier = Modifier.height(if (compacto) 16.dp else 20.dp))

    // El correo es lo que une la cuenta con la ficha que registró el médico
    Text(
        text = stringResource(R.string.crear_cuenta_aviso),
        modifier = Modifier.fillMaxWidth()
            .background(LoginFondoAviso, RoundedCornerShape(12.dp))
            .padding(16.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = LoginPrimario
    )

    Spacer(modifier = Modifier.height(20.dp))

    Text(
        text = etiquetaCorreo,
        modifier = Modifier.fillMaxWidth(),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Medium,
        color = LoginTexto
    )
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedTextField(
        value = formulario.correo,
        onValueChange = { valor -> onFormularioChange { it.copy(correo = valor) } },
        placeholder = {
            Text(
                stringResource(R.string.login_correo_indicacion),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = {
            Icon(
                painter = painterResource(R.drawable.ic_login_correo),
                contentDescription = null
            )
        },
        singleLine = true,
        enabled = !registrando,
        shape = RoundedCornerShape(16.dp),
        colors = coloresCampo,
        textStyle = MaterialTheme.typography.bodyLarge,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next
        ),
        keyboardActions = KeyboardActions(
            onNext = { focusManager.moveFocus(FocusDirection.Next) }
        ),
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .semantics { contentDescription = etiquetaCorreo }
    )

    Spacer(modifier = Modifier.height(20.dp))

    CampoContrasena(
        etiqueta = stringResource(R.string.login_contrasena),
        indicacion = stringResource(R.string.crear_cuenta_contrasena_indicacion),
        valor = formulario.contrasena,
        onValorChange = { valor -> onFormularioChange { it.copy(contrasena = valor) } },
        visible = contrasenaVisible,
        onCambiarVisibilidad = { contrasenaVisible = !contrasenaVisible },
        habilitado = !registrando,
        colores = coloresCampo,
        imeAction = ImeAction.Next,
        onAccion = { focusManager.moveFocus(FocusDirection.Next) }
    )

    Spacer(modifier = Modifier.height(20.dp))

    CampoContrasena(
        etiqueta = stringResource(R.string.crear_cuenta_confirmacion),
        indicacion = stringResource(R.string.crear_cuenta_confirmacion_indicacion),
        valor = formulario.confirmacion,
        onValorChange = { valor -> onFormularioChange { it.copy(confirmacion = valor) } },
        visible = contrasenaVisible,
        onCambiarVisibilidad = { contrasenaVisible = !contrasenaVisible },
        habilitado = !registrando,
        colores = coloresCampo,
        imeAction = ImeAction.Done,
        onAccion = { crearCuenta() }
    )

    Spacer(modifier = Modifier.height(24.dp))

    if (estado.mensajeError.isNotBlank()) {
        Text(
            text = estado.mensajeError,
            modifier = Modifier.fillMaxWidth()
                .background(LoginErrorFondo, RoundedCornerShape(12.dp))
                .padding(16.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            color = LoginErrorTexto,
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(16.dp))
    }

    Button(
        onClick = { crearCuenta() },
        enabled = puedeCrearCuenta,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = LoginPrimario,
            contentColor = LoginCampoFondo,
            disabledContainerColor = if (registrando) LoginPrimario
                else LoginBotonDeshabilitado,
            disabledContentColor = if (registrando) LoginCampoFondo
                else LoginTextoSecundario
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp)
    ) {
        if (registrando) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = LoginCampoFondo,
                strokeWidth = 2.dp
            )
            Spacer(modifier = Modifier.size(12.dp))
        }
        Text(
            text = stringResource(
                if (registrando) R.string.crear_cuenta_creando
                else R.string.crear_cuenta_boton
            ),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
    }

    Spacer(modifier = Modifier.height(16.dp))

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.crear_cuenta_con_cuenta),
            style = MaterialTheme.typography.bodyMedium,
            color = LoginTextoSecundario
        )
        Spacer(modifier = Modifier.size(4.dp))
        Text(
            text = stringResource(R.string.crear_cuenta_ir_login),
            modifier = Modifier
                .clickable { if (!registrando) onVolver() }
                .padding(vertical = 12.dp),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = LoginPrimario
        )
    }
}

// Se muestra cuando la cuenta ya se creó y se envió el correo de verificación
@Composable
private fun ConfirmacionCorreo(
    correo: String,
    compacto: Boolean,
    onVolver: () -> Unit
) {
    EncabezadoCuenta(
        titulo = stringResource(R.string.crear_cuenta_enviado_titulo),
        subtitulo = stringResource(R.string.crear_cuenta_enviado_texto),
        compacto = compacto
    )

    Spacer(modifier = Modifier.height(8.dp))

    Text(
        text = correo,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = LoginPrimario,
        textAlign = TextAlign.Center
    )

    Spacer(modifier = Modifier.height(20.dp))

    Text(
        text = stringResource(R.string.crear_cuenta_enviado_pasos),
        modifier = Modifier.fillMaxWidth()
            .background(LoginFondoAviso, RoundedCornerShape(12.dp))
            .padding(16.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodyMedium,
        color = LoginTexto
    )

    Spacer(modifier = Modifier.height(24.dp))

    Button(
        onClick = onVolver,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = LoginPrimario,
            contentColor = LoginCampoFondo
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Text(
            text = stringResource(R.string.crear_cuenta_volver_login),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun EncabezadoCuenta(
    titulo: String,
    subtitulo: String,
    compacto: Boolean
) {
    Box(
        modifier = Modifier.size(if (compacto) 64.dp else 88.dp)
            .background(LoginOndaSecundaria, RoundedCornerShape(if (compacto) 20.dp else 26.dp)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.ic_login_medico),
            contentDescription = null,
            modifier = Modifier.size(if (compacto) 48.dp else 60.dp)
        )
    }
    Spacer(Modifier.height(if (compacto) 12.dp else 20.dp))
    Text(
        text = titulo,
        modifier = Modifier.semantics { heading() },
        style = if (compacto) MaterialTheme.typography.headlineMedium
            else MaterialTheme.typography.headlineLarge,
        fontWeight = FontWeight.Bold,
        color = LoginTexto,
        textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = subtitulo,
        style = MaterialTheme.typography.bodyLarge,
        color = LoginTextoSecundario,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun CampoContrasena(
    etiqueta: String,
    indicacion: String,
    valor: String,
    onValorChange: (String) -> Unit,
    visible: Boolean,
    onCambiarVisibilidad: () -> Unit,
    habilitado: Boolean,
    colores: TextFieldColors,
    imeAction: ImeAction,
    onAccion: () -> Unit
) {
    Text(
        text = etiqueta,
        modifier = Modifier.fillMaxWidth(),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Medium,
        color = LoginTexto
    )
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedTextField(
        value = valor,
        onValueChange = onValorChange,
        placeholder = {
            Text(
                indicacion,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = {
            Icon(
                painter = painterResource(R.drawable.ic_login_candado),
                contentDescription = null
            )
        },
        trailingIcon = {
            IconButton(
                onClick = onCambiarVisibilidad,
                enabled = habilitado
            ) {
                Icon(
                    painter = painterResource(
                        if (visible) R.drawable.ic_login_ocultar
                        else R.drawable.ic_login_mostrar
                    ),
                    contentDescription = stringResource(
                        if (visible) R.string.login_ocultar_contrasena
                        else R.string.login_mostrar_contrasena
                    )
                )
            }
        },
        singleLine = true,
        enabled = habilitado,
        shape = RoundedCornerShape(16.dp),
        colors = colores,
        textStyle = MaterialTheme.typography.bodyLarge,
        visualTransformation = if (visible) VisualTransformation.None
            else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = imeAction
        ),
        keyboardActions = KeyboardActions(
            onNext = { onAccion() },
            onDone = { onAccion() }
        ),
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .semantics { contentDescription = etiqueta }
    )
}

@Preview(name = "Crear cuenta · formulario", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun CrearCuentaFormularioPreview() {
    MaterialTheme {
        CrearCuentaScreen(
            estado = CrearCuentaEstado(),
            onFormularioChange = {},
            onCrearCuenta = {},
            onVolver = {}
        )
    }
}

@Preview(name = "Crear cuenta · error", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun CrearCuentaErrorPreview() {
    MaterialTheme {
        CrearCuentaScreen(
            estado = CrearCuentaEstado(mensajeError = "Las contraseñas no coinciden."),
            onFormularioChange = {},
            onCrearCuenta = {},
            onVolver = {}
        )
    }
}

@Preview(name = "Crear cuenta · correo enviado", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun CrearCuentaEnviadoPreview() {
    MaterialTheme {
        CrearCuentaScreen(
            estado = CrearCuentaEstado(correoEnviado = "paciente@correo.com"),
            onFormularioChange = {},
            onCrearCuenta = {},
            onVolver = {}
        )
    }
}
