package com.example.repositorioesucar.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object SupabaseClient {

    suspend fun obtener(tabla: String, query: String = "select=*"): JSONArray = withContext(Dispatchers.IO) {
        val resp = peticion("GET", "/rest/v1/$tabla?$query")
        if (resp.isBlank()) JSONArray() else JSONArray(resp)
    }

    suspend fun insertar(tabla: String, datos: JSONObject): JSONArray = withContext(Dispatchers.IO) {
        val resp = peticion("POST", "/rest/v1/$tabla", datos.toString(), mapOf("Prefer" to "return=representation"))
        if (resp.isBlank()) JSONArray() else JSONArray(resp)
    }

    suspend fun actualizar(tabla: String, filtro: String, datos: JSONObject) = withContext(Dispatchers.IO) {
        peticion("PATCH", "/rest/v1/$tabla?$filtro", datos.toString())
    }

    suspend fun borrar(tabla: String, filtro: String) = withContext(Dispatchers.IO) {
        peticion("DELETE", "/rest/v1/$tabla?$filtro")
    }

    private fun peticion(
        metodo: String,
        ruta: String,
        cuerpo: String? = null,
        headersExtra: Map<String, String> = emptyMap()
    ): String {
        val con = URL(SupabaseConfig.URL + ruta).openConnection() as HttpURLConnection
        return try {
            con.requestMethod = metodo
            con.connectTimeout = 30000
            con.readTimeout = 30000
            con.setRequestProperty("apikey", SupabaseConfig.CLAVE_PUBLICA)
            con.setRequestProperty("Authorization", "Bearer ${SupabaseConfig.CLAVE_PUBLICA}")
            con.setRequestProperty("Accept", "application/json")
            headersExtra.forEach { (k, v) -> con.setRequestProperty(k, v) }

            if (cuerpo != null) {
                con.doOutput = true
                con.setRequestProperty("Content-Type", "application/json")
                con.outputStream.use { it.write(cuerpo.toByteArray(Charsets.UTF_8)) }
            }

            val codigo = con.responseCode
            val stream = if (codigo in 200..299) con.inputStream else con.errorStream
            val texto = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            if (codigo !in 200..299) throw Exception("Error HTTP $codigo: $texto")
            texto
        } finally {
            con.disconnect()
        }
    }
}