package com.example.appmedica.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.appmedica.ui.components.BotonVolver
import com.example.appmedica.ui.components.FormaCampoFormulario
import com.example.appmedica.ui.components.coloresCampoFormulario
import com.example.appmedica.ui.components.esquemaColorFormularioUnificado
import com.example.appmedica.ui.theme.AzulPrincipal
import com.example.appmedica.ui.theme.FondoBlanco
import com.example.appmedica.ui.theme.TextoError
import com.example.appmedica.viewmodel.RegistroPacienteFormulario
import com.example.appmedica.viewmodel.RegistroPacienteErrores

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistrarPacienteScreen(
    formulario: RegistroPacienteFormulario,
    mensajeError: String,
    guardando: Boolean,
    onFormularioChange: ((RegistroPacienteFormulario) -> RegistroPacienteFormulario) -> Unit,
    onGuardar: () -> Unit,
    onVolver: () -> Unit,
    errores: RegistroPacienteErrores = RegistroPacienteErrores()
) {
    MaterialTheme(colorScheme = esquemaColorFormularioUnificado()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            "Registrar Paciente",
                            color = FondoBlanco,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = { BotonVolver(onClick = onVolver, modifier = Modifier.padding(start = 8.dp)) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = AzulPrincipal,
                        titleContentColor = FondoBlanco
                    )
                )
            },
            containerColor = FondoBlanco
        ) { paddingValues ->

            FormularioPaciente(
                modifier = Modifier
                    .padding(paddingValues)
                    .consumeWindowInsets(paddingValues)
                    .imePadding(),
                formulario = formulario,
                errores = errores,
                mensajeError = mensajeError,
                guardando = guardando,
                onFormularioChange = onFormularioChange,
                onGuardar = onGuardar,
                onCancelar = onVolver
            )
        }
    }
}

@Composable
private fun FormularioPaciente(
    modifier: Modifier = Modifier,
    formulario: RegistroPacienteFormulario,
    errores: RegistroPacienteErrores,
    mensajeError: String,
    guardando: Boolean,
    onFormularioChange: ((RegistroPacienteFormulario) -> RegistroPacienteFormulario) -> Unit,
    onGuardar: () -> Unit,
    onCancelar: () -> Unit
) {
    val focus = LocalFocusManager.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FondoBlanco)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            CampoPersonalizado("Nombre:", formulario.nombre, error = errores.nombre) { valor ->
                onFormularioChange { it.copy(nombre = valor) }
            }
            CampoPersonalizado("Primer apellido:", formulario.apellidoPaterno, error = errores.apellidoPaterno) { valor ->
                onFormularioChange { it.copy(apellidoPaterno = valor) }
            }
            CampoPersonalizado("Segundo apellido (opcional):", formulario.apellidoMaterno) { valor ->
                onFormularioChange { it.copy(apellidoMaterno = valor) }
            }
            CampoPersonalizado("CI (7 u 8 dígitos):", formulario.ci, KeyboardType.Number, errores.ci) { valor ->
                onFormularioChange { it.copy(ci = valor) }
            }
            CampoPersonalizado("Fecha Nacimiento (AAAA-MM-DD):", formulario.fechaNacimiento, error = errores.fechaNacimiento) { valor ->
                onFormularioChange { it.copy(fechaNacimiento = valor) }
            }
            CampoPersonalizado("Email:", formulario.email, KeyboardType.Email, errores.email) { valor ->
                onFormularioChange { it.copy(email = valor) }
            }
            CampoPersonalizado("Celular (mínimo 8 dígitos):", formulario.celular, KeyboardType.Phone, errores.celular) { valor ->
                onFormularioChange { it.copy(celular = valor) }
            }

            if (mensajeError.isNotBlank()) {
                Text(
                    text = mensajeError,
                    color = TextoError,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 48.dp)
        ) {
            Button(
                onClick = {
                    focus.clearFocus()
                    onGuardar()
                },
                enabled = !guardando,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AzulPrincipal,
                    contentColor = FondoBlanco
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Guardar Paciente", color = FondoBlanco)
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = {
                    focus.clearFocus()
                    onCancelar()
                },
                border = BorderStroke(1.dp, AzulPrincipal),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = FondoBlanco,
                    contentColor = AzulPrincipal
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Cancelar", color = AzulPrincipal)
            }
        }
    }
}

@Composable
private fun CampoPersonalizado(
    etiqueta: String,
    valor: String,
    tipoTeclado: KeyboardType = KeyboardType.Text,
    error: String? = null,
    onValorCambiado: (String) -> Unit
) {
    val focus = LocalFocusManager.current
    val accion = if (tipoTeclado == KeyboardType.Phone) ImeAction.Done else ImeAction.Next
    OutlinedTextField(
        value = valor,
        onValueChange = onValorCambiado,
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        label = { Text(etiqueta) },
        isError = error != null,
        supportingText = if (error != null) ({ Text(error) }) else null,
        keyboardOptions = KeyboardOptions(keyboardType = tipoTeclado, imeAction = accion),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        colors = coloresCampoFormulario(),
        shape = FormaCampoFormulario,
        singleLine = true
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun RegistrarPacienteScreenPreview() {
    RegistrarPacienteScreen(
        formulario = RegistroPacienteFormulario(
            nombre = "Lucía",
            apellidoPaterno = "Fernández",
            apellidoMaterno = "Vargas",
            ci = "8451230",
            fechaNacimiento = "1994-06-18",
            email = "lucia.fernandez@ejemplo.com",
            celular = "71234567"
        ),
        mensajeError = "",
        guardando = false,
        onFormularioChange = {},
        onGuardar = {},
        onVolver = {}
    )
}
