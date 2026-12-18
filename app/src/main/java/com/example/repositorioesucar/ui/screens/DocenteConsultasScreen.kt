package com.example.repositorioesucar.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.repositorioesucar.model.AsignaturaMock
import com.example.repositorioesucar.ui.components.NotificationHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocenteConsultasScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val asignaturas = AsignaturaMock.listaAsignaturas

    val inicialId = AsignaturaMock.asignaturaConsultaSeleccionadaId ?: asignaturas.first().id
    var asigSeleccionada by remember {
        mutableStateOf(asignaturas.find { it.id == inicialId } ?: asignaturas.first())
    }
    var expandedAsig by remember { mutableStateOf(false) }

    val listaConsultas = AsignaturaMock.listaConsultasOnline.filter { it.asignaturaId == asigSeleccionada.id }

    var consultaAResponderId by remember { mutableStateOf<Int?>(null) }
    var asuntoAResponder by remember { mutableStateOf("") }
    var textoRespuesta by remember { mutableStateOf("") }

    LaunchedEffect(asigSeleccionada.id) {
        AsignaturaMock.cargarConsultasPorAsignatura(asigSeleccionada.id)
    }

    if (consultaAResponderId != null) {
        AlertDialog(
            onDismissRequest = { consultaAResponderId = null },
            title = { Text("Responder Consulta") },
            text = {
                Column {
                    Text("Asignatura: ${asigSeleccionada.codigo}", style = MaterialTheme.typography.labelSmall)
                    Text("Asunto: $asuntoAResponder", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = textoRespuesta,
                        onValueChange = { textoRespuesta = it },
                        label = { Text("Escribe tu respuesta al alumno") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (textoRespuesta.isNotBlank()) {
                            val id = consultaAResponderId!!
                            val resp = textoRespuesta.trim()
                            scope.launch {
                                AsignaturaMock.responderConsultaOnline(id, resp)
                                NotificationHelper.mostrarNotificacion(
                                    context = context,
                                    titulo = "Respuesta Docente Enviada",
                                    mensaje = "${asigSeleccionada.codigo}: $asuntoAResponder"
                                )
                                Toast.makeText(context, "Respuesta guardada en Supabase", Toast.LENGTH_SHORT).show()
                            }
                            textoRespuesta = ""
                            consultaAResponderId = null
                        }
                    }
                ) {
                    Text("Enviar")
                }
            },
            dismissButton = {
                TextButton(onClick = { consultaAResponderId = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Consultas - ${asigSeleccionada.codigo}") },
                navigationIcon = { TextButton(onClick = onNavigateBack) { Text("← Volver") } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            ExposedDropdownMenuBox(
                expanded = expandedAsig,
                onExpandedChange = { expandedAsig = !expandedAsig }
            ) {
                OutlinedTextField(
                    value = "${asigSeleccionada.codigo} - ${asigSeleccionada.nombre}",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Filtrar por Asignatura") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedAsig) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = expandedAsig,
                    onDismissRequest = { expandedAsig = false }
                ) {
                    asignaturas.forEach { asig ->
                        DropdownMenuItem(
                            text = { Text("${asig.codigo} - ${asig.nombre}") },
                            onClick = {
                                asigSeleccionada = asig
                                AsignaturaMock.asignaturaConsultaSeleccionadaId = asig.id
                                expandedAsig = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Consultas en esta asignatura (${listaConsultas.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (listaConsultas.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No hay consultas registradas para ${asigSeleccionada.nombre}.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(listaConsultas) { consulta ->
                        val respuestaGuardada = consulta.respuesta ?: AsignaturaMock.respuestasConsultas[consulta.id]

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = consulta.alumnoNombre,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = consulta.fecha,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = "Correo: ${consulta.correoAlumno}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Asunto: ${consulta.asunto}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = consulta.mensaje,
                                    style = MaterialTheme.typography.bodyMedium
                                )

                                if (!respuestaGuardada.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Tu respuesta: $respuestaGuardada",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        consultaAResponderId = consulta.id
                                        asuntoAResponder = consulta.asunto
                                        textoRespuesta = respuestaGuardada ?: ""
                                    },
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text(if (!respuestaGuardada.isNullOrBlank()) "Editar Respuesta ✓" else "Responder Duda")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}