package com.example.appmedica.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.appmedica.model.ItemReceta
import com.example.appmedica.model.Medicamento
import com.example.appmedica.model.Paciente
import com.example.appmedica.model.TipoMedicamento
import com.example.appmedica.model.medicamentosDuplicados
import com.example.appmedica.model.sinDecimalesInutiles
import com.example.appmedica.ui.components.CampoFormulario
import com.example.appmedica.ui.components.PasoFormulario
import com.example.appmedica.ui.components.coloresCampoReceta
import com.example.appmedica.ui.theme.*
import com.example.appmedica.viewmodel.PasoReceta
import com.example.appmedica.viewmodel.RecetarEstado
import com.example.appmedica.viewmodel.RecetarViewModel

@Composable
fun RecetarScreen(
    vm: RecetarViewModel,
    onCancelar: () -> Unit,
    onGuardada: () -> Unit
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val pacientes by vm.pacientes.collectAsStateWithLifecycle()
    val medicamentos by vm.medicamentos.collectAsStateWithLifecycle()
    val tipos by vm.tipos.collectAsStateWithLifecycle()

    LaunchedEffect(estado.guardada) { if (estado.guardada) onGuardada() }

    val subtitulo = when (estado.paso) {
        PasoReceta.PACIENTE -> "Paso 1 de 3 · Paciente"
        PasoReceta.MEDICAMENTO -> "Paso 2 de 3 · Medicamento"
        PasoReceta.HORARIO -> "Paso 3 de 3 · Horario"
        PasoReceta.RESUMEN -> if (estado.editando) "Editar receta" else "Resumen de la receta"
    }
    val titulo = if (estado.editando) "Editar receta" else "Recetar"
    // Con historial se deshace un paso; sin él no hay a dónde volver y se sale.
    val volverAtras: () -> Unit = { if (estado.historial.isEmpty()) onCancelar() else vm.atras() }
    // Se resuelve contra las listas recolectadas, no contra el StateFlow del
    // ViewModel: así Compose vuelve a dibujar cuando el catálogo termina de cargar.
    val nombreDe: (String) -> String = { id -> medicamentos.firstOrNull { it.id == id }?.nombre.orEmpty() }
    val tipoDe: (String) -> TipoMedicamento? = { id ->
        val medicamento = medicamentos.firstOrNull { it.id == id }
        tipos.firstOrNull { it.id == medicamento?.tipoId }
    }

    when (estado.paso) {
        PasoReceta.PACIENTE -> PasoFormulario(
            titulo = titulo, subtitulo = subtitulo, icono = Icons.Outlined.Person,
            encabezado = "Paciente",
            descripcion = "Busca a quién va dirigida esta receta.",
            textoPrimario = "Siguiente",
            primarioHabilitado = estado.pacienteId.isNotBlank(),
            ocupado = estado.guardando, mensajeError = estado.mensajeError,
            onPrimario = vm::siguiente, onVolver = volverAtras, onSecundario = onCancelar
        ) {
            CampoFormulario(
                etiqueta = "Busca por nombre o CI", valor = estado.busquedaPaciente,
                placeholder = "Ej. Pedro Juan", ayuda = "Escribe para filtrar la lista.",
                error = estado.errores.paciente, habilitado = true,
                trailingIcon = { Icon(Icons.Outlined.Search, null, tint = AzulOscuro) },
                onCambiar = vm::buscarPaciente
            )
            ListaPacientes(pacientes, estado.pacienteId, vm::elegirPaciente)
        }

        PasoReceta.MEDICAMENTO -> {
            var creando by rememberSaveable { mutableStateOf(false) }
            val tipo = tipoDe(estado.borrador.medicamentoId)
            val elegido = estado.borrador.medicamentoId.isNotBlank()
            PasoFormulario(
                titulo = titulo, subtitulo = subtitulo, icono = Icons.Outlined.Add,
                encabezado = "Recetar medicamento",
                descripcion = "Elige el medicamento del catálogo e indica la dosis.",
                textoPrimario = "Siguiente",
                primarioHabilitado = true, ocupado = estado.guardando,
                mensajeError = estado.mensajeError,
                onPrimario = vm::siguiente, onVolver = volverAtras, onSecundario = onCancelar
            ) {
                SelectorMedicamento(
                    medicamentos = medicamentos, tipos = tipos,
                    seleccionado = estado.borrador.medicamentoId,
                    busqueda = estado.busquedaMedicamento,
                    error = estado.errores.medicamento, habilitado = !estado.guardando,
                    onBuscar = vm::buscarMedicamento, onElegir = vm::elegirMedicamento,
                    onCrear = { creando = true }
                )
                // La tarjeta se queda siempre: así el formulario no salta cuando
                // el tipo elegido no usa concentración.
                Tarjeta("Dosis") {
                    if (!elegido) {
                        Text("Elige un medicamento para indicar la dosis.",
                            color = AzulMedio, style = MaterialTheme.typography.bodyMedium)
                    } else {
                        // La concentración solo aparece si el tipo la define.
                        if (tipo?.unidadConcentracion != null) {
                            CampoFormulario(
                                etiqueta = "Concentración (${tipo.unidadConcentracion})",
                                valor = estado.borrador.concentracion, placeholder = "Ej. 500",
                                ayuda = "Cuánto principio activo tiene cada ${tipo.unidadCantidad}.",
                                error = estado.errores.concentracion, habilitado = !estado.guardando,
                                numerico = true, onCambiar = vm::cambiarConcentracion
                            )
                        }
                        CampoFormulario(
                            etiqueta = "Cantidad por toma" + (tipo?.let { " (${it.unidadCantidad})" } ?: ""),
                            valor = estado.borrador.cantidad, placeholder = "Ej. 2",
                            ayuda = "Cuánto debe tomar cada vez.",
                            error = estado.errores.cantidad, habilitado = !estado.guardando,
                            numerico = true, onCambiar = vm::cambiarCantidad
                        )
                    }
                }
                CampoFormulario(
                    etiqueta = "Indicaciones (opcional)", valor = estado.borrador.notas,
                    placeholder = "Ej. Después de comer",
                    ayuda = "Se muestran al paciente junto al recordatorio.",
                    error = null, habilitado = !estado.guardando, multilinea = true,
                    onCambiar = vm::cambiarNotas
                )
            }
            if (creando) {
                DialogoNuevoMedicamento(
                    tipos = tipos, ocupado = estado.guardando,
                    nombreInicial = estado.busquedaMedicamento.trim(),
                    onCerrar = { creando = false },
                    onCrear = { nombre, tipoId -> vm.crearMedicamento(nombre, tipoId); creando = false }
                )
            }
        }

        PasoReceta.HORARIO -> PasoFormulario(
            titulo = titulo, subtitulo = subtitulo, icono = Icons.Outlined.DateRange,
            encabezado = "Establece un horario",
            descripcion = "El paciente recibirá un recordatorio a cada hora indicada.",
            textoPrimario = "Siguiente",
            primarioHabilitado = true, ocupado = estado.guardando,
            mensajeError = estado.mensajeError,
            onPrimario = vm::siguiente, onVolver = volverAtras, onSecundario = onCancelar
        ) {
            // Por ahora solo hay frecuencia diaria, así que se informa sin poder cambiarla.
            Tarjeta("Frecuencia") {
                Text("Todos los días", color = TextoOscuro,
                    style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            }
            Tarjeta("Horarios") {
                estado.borrador.horas.forEachIndexed { indice, hora ->
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CampoFormulario(
                            etiqueta = "Hora ${indice + 1}", valor = hora, placeholder = "08:00",
                            ayuda = "Formato de 24 horas.",
                            error = if (indice == 0) estado.errores.horas else null,
                            habilitado = true, modifier = Modifier.weight(1f),
                            onCambiar = { vm.cambiarHora(indice, it) }
                        )
                        // Con un solo horario no se puede quitar: la receta quedaría sin avisos.
                        if (estado.borrador.horas.size > 1) {
                            IconButton(onClick = { vm.quitarHora(indice) }) {
                                Icon(Icons.Outlined.Delete, "Quitar horario", tint = RojoEliminar)
                            }
                        }
                    }
                }
                TextButton(onClick = vm::agregarHora) {
                    Icon(Icons.Outlined.Add, null, tint = AzulOscuro)
                    Spacer(Modifier.width(8.dp))
                    Text("Agregar una hora", color = AzulOscuro)
                }
            }
            Tarjeta("Duración") {
                CampoFormulario(
                    etiqueta = "Fecha de inicio (AAAA-MM-DD)", valor = estado.borrador.fechaInicio,
                    placeholder = "2026-12-08", ayuda = "Primer día del tratamiento.",
                    error = estado.errores.fechaInicio, habilitado = true,
                    onCambiar = vm::cambiarFechaInicio
                )
                CampoFormulario(
                    etiqueta = "Fecha de fin (AAAA-MM-DD)", valor = estado.borrador.fechaFin,
                    placeholder = "2026-12-14", ayuda = "Último día en que recibirá recordatorios.",
                    error = estado.errores.fechaFin, habilitado = true,
                    onCambiar = vm::cambiarFechaFin
                )
            }
        }

        PasoReceta.RESUMEN -> PasoFormulario(
            titulo = titulo, subtitulo = subtitulo, icono = Icons.Outlined.Edit,
            encabezado = "Resumen de la receta",
            descripcion = "Revisa los medicamentos antes de guardar.",
            textoPrimario = if (estado.editando) "Guardar cambios" else "Guardar receta",
            primarioHabilitado = estado.agregados.isNotEmpty(),
            ocupado = estado.guardando, mensajeError = estado.mensajeError,
            onPrimario = vm::siguiente, onVolver = volverAtras, onSecundario = onCancelar
        ) {
            estado.agregados.forEachIndexed { posicion, item ->
                TarjetaMedicamento(
                    item = item,
                    nombre = nombreDe(item.medicamentoId),
                    tipo = tipoDe(item.medicamentoId),
                    onEditar = { vm.editarAgregado(posicion) },
                    onQuitar = { vm.quitarAgregado(posicion) }
                )
            }
            val duplicados = estado.agregados.medicamentosDuplicados()
            if (duplicados.isNotEmpty()) {
                AvisoDuplicados(duplicados.map(nombreDe).filter { it.isNotBlank() })
            }
            OutlinedButton(
                onClick = vm::agregarOtroMedicamento,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, AzulOscuro),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AzulOscuro)
            ) {
                Icon(Icons.Outlined.Add, null)
                Spacer(Modifier.width(8.dp))
                Text("Agregar otro medicamento", fontWeight = FontWeight.Medium)
            }
            CampoFormulario(
                etiqueta = "Indicaciones generales (opcional)", valor = estado.notasGenerales,
                placeholder = "Ej. Tomar con abundante agua",
                ayuda = "Valen para toda la receta, no para un medicamento en particular.",
                error = null, habilitado = true, multilinea = true,
                onCambiar = vm::cambiarNotasGenerales
            )
        }
    }
}

@Composable
private fun ListaPacientes(pacientes: List<Paciente>, elegido: String, onElegir: (String) -> Unit) {
    // Columna simple, no LazyColumn: el paso ya está dentro de un scroll vertical.
    Superficie {
        if (pacientes.isEmpty()) {
            Text("No hay pacientes que coincidan.", Modifier.padding(16.dp),
                color = AzulMedio, style = MaterialTheme.typography.bodyMedium)
        }
        pacientes.take(8).forEach { paciente ->
            FilaSeleccionable(
                titulo = "${paciente.nombre} ${paciente.apellidoPaterno} ${paciente.apellidoMaterno}".trim(),
                detalle = "CI: ${paciente.ci}",
                elegido = paciente.id == elegido,
                onClick = { onElegir(paciente.id) }
            )
        }
        if (pacientes.size > 8) {
            Text("Hay ${pacientes.size - 8} más. Afina la búsqueda.", Modifier.padding(16.dp),
                color = AzulMedio, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun Superficie(contenido: @Composable ColumnScope.() -> Unit) {
    Surface(color = AzulClaro.copy(alpha = .3f), shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, AzulPildora), modifier = Modifier.fillMaxWidth()) {
        Column(content = contenido)
    }
}

@Composable
private fun FilaSeleccionable(titulo: String, detalle: String, elegido: Boolean, onClick: () -> Unit) {
    Surface(color = if (elegido) AzulClaro else FondoBlanco.copy(alpha = 0f),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(titulo, color = AzulPrincipal, style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (elegido) FontWeight.Bold else FontWeight.Normal)
            if (detalle.isNotBlank()) {
                Text(detalle, color = AzulMedio, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorMedicamento(
    medicamentos: List<Medicamento>,
    tipos: List<TipoMedicamento>,
    seleccionado: String,
    busqueda: String,
    error: String?,
    habilitado: Boolean,
    onBuscar: (String) -> Unit,
    onElegir: (String) -> Unit,
    onCrear: () -> Unit
) {
    val focus = LocalFocusManager.current
    var abierto by remember { mutableStateOf(false) }
    val elegido = medicamentos.firstOrNull { it.id == seleccionado }
    // Con medicamento elegido el campo muestra su nombre; si no, lo que se escribe.
    val texto = elegido?.nombre ?: busqueda
    val nombreTipo = tipos.firstOrNull { it.id == elegido?.tipoId }?.nombre.orEmpty()
    val coincidencias = medicamentos.filter {
        busqueda.isBlank() || it.nombre.contains(busqueda.trim(), true)
    }
    val desplegado = abierto && habilitado
    ExposedDropdownMenuBox(expanded = desplegado, onExpandedChange = { abierto = it }) {
        OutlinedTextField(
            value = texto,
            onValueChange = { nuevo ->
                // Escribir encima descarta el medicamento elegido y su dosis.
                if (seleccionado.isNotBlank()) onElegir("")
                onBuscar(nuevo)
                abierto = true
            },
            label = { Text("Nombre del medicamento") },
            placeholder = { Text("Ej. Paracetamol") },
            supportingText = {
                Text(error ?: nombreTipo.ifBlank { "Escribe para buscarlo en el catálogo." })
            },
            isError = error != null, enabled = habilitado, singleLine = true,
            shape = RoundedCornerShape(14.dp),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = desplegado) },
            colors = coloresCampoReceta(),
            modifier = Modifier.fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
        )
        ExposedDropdownMenu(
            expanded = desplegado,
            onDismissRequest = { abierto = false },
            containerColor = FondoBlanco
        ) {
            if (coincidencias.isEmpty()) {
                DropdownMenuItem(
                    text = { Text("No hay medicamentos que coincidan.") },
                    onClick = {}, enabled = false,
                    colors = MenuDefaults.itemColors(disabledTextColor = AzulMedio)
                )
            }
            coincidencias.take(8).forEach { medicamento ->
                val nombre = tipos.firstOrNull { it.id == medicamento.tipoId }?.nombre.orEmpty()
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(medicamento.nombre, color = AzulPrincipal,
                                style = MaterialTheme.typography.bodyLarge)
                            if (nombre.isNotBlank()) {
                                Text(nombre, color = AzulMedio,
                                    style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    },
                    onClick = { abierto = false; focus.clearFocus(); onElegir(medicamento.id) }
                )
            }
            HorizontalDivider(color = AzulPildora)
            // Crear va al final: es lo que se hace cuando la búsqueda no encuentra nada.
            DropdownMenuItem(
                leadingIcon = { Icon(Icons.Outlined.Add, null, tint = AzulOscuro) },
                text = {
                    Text(
                        if (busqueda.isBlank()) "Crear nuevo medicamento"
                        else "Crear «${busqueda.trim()}»",
                        color = AzulOscuro
                    )
                },
                onClick = { abierto = false; focus.clearFocus(); onCrear() }
            )
        }
    }
}

@Composable
private fun Tarjeta(titulo: String, contenido: @Composable ColumnScope.() -> Unit) {
    Surface(color = FondoBlanco, shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, AzulPildora), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(titulo, color = AzulOscuro, style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold)
            contenido()
        }
    }
}

@Composable
private fun TarjetaMedicamento(
    item: ItemReceta, nombre: String, tipo: TipoMedicamento?,
    onEditar: () -> Unit, onQuitar: () -> Unit
) {
    val dosis = buildString {
        item.concentracion?.let { append(it.sinDecimalesInutiles()).append(" ").append(tipo?.unidadConcentracion.orEmpty()).append(" · ") }
        append(item.cantidad.sinDecimalesInutiles()).append(" ").append(tipo?.unidadCantidad.orEmpty())
    }
    Surface(color = FondoTarjetaDiagnostico, shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("tarjeta_medicamento_receta")) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(nombre, Modifier.weight(1f), color = AzulPrincipal,
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                IconButton(onClick = onEditar) {
                    Icon(Icons.Outlined.Edit, "Editar medicamento", tint = AzulOscuro)
                }
                IconButton(onClick = onQuitar) {
                    Icon(Icons.Outlined.Delete, "Quitar medicamento", tint = RojoEliminar)
                }
            }
            Text(dosis, color = AzulOscuro, style = MaterialTheme.typography.bodyMedium)
            Text("Todos los días a las ${item.horas.joinToString(", ")}",
                color = AzulMedio, style = MaterialTheme.typography.bodySmall)
            Text("Del ${item.fechaInicio} al ${item.fechaFin}",
                color = AzulMedio, style = MaterialTheme.typography.bodySmall)
            if (item.notas.isNotBlank()) {
                Text(item.notas, color = AzulMedio, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun DialogoNuevoMedicamento(
    tipos: List<TipoMedicamento>, ocupado: Boolean, nombreInicial: String,
    onCerrar: () -> Unit, onCrear: (String, String) -> Unit
) {
    // Arranca con lo que el médico ya había escrito en la búsqueda.
    var nombre by rememberSaveable { mutableStateOf(nombreInicial) }
    var tipoId by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = FondoBlanco,
        title = { Text("Nuevo medicamento", color = AzulPrincipal, fontWeight = FontWeight.Bold) },
        text = {
            // La lista de presentaciones puede ser larga: el diálogo no scrollea solo.
            Column(
                modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CampoFormulario(
                    etiqueta = "Nombre", valor = nombre, placeholder = "Ej. Amoxicilina",
                    ayuda = "Se agrega al catálogo.", error = null,
                    habilitado = !ocupado, onCambiar = { nombre = it }
                )
                Text("Presentación", color = AzulOscuro,
                    style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (tipos.isEmpty()) {
                    // Sin tipos no se puede crear nada: conviene decirlo en vez de dejar un hueco.
                    Surface(color = TextoError.copy(alpha = .06f), shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "No se cargaron las presentaciones. Vuelve al inicio, desliza hacia " +
                                "abajo para actualizar y entra otra vez.",
                            modifier = Modifier.padding(16.dp), color = TextoError,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    Superficie {
                        tipos.forEach { tipo ->
                            FilaSeleccionable(
                                titulo = tipo.nombre,
                                detalle = tipo.unidadConcentracion?.let { "Concentración en $it" }
                                    ?: "Sin concentración",
                                elegido = tipo.id == tipoId,
                                onClick = { tipoId = tipo.id }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCrear(nombre, tipoId) },
                enabled = nombre.isNotBlank() && tipoId.isNotBlank() && !ocupado,
                colors = ButtonDefaults.buttonColors(containerColor = AzulPrincipal,
                    contentColor = FondoBlanco, disabledContainerColor = AzulPildora,
                    disabledContentColor = AzulPrincipal)
            ) { Text("Crear") }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onCerrar, enabled = !ocupado,
                border = BorderStroke(1.dp, AzulPrincipal),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = FondoBlanco,
                    contentColor = AzulPrincipal)
            ) { Text("Cancelar") }
        }
    )
}

/**
 * Solo avisa: el médico decide si lo deja así o junta los horarios a mano.
 * Repetir un medicamento con otra dosis es válido, por eso no se bloquea nada.
 */
@Composable
private fun AvisoDuplicados(nombres: List<String>) {
    if (nombres.isEmpty()) return
    val lista = nombres.joinToString(", ")
    Surface(color = TextoError.copy(alpha = .05f), shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, TextoError), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                if (nombres.size == 1) "$lista está repetido" else "Hay medicamentos repetidos: $lista",
                color = TextoError, style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text("Aparece más de una vez con la misma dosis y las mismas fechas. " +
                "Si era para tomarlo a varias horas, puedes editarlo y agregar las horas " +
                "en una sola entrada. Si lo dejas así, el paciente lo verá repetido.",
                color = AzulOscuro, style = MaterialTheme.typography.bodySmall)
        }
    }
}
