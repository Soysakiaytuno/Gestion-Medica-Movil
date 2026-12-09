
package com.example.appmedica.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.ime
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Path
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
import com.example.appmedica.ui.theme.LoginOndaAzul
import com.example.appmedica.ui.theme.LoginOndaSecundaria
import com.example.appmedica.ui.theme.LoginPrimario
import com.example.appmedica.ui.theme.LoginTexto
import com.example.appmedica.ui.theme.LoginTextoSecundario
import com.example.appmedica.viewmodel.EstadoAutenticacion

@Composable
fun LoginScreen(
    estado: EstadoAutenticacion,
    onCrearCuenta: () -> Unit = {},
    onReenviarVerificacion: (String, String) -> Unit = { _, _ -> },
    onIniciarSesion: (String, String) -> Unit
) {
    var correo by rememberSaveable { mutableStateOf("") }
    var contrasena by rememberSaveable { mutableStateOf("") }
    var contrasenaVisible by rememberSaveable { mutableStateOf(false) }

    val focusManager = LocalFocusManager.current
    val teclado = LocalSoftwareKeyboardController.current
    val cargando = estado is EstadoAutenticacion.Cargando
    val puedeIniciarSesion = !cargando && correo.isNotBlank() && contrasena.isNotBlank()

    fun iniciarSesion() {
        if (puedeIniciarSesion) {
            focusManager.clearFocus()
            teclado?.hide()
            onIniciarSesion(correo.trim(), contrasena)
        }
    }

    val etiquetaCorreo = stringResource(R.string.login_correo)
    val etiquetaContrasena = stringResource(R.string.login_contrasena)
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
                EncabezadoLogin(compacto)

                Spacer(modifier = Modifier.height(if (compacto) 20.dp else 28.dp))

                Text(
                    text = etiquetaCorreo,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = LoginTexto
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = correo,
                    onValueChange = { correo = it },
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
                    enabled = !cargando,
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

                Text(
                    text = etiquetaContrasena,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = LoginTexto
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = contrasena,
                    onValueChange = { contrasena = it },
                    placeholder = {
                        Text(
                            stringResource(R.string.login_contrasena_indicacion),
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
                            onClick = { contrasenaVisible = !contrasenaVisible },
                            enabled = !cargando
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (contrasenaVisible) R.drawable.ic_login_ocultar
                                    else R.drawable.ic_login_mostrar
                                ),
                                contentDescription = stringResource(
                                    if (contrasenaVisible) R.string.login_ocultar_contrasena
                                    else R.string.login_mostrar_contrasena
                                )
                            )
                        }
                    },
                    singleLine = true,
                    enabled = !cargando,
                    shape = RoundedCornerShape(16.dp),
                    colors = coloresCampo,
                    textStyle = MaterialTheme.typography.bodyLarge,
                    visualTransformation = if (contrasenaVisible) VisualTransformation.None
                        else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { iniciarSesion() }),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                        .semantics { contentDescription = etiquetaContrasena }
                )

                Spacer(modifier = Modifier.height(24.dp))

                if (estado is EstadoAutenticacion.Error) {
                    Text(
                        text = estado.mensaje,
                        modifier = Modifier.fillMaxWidth()
                            .background(LoginErrorFondo, RoundedCornerShape(12.dp))
                            .padding(16.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                        color = LoginErrorTexto,
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                }

                if (estado is EstadoAutenticacion.CorreoSinVerificar) {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .background(LoginFondoAviso, RoundedCornerShape(12.dp))
                            .padding(16.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite }
                    ) {
                        Text(
                            text = stringResource(
                                if (estado.reenviado) R.string.login_verificacion_reenviada
                                else R.string.login_verificacion_pendiente
                            ),
                            color = LoginTexto,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = estado.correo,
                            color = LoginPrimario,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        TextButton(
                            onClick = { onReenviarVerificacion(correo.trim(), contrasena) },
                            enabled = !estado.enviando && correo.isNotBlank() && contrasena.isNotBlank(),
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = ButtonDefaults.textButtonColors(contentColor = LoginPrimario)
                        ) {
                            Text(
                                text = stringResource(
                                    if (estado.enviando) R.string.login_reenviando_verificacion
                                    else R.string.login_reenviar_verificacion
                                ),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }

                Button(
                    onClick = { iniciarSesion() },
                    enabled = puedeIniciarSesion,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LoginPrimario,
                        contentColor = LoginCampoFondo,
                        disabledContainerColor = if (cargando) LoginPrimario
                            else LoginBotonDeshabilitado,
                        disabledContentColor = if (cargando) LoginCampoFondo
                            else LoginTextoSecundario
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp)
                ) {
                    if (cargando) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = LoginCampoFondo,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.size(12.dp))
                    }
                    Text(
                        text = stringResource(
                            if (cargando) R.string.login_iniciando_sesion
                            else R.string.login_iniciar_sesion
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.login_sin_cuenta),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LoginTextoSecundario
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(
                        text = stringResource(R.string.login_crear_cuenta),
                        modifier = Modifier
                            .clickable { if (!cargando) onCrearCuenta() }
                            .padding(vertical = 12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = LoginPrimario
                    )
                }
                PrivacidadAntesDeIngresar()
            }
        }
    }
}

@Composable
private fun EncabezadoLogin(compacto: Boolean) {
    Box(
        modifier = Modifier.size(if (compacto) 64.dp else 96.dp)
            .background(LoginOndaSecundaria, RoundedCornerShape(if (compacto) 20.dp else 28.dp)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.ic_login_medico),
            contentDescription = null,
            modifier = Modifier.size(if (compacto) 48.dp else 64.dp)
        )
    }
    Spacer(Modifier.height(if (compacto) 12.dp else 20.dp))
    Text(
        text = stringResource(R.string.login_titulo),
        modifier = Modifier.semantics { heading() },
        style = if (compacto) MaterialTheme.typography.headlineMedium
            else MaterialTheme.typography.headlineLarge,
        fontWeight = FontWeight.Bold,
        color = LoginTexto,
        textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = stringResource(R.string.login_subtitulo),
        style = MaterialTheme.typography.bodyLarge,
        color = LoginTextoSecundario,
        textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(if (compacto) 16.dp else 24.dp))
    Text(
        text = stringResource(R.string.login_lema),
        modifier = Modifier.background(LoginFondoAviso, RoundedCornerShape(50))
            .padding(horizontal = 20.dp, vertical = 12.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = LoginPrimario,
        textAlign = TextAlign.Center
    )
}

// También la usa CrearCuentaScreen para mantener el mismo diseño
@Composable
internal fun DecoracionLogin(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val ancho = size.width
        val alto = size.height
        val profundidad = 150.dp.toPx().coerceAtMost(alto * 0.22f)
        drawPath(Path().apply {
            moveTo(0f, 0f)
            lineTo(ancho * 0.85f, 0f)
            cubicTo(ancho * 0.6f, profundidad, ancho * 0.25f, profundidad * 0.3f, 0f, profundidad)
            close()
        }, LoginOndaAzul)
        drawPath(Path().apply {
            moveTo(0f, 0f)
            lineTo(ancho * 0.5f, 0f)
            quadraticTo(ancho * 0.22f, profundidad * 0.7f, 0f, profundidad * 0.6f)
            close()
        }, LoginOndaSecundaria.copy(alpha = 0.8f))
        drawPath(Path().apply {
            moveTo(ancho, alto)
            lineTo(ancho * 0.1f, alto)
            cubicTo(ancho * 0.55f, alto - profundidad, ancho * 0.7f, alto, ancho, alto - profundidad * 0.65f)
            close()
        }, LoginOndaAzul)
        drawPath(Path().apply {
            moveTo(ancho, alto)
            lineTo(ancho * 0.55f, alto)
            quadraticTo(ancho * 0.8f, alto - profundidad * 0.85f, ancho, alto - profundidad)
            close()
        }, LoginOndaSecundaria.copy(alpha = 0.65f))
    }
}

@Preview(name = "Login · identidad médica", widthDp = 360, heightDp = 800, showBackground = true)
@Preview(name = "Login · pantalla pequeña", widthDp = 320, heightDp = 568, showBackground = true)
@Preview(name = "Login · horizontal", widthDp = 800, heightDp = 360, showBackground = true)
@Preview(name = "Login · tableta", widthDp = 800, heightDp = 1280, showBackground = true)
@Preview(name = "Login · texto ampliado", widthDp = 320, heightDp = 568, fontScale = 2f, showBackground = true)
@Composable
private fun LoginIdentidadPreview() {
    MaterialTheme {
        LoginScreen(estado = EstadoAutenticacion.SinSesion, onIniciarSesion = { _, _ -> })
    }
}

@Preview(name = "Login · cargando", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun LoginCargandoPreview() {
    MaterialTheme {
        LoginScreen(estado = EstadoAutenticacion.Cargando, onIniciarSesion = { _, _ -> })
    }
}

@Preview(name = "Login · correo sin verificar", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun LoginCorreoSinVerificarPreview() {
    MaterialTheme {
        LoginScreen(
            estado = EstadoAutenticacion.CorreoSinVerificar("paciente@correo.com"),
            onIniciarSesion = { _, _ -> }
        )
    }
}

@Preview(name = "Login · error", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun LoginErrorPreview() {
    MaterialTheme {
        LoginScreen(
            estado = EstadoAutenticacion.Error("Revisa tu correo y contraseña e inténtalo de nuevo."),
            onIniciarSesion = { _, _ -> }
        )
    }
}
