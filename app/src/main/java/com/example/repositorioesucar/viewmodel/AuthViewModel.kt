package com.example.repositorioesucar.viewmodel

import android.app.Application
import android.util.Log
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.repositorioesucar.data.local.AppDatabase
import com.example.repositorioesucar.data.local.UserEntity
import com.example.repositorioesucar.data.remote.SupabaseClient
import com.example.repositorioesucar.model.AsignaturaMock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject

data class AuthUiState(
    val correo: String = "",
    val clave: String = "",
    val nombre: String = "",
    val rol: String = "ESTUDIANTE",
    val usuarioLogueado: UserEntity? = null,
    val mensajeError: String? = null,
    val estaCargando: Boolean = false
)

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    private val userDao = AppDatabase.getDatabase(application).userDao()

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState

    fun onCorreoChange(valor: String) = _uiState.update { it.copy(correo = valor, mensajeError = null) }
    fun onClaveChange(valor: String) = _uiState.update { it.copy(clave = valor, mensajeError = null) }
    fun onNombreChange(valor: String) = _uiState.update { it.copy(nombre = valor, mensajeError = null) }
    fun onRolChange(valor: String) = _uiState.update { it.copy(rol = valor) }

    fun limpiarCampos() {
        _uiState.update { AuthUiState() }
    }

    fun login(onSuccess: (String, String) -> Unit) {
        val correo = _uiState.value.correo.trim().lowercase()
        val clave = _uiState.value.clave.trim()
        val rolSeleccionado = _uiState.value.rol

        if (correo.isEmpty() || clave.isEmpty()) {
            _uiState.update { it.copy(mensajeError = "Por favor completa todos los campos") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(estaCargando = true, mensajeError = null) }

            // 1. Intentar validar en Supabase (Backend Online)
            var user: UserEntity? = null
            try {
                val res = SupabaseClient.obtener(
                    "usuarios",
                    "correo=eq.$correo&clave=eq.$clave&select=*"
                )
                if (res.length() > 0) {
                    val obj = res.getJSONObject(0)
                    user = UserEntity(
                        nombre = obj.optString("nombre", "Usuario"),
                        correo = obj.optString("correo", correo),
                        clave = obj.optString("clave", clave),
                        rol = obj.optString("rol", rolSeleccionado)
                    )
                    // Sincronizar en Room para acceso offline
                    if (userDao.login(correo, clave) == null) {
                        userDao.registrarUsuario(user)
                    }
                }
            } catch (e: Exception) {
                Log.e("SUPABASE", "Error al iniciar sesión: ${e.message}", e)
            }

            // 2. Respaldo local en Room (por ejemplo, admin@esucar.cl o modo offline)
            if (user == null) {
                user = userDao.login(correo, clave)
            }

            if (user != null) {
                val esAdmin = user.rol.equals("ADMIN", ignoreCase = true)
                if (esAdmin || user.rol.equals(rolSeleccionado, ignoreCase = true)) {
                    AsignaturaMock.correoActual = user.correo
                    AsignaturaMock.cargarDesdeSupabase(user.correo)
                    _uiState.update { it.copy(usuarioLogueado = user, estaCargando = false, mensajeError = null) }
                    onSuccess(user.correo, user.rol)
                } else {
                    val perfilReal = if (user.rol.equals("DOCENTE", ignoreCase = true)) "Docente" else "Alumno"
                    _uiState.update {
                        it.copy(
                            mensajeError = "Esta cuenta pertenece a un perfil de $perfilReal",
                            estaCargando = false
                        )
                    }
                }
            } else {
                _uiState.update { it.copy(mensajeError = "Correo o contraseña incorrectos", estaCargando = false) }
            }
        }
    }

    fun registrar(onSuccess: () -> Unit) {
        val nombre = _uiState.value.nombre.trim()
        val correo = _uiState.value.correo.trim().lowercase()
        val clave = _uiState.value.clave.trim()
        val rolSeleccionado = _uiState.value.rol

        if (nombre.isEmpty() || correo.isEmpty() || clave.isEmpty()) {
            _uiState.update { it.copy(mensajeError = "Todos los campos son obligatorios") }
            return
        }

        if (!correo.contains("@")) {
            _uiState.update { it.copy(mensajeError = "El correo debe incluir un '@'") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(estaCargando = true, mensajeError = null) }

            // 1. Guardar en Supabase (Backend Online)
            try {
                val datos = JSONObject()
                    .put("nombre", nombre)
                    .put("correo", correo)
                    .put("clave", clave)
                    .put("rol", rolSeleccionado)
                SupabaseClient.insertar("usuarios", datos)
                Toast.makeText(
                    getApplication(),
                    "Guardado en Supabase OK",
                    Toast.LENGTH_LONG
                ).show()
            } catch (e: Exception) {
                Log.e("SUPABASE", "Error al registrar: ${e.message}", e)
                Toast.makeText(
                    getApplication(),
                    "Error Supabase: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }

            // 2. Guardar también en Room
            val nuevo = UserEntity(
                nombre = nombre,
                correo = correo,
                clave = clave,
                rol = rolSeleccionado
            )
            userDao.registrarUsuario(nuevo)
            _uiState.update { AuthUiState() }
            onSuccess()
        }
    }
}