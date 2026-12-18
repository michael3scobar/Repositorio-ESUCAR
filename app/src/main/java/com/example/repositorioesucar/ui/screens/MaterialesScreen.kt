package com.example.repositorioesucar.ui.screens

import android.widget.Toast
import androidx.compose.animation.animateContentSize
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
fun MaterialesScreen(
    asignaturaId: Int,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val asignatura = AsignaturaMock.listaAsignaturas.find { it.id == asignaturaId }
    var selectedTab by remember { mutableIntStateOf(0) }

    var asuntoNuevo by remember { mutableStateOf("") }
    var mensajeNuevo by remember { mutableStateOf("") }

    val consultasDelRamo = AsignaturaMock.listaConsultasOnline.filter { it.asignaturaId == asignaturaId }

    LaunchedEffect(asignaturaId) {
        AsignaturaMock.cargarDescargasOffline(context)
        AsignaturaMock.cargarDesdeSupabase()
        AsignaturaMock.cargarConsultasPorAsignatura(asignaturaId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(asignatura?.nombre ?: "Asignatura") },
                navigationIcon = {
                    TextButton(onClick = onNavigateBack) { Text("← Volver") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Materiales") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = {
                        selectedTab = 1
                        scope.launch { AsignaturaMock.cargarConsultasPorAsignatura(asignaturaId) }
                    },
                    text = { Text("Consultas (${consultasDelRamo.size})") }
                )
            }

            if (selectedTab == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Text("Unidades y Recursos Disponibles", style = MaterialTheme.typography.headlineSmall)
                    Spacer(modifier = Modifier.height(12.dp))

                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        asignatura?.unidades?.let { unidades ->
                            items(unidades) { unidad ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateContentSize()
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(unidad.nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(unidad.descripcion, style = MaterialTheme.typography.bodySmall)
                                        Spacer(modifier = Modifier.height(10.dp))

                                        unidad.materiales.forEach { mat ->
                                            val estaEstudiado = AsignaturaMock.materialesEstudiados.contains(mat.id)
                                            val estaDescargado = AsignaturaMock.materialesDescargados.contains(mat.id)

                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Checkbox(
                                                        checked = estaEstudiado,
                                                        onCheckedChange = {
                                                            scope.launch {
                                                                AsignaturaMock.toggleEstudiadoOnline(mat.id)
                                                            }
                                                        }
                                                    )
                                                    Column {
                                                        Text(
                                                            text = mat.titulo,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = if (estaEstudiado) FontWeight.Bold else FontWeight.Normal
                                                        )
                                                        Text(
                                                            text = "${mat.tipo} • ${if (estaEstudiado) "Revisado ✓" else "Pendiente"}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (estaEstudiado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }

                                                Button(
                                                    onClick = {
                                                        AsignaturaMock.guardarDescargaOffline(context, mat.id)
                                                        NotificationHelper.mostrarNotificacion(
                                                            context = context,
                                                            titulo = "Descarga de Material",
                                                            mensaje = "Se guardó '${mat.titulo}' para uso offline."
                                                        )
                                                        Toast.makeText(
                                                            context,
                                                            "Guardado en el teléfono (disponible sin internet).",
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    },
                                                    colors = if (estaDescargado) {
                                                        ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                                                    } else {
                                                        ButtonDefaults.buttonColors()
                                                    }
                                                ) {
                                                    Text(if (estaDescargado) "Offline ✓" else "Descargar")
                                                }
                                            }
                                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // PESTAÑA 2: CONSULTAS DE ESTA ASIGNATURA
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Nueva Consulta para ${asignatura?.codigo ?: ""}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = asuntoNuevo,
                        onValueChange = { asuntoNuevo = it },
                        label = { Text("Asunto") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = mensajeNuevo,
                        onValueChange = { mensajeNuevo = it },
                        label = { Text("Escribe tu duda al docente") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = {
                            if (asuntoNuevo.isBlank() || mensajeNuevo.isBlank()) {
                                Toast.makeText(context, "Completa asunto y mensaje", Toast.LENGTH_SHORT).show()
                            } else {
                                val a = asuntoNuevo.trim()
                                val m = mensajeNuevo.trim()
                                scope.launch {
                                    AsignaturaMock.enviarConsultaOnline(asignaturaId, a, m)
                                    Toast.makeText(context, "Consulta enviada al docente", Toast.LENGTH_SHORT).show()
                                }
                                asuntoNuevo = ""
                                mensajeNuevo = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Enviar Consulta")
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Consultas de esta Asignatura",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    if (consultasDelRamo.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Aún no hay consultas en esta asignatura.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(consultasDelRamo) { consulta ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(consulta.alumnoNombre, fontWeight = FontWeight.Bold)
                                            Text(consulta.fecha, style = MaterialTheme.typography.labelSmall)
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("Asunto: ${consulta.asunto}", fontWeight = FontWeight.SemiBold)
                                        Text(consulta.mensaje, style = MaterialTheme.typography.bodyMedium)

                                        if (!consulta.respuesta.isNullOrBlank()) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Card(
                                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = "Respuesta Docente: ${consulta.respuesta}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(10.dp)
                                                )
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "Pendiente de respuesta docente",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}