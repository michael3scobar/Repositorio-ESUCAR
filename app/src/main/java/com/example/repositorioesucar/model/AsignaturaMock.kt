package com.example.repositorioesucar.model

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import com.example.repositorioesucar.data.remote.SupabaseClient
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ConsultaOnline(
    val id: Int,
    val asignaturaId: Int,
    val alumnoNombre: String,
    val correoAlumno: String,
    val asunto: String,
    val mensaje: String,
    val respuesta: String? = null,
    val fecha: String = ""
)

object AsignaturaMock {
    var correoActual: String = ""
    var asignaturaConsultaSeleccionadaId: Int? = null

    val listaAsignaturas = mutableStateListOf(
        // SEMESTRE 1 (6 Asignaturas)
        Asignatura(1, "ADM-101", "Administración Policial I", 1, "Administración", generarUnidades(1)),
        Asignatura(2, "DER-101", "Derecho Procesal Penal I", 1, "Jurídica", generarUnidades(2)),
        Asignatura(3, "ETI-101", "Ética y Doctrina Institucional", 1, "Doctrinaria", generarUnidades(3)),
        Asignatura(4, "LID-101", "Liderazgo Operativo", 1, "Operativa", generarUnidades(4)),
        Asignatura(5, "MET-101", "Metodología de la Investigación Policial", 1, "Investigación", generarUnidades(5)),
        Asignatura(6, "TIC-101", "Tecnologías de la Información Policial", 1, "Tecnológica", generarUnidades(6)),

        // SEMESTRE 2 (6 Asignaturas)
        Asignatura(7, "ADM-201", "Administración de Recursos Logísticos", 2, "Administración", generarUnidades(7)),
        Asignatura(8, "DER-201", "Derechos Humanos Aplicados a la Función", 2, "Jurídica", generarUnidades(8)),
        Asignatura(9, "OPE-201", "Tácticas Policiales de Intervención", 2, "Operativa", generarUnidades(9)),
        Asignatura(10, "CRI-201", "Criminología y Control del Delito", 2, "Investigación", generarUnidades(10)),
        Asignatura(11, "SEG-201", "Seguridad Pública y Comunitaria", 2, "Operativa", generarUnidades(11)),
        Asignatura(12, "COM-201", "Comunicación Estratégica Institucional", 2, "Doctrinaria", generarUnidades(12)),

        // SEMESTRE 3 (6 Asignaturas)
        Asignatura(13, "PER-301", "Gestión de Personal Policial", 3, "Administración", generarUnidades(13)),
        Asignatura(14, "DER-301", "Derecho Administrativo Policial", 3, "Jurídica", generarUnidades(14)),
        Asignatura(15, "INT-301", "Inteligencia Policial Básica", 3, "Investigación", generarUnidades(15)),
        Asignatura(16, "PRO-301", "Procedimientos Policiales Complejos", 3, "Operativa", generarUnidades(16)),
        Asignatura(17, "TRA-301", "Investigación de Accidentes de Tránsito", 3, "Técnica", generarUnidades(17)),
        Asignatura(18, "ANA-301", "Análisis Criminal y Georreferenciación", 3, "Tecnológica", generarUnidades(18)),

        // SEMESTRE 4 (6 Asignaturas)
        Asignatura(19, "PLA-401", "Planificación Operativa y Mando", 4, "Operativa", generarUnidades(19)),
        Asignatura(20, "AUD-401", "Control de Gestión y Auditoría Policial", 4, "Administración", generarUnidades(20)),
        Asignatura(21, "CRI-401", "Criminalística de Campo", 4, "Investigación", generarUnidades(21)),
        Asignatura(22, "GES-401", "Gestión del Riesgo y Desastres", 4, "Operativa", generarUnidades(22)),
        Asignatura(23, "RES-401", "Resolución de Conflictos y Negociación", 4, "Doctrinaria", generarUnidades(23)),
        Asignatura(24, "PRO-401", "Seminario de Integración Profesional", 4, "Investigación", generarUnidades(24))
    )

    val materialesEstudiados = mutableStateListOf<Int>()
    val materialesDescargados = mutableStateListOf<Int>()
    val respuestasConsultas = mutableStateMapOf<Int, String>()
    val listaConsultasOnline = mutableStateListOf<ConsultaOnline>()

    // ---------------- SINCRONIZACIÓN CON SUPABASE ----------------

    suspend fun cargarDesdeSupabase(correoAlumno: String = correoActual) {
        try {
            val mats = SupabaseClient.obtener("materiales", "select=*")
            for (i in 0 until mats.length()) {
                val obj = mats.getJSONObject(i)
                val idRemoto = obj.getInt("id") + 10000
                val asigId = obj.getInt("asignatura_id")
                val unidadId = obj.getInt("unidad_id")
                val titulo = obj.getString("titulo")
                val tipo = obj.getString("tipo")
                val url = obj.optString("url_recurso", "")
                agregarMaterialLocal(idRemoto, asigId, unidadId, titulo, tipo, url)
            }

            if (correoAlumno.isNotEmpty()) {
                val prog = SupabaseClient.obtener("progreso", "correo_alumno=eq.$correoAlumno&select=material_id")
                materialesEstudiados.clear()
                for (i in 0 until prog.length()) {
                    val matId = prog.getJSONObject(i).getInt("material_id")
                    if (!materialesEstudiados.contains(matId)) {
                        materialesEstudiados.add(matId)
                    }
                }
            }
        } catch (_: Exception) {}
    }

    suspend fun cargarConsultasPorAsignatura(asignaturaId: Int) {
        try {
            val res = SupabaseClient.obtener(
                "consultas",
                "asignatura_id=eq.$asignaturaId&select=*&order=id.desc"
            )
            listaConsultasOnline.removeAll { it.asignaturaId == asignaturaId }
            for (i in 0 until res.length()) {
                val obj = res.getJSONObject(i)
                val resp = if (obj.isNull("respuesta")) null else obj.optString("respuesta", "").ifBlank { null }
                val consulta = ConsultaOnline(
                    id = obj.getInt("id"),
                    asignaturaId = obj.optInt("asignatura_id", asignaturaId),
                    alumnoNombre = obj.optString("alumno_nombre", "Estudiante"),
                    correoAlumno = obj.optString("correo_alumno", ""),
                    asunto = obj.optString("asunto", ""),
                    mensaje = obj.optString("mensaje", ""),
                    respuesta = resp,
                    fecha = obj.optString("fecha", "")
                )
                listaConsultasOnline.add(consulta)
                if (resp != null) respuestasConsultas[consulta.id] = resp
            }
        } catch (_: Exception) {}
    }

    suspend fun enviarConsultaOnline(asignaturaId: Int, asunto: String, mensaje: String) {
        val correo = correoActual.ifEmpty { "estudiante@esucar.cl" }
        val nombre = correo.substringBefore("@").replaceFirstChar { it.uppercase() }
        val fechaHoy = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())

        var idFinal = (System.currentTimeMillis() % 100000).toInt()
        try {
            val datos = JSONObject()
                .put("asignatura_id", asignaturaId)
                .put("alumno_nombre", nombre)
                .put("correo_alumno", correo)
                .put("asunto", asunto)
                .put("mensaje", mensaje)
                .put("fecha", fechaHoy)
            val res = SupabaseClient.insertar("consultas", datos)
            if (res.length() > 0) {
                idFinal = res.getJSONObject(0).getInt("id")
            }
        } catch (_: Exception) {}

        listaConsultasOnline.add(
            0,
            ConsultaOnline(
                id = idFinal,
                asignaturaId = asignaturaId,
                alumnoNombre = nombre,
                correoAlumno = correo,
                asunto = asunto,
                mensaje = mensaje,
                respuesta = null,
                fecha = fechaHoy
            )
        )
    }

    suspend fun responderConsultaOnline(consultaId: Int, respuesta: String) {
        respuestasConsultas[consultaId] = respuesta
        val idx = listaConsultasOnline.indexOfFirst { it.id == consultaId }
        if (idx != -1) {
            listaConsultasOnline[idx] = listaConsultasOnline[idx].copy(respuesta = respuesta)
        }
        try {
            val datos = JSONObject().put("respuesta", respuesta)
            SupabaseClient.actualizar("consultas", "id=eq.$consultaId", datos)
        } catch (_: Exception) {}
    }

    suspend fun agregarMaterialOnline(asignaturaId: Int, unidadId: Int, titulo: String, tipo: String, url: String) {
        var idFinal = (System.currentTimeMillis() % 100000).toInt()
        try {
            val datos = JSONObject()
                .put("asignatura_id", asignaturaId)
                .put("unidad_id", unidadId)
                .put("titulo", titulo)
                .put("tipo", tipo)
                .put("url_recurso", url)
            val res = SupabaseClient.insertar("materiales", datos)
            if (res.length() > 0) {
                idFinal = res.getJSONObject(0).getInt("id") + 10000
            }
        } catch (_: Exception) {}
        agregarMaterialLocal(idFinal, asignaturaId, unidadId, titulo, tipo, url)
    }

    private fun agregarMaterialLocal(id: Int, asignaturaId: Int, unidadId: Int, titulo: String, tipo: String, url: String) {
        val index = listaAsignaturas.indexOfFirst { it.id == asignaturaId }
        if (index != -1) {
            val asig = listaAsignaturas[index]
            val yaExiste = asig.unidades.any { u -> u.materiales.any { it.id == id } }
            if (yaExiste) return

            val nuevoMaterial = MaterialEstudio(id, asignaturaId, titulo, tipo, urlRecurso = url)
            val nuevasUnidades = asig.unidades.map { unidad ->
                if (unidad.id == unidadId) {
                    unidad.copy(materiales = unidad.materiales + nuevoMaterial)
                } else unidad
            }
            listaAsignaturas[index] = asig.copy(unidades = nuevasUnidades)
        }
    }

    suspend fun toggleEstudiadoOnline(materialId: Int) {
        val correo = correoActual.ifEmpty { "estudiante@esucar.cl" }
        if (materialesEstudiados.contains(materialId)) {
            materialesEstudiados.remove(materialId)
            try {
                SupabaseClient.borrar("progreso", "correo_alumno=eq.$correo&material_id=eq.$materialId")
            } catch (_: Exception) {}
        } else {
            materialesEstudiados.add(materialId)
            try {
                val datos = JSONObject()
                    .put("correo_alumno", correo)
                    .put("material_id", materialId)
                SupabaseClient.insertar("progreso", datos)
            } catch (_: Exception) {}
        }
    }

    // ---------------- PERSISTENCIA OFFLINE EN EL TELÉFONO ----------------

    fun cargarDescargasOffline(context: Context) {
        val prefs = context.getSharedPreferences("esucar_offline", Context.MODE_PRIVATE)
        val guardados = prefs.getStringSet("ids_descargados", emptySet()) ?: emptySet()
        guardados.forEach { idStr ->
            val id = idStr.toIntOrNull()
            if (id != null && !materialesDescargados.contains(id)) {
                materialesDescargados.add(id)
            }
        }
    }

    fun guardarDescargaOffline(context: Context, materialId: Int) {
        if (!materialesDescargados.contains(materialId)) {
            materialesDescargados.add(materialId)
        }
        val prefs = context.getSharedPreferences("esucar_offline", Context.MODE_PRIVATE)
        val actual = prefs.getStringSet("ids_descargados", emptySet())?.toMutableSet() ?: mutableSetOf()
        actual.add(materialId.toString())
        prefs.edit().putStringSet("ids_descargados", actual).apply()
    }

    // ---------------- UTILIDADES ----------------

    fun totalMateriales(): Int {
        return listaAsignaturas.sumOf { asig -> asig.unidades.sumOf { it.materiales.size } }
    }

    fun resumenSemestre(semestre: Int): Pair<Int, Int> {
        val mats = listaAsignaturas
            .filter { it.semestre == semestre }
            .flatMap { it.unidades }
            .flatMap { it.materiales }
        val completados = mats.count { materialesEstudiados.contains(it.id) }
        return Pair(completados, mats.size)
    }

    private fun generarUnidades(asigId: Int): List<UnidadTematica> {
        return listOf(
            UnidadTematica(
                id = asigId * 10 + 1,
                nombre = "Unidad 1: Fundamentos y Conceptos Clave",
                descripcion = "Introducción doctrinaria y bases metodológicas de la asignatura.",
                materiales = listOf(
                    MaterialEstudio(asigId * 100 + 1, asigId, "Guía de Lectura Oficial", "PDF"),
                    MaterialEstudio(asigId * 100 + 2, asigId, "Presentación Magistral U1", "GUIA")
                )
            ),
            UnidadTematica(
                id = asigId * 10 + 2,
                nombre = "Unidad 2: Procedimientos Prácticos y Normativa",
                descripcion = "Aplicación operativa y estudio de casos reales en servicio.",
                materiales = listOf(
                    MaterialEstudio(asigId * 100 + 3, asigId, "Manual de Procedimientos", "PDF"),
                    MaterialEstudio(asigId * 100 + 4, asigId, "Cápsula Audiovisual Demostrativa", "VIDEO")
                )
            )
        )
    }
}