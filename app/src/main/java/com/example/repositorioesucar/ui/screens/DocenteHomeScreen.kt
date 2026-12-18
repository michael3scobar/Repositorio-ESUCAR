package com.example.repositorioesucar.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.repositorioesucar.model.AsignaturaMock
import com.example.repositorioesucar.ui.components.NotificationHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocenteHomeScreen(
    onNavigateToConsultas: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val asignaturasDocente = AsignaturaMock.listaAsignaturas.take(6)
    var selectedTab by remember { mutableIntStateOf(0) }

    var asigSeleccionada by remember { mutableStateOf(asignaturasDocente.first()) }
    var expandedAsig by remember { mutableStateOf(false) }

    var unidadSeleccionada by remember { mutableStateOf(asigSeleccionada.unidades.first()) }
    var expandedUnidad by remember { mutableStateOf(false) }

    val tiposMaterial = listOf("PDF", "GUIA", "PRESENTACION", "VIDEO")
    var tipoSeleccionado by remember { mutableStateOf("PDF") }
    var tituloMaterial by remember { mutableStateOf("") }
    var urlMaterial by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        AsignaturaMock.cargarDesdeSupabase()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Panel Docente - ESUCAR") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                actions = {
                    IconButton(onClick = onNavigateToProfile) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Ver Perfil",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    IconButton(onClick = onLogout) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Cerrar Sesión",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    AsignaturaMock.asignaturaConsultaSeleccionadaId = asignaturasDocente.first().id
                    onNavigateToConsultas()
                },
                text = { Text("Consultas por Ramo") },
                icon = { Text("📬") }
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
                    text = { Text("Mis Cátedras") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Publicar Material") }
                )
            }

            if (selectedTab == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Text("Cátedras Asignadas", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "Toca una asignatura para ver y responder sus consultas",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(asignaturasDocente) { asig ->
                            val totalRecursos = asig.unidades.sumOf { it.materiales.size }
                            Card(
                                onClick = {
                                    AsignaturaMock.asignaturaConsultaSeleccionadaId = asig.id
                                    onNavigateToConsultas()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(asig.codigo, style = MaterialTheme.typography.labelSmall)
                                    Text(asig.nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("Semestre ${asig.semestre} • ${asig.unidades.size} unidades • $totalRecursos materiales")
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Ver consultas de esta asignatura →",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Publicar Nuevo Recurso", style = MaterialTheme.typography.headlineSmall)

                    ExposedDropdownMenuBox(
                        expanded = expandedAsig,
                        onExpandedChange = { expandedAsig = !expandedAsig }
                    ) {
                        OutlinedTextField(
                            value = "${asigSeleccionada.codigo} - ${asigSeleccionada.nombre}",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Asignatura") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedAsig) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = expandedAsig,
                            onDismissRequest = { expandedAsig = false }
                        ) {
                            asignaturasDocente.forEach { asig ->
                                DropdownMenuItem(
                                    text = { Text("${asig.codigo} - ${asig.nombre}") },
                                    onClick = {
                                        asigSeleccionada = asig
                                        unidadSeleccionada = asig.unidades.first()
                                        expandedAsig = false
                                    }
                                )
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = expandedUnidad,
                        onExpandedChange = { expandedUnidad = !expandedUnidad }
                    ) {
                        OutlinedTextField(
                            value = unidadSeleccionada.nombre,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Unidad Temática") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedUnidad) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = expandedUnidad,
                            onDismissRequest = { expandedUnidad = false }
                        ) {
                            asigSeleccionada.unidades.forEach { unidad ->
                                DropdownMenuItem(
                                    text = { Text(unidad.nombre) },
                                    onClick = {
                                        unidadSeleccionada = unidad
                                        expandedUnidad = false
                                    }
                                )
                            }
                        }
                    }

                    Text("Tipo de Recurso", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        tiposMaterial.forEach { tipo ->
                            FilterChip(
                                selected = tipoSeleccionado == tipo,
                                onClick = { tipoSeleccionado = tipo },
                                label = { Text(tipo) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = tituloMaterial,
                        onValueChange = { tituloMaterial = it },
                        label = { Text("Título del Material") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = urlMaterial,
                        onValueChange = { urlMaterial = it },
                        label = { Text("Enlace o referencia (opcional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            if (tituloMaterial.isBlank()) {
                                Toast.makeText(context, "Ingresa un título para el material", Toast.LENGTH_SHORT).show()
                            } else {
                                val tituloFinal = tituloMaterial.trim()
                                val urlFinal = urlMaterial.trim()
                                scope.launch {
                                    AsignaturaMock.agregarMaterialOnline(
                                        asignaturaId = asigSeleccionada.id,
                                        unidadId = unidadSeleccionada.id,
                                        titulo = tituloFinal,
                                        tipo = tipoSeleccionado,
                                        url = urlFinal
                                    )
                                    NotificationHelper.mostrarNotificacion(
                                        context = context,
                                        titulo = "Nuevo Material Publicado",
                                        mensaje = "${asigSeleccionada.codigo}: $tituloFinal"
                                    )
                                    Toast.makeText(context, "Material publicado en Supabase", Toast.LENGTH_SHORT).show()
                                }
                                tituloMaterial = ""
                                urlMaterial = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Publicar Material")
                    }

                    Spacer(modifier = Modifier.height(72.dp))
                }
            }
        }
    }
}