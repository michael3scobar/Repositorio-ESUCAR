package com.example.repositorioesucar.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.repositorioesucar.model.AsignaturaMock
import com.example.repositorioesucar.ui.components.ProgressBarEstudio

@Composable
fun ProgresoContent(modifier: Modifier = Modifier) {
    val total = AsignaturaMock.totalMateriales()
    val completados = AsignaturaMock.materialesEstudiados.size

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        ProgressBarEstudio(completados = completados, total = total)
        Spacer(modifier = Modifier.height(24.dp))
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Resumen de Cumplimiento Académico",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))

                (1..4).forEach { sem ->
                    val (compSem, totSem) = AsignaturaMock.resumenSemestre(sem)
                    val pct = if (totSem > 0) (compSem * 100) / totSem else 0
                    Text(
                        text = "• Semestre $sem: $pct% completado ($compSem de $totSem recursos)",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgresoScreen(onNavigateBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mi Progreso Académico") },
                navigationIcon = { TextButton(onClick = onNavigateBack) { Text("← Volver") } }
            )
        }
    ) { padding ->
        ProgresoContent(modifier = Modifier.padding(padding))
    }
}