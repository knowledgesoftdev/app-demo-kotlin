package com.brayandeveloper.tuyyojoyeria.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brayandeveloper.tuyyojoyeria.data.database.entities.ClienteEntity
import com.brayandeveloper.tuyyojoyeria.domain.repository.ClienteRepository
import com.brayandeveloper.tuyyojoyeria.domain.repository.ClienteResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ClienteUiState(
    val clientes: List<ClienteEntity> = emptyList(),
    val clientesFiltrados: List<ClienteEntity> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val mensajeExito: String? = null,
    val busqueda: String = "",
    val clienteSeleccionado: ClienteEntity? = null,
    val mostrarDialogoAgregar: Boolean = false,
    val mostrarDialogoEditar: Boolean = false,
    val mostrarDialogoEliminar: Boolean = false
)

data class ClienteFormState(
    val nombres: String = "",
    val apellidos: String = "",
    val dni: String = "",
    val direccion: String = "",
    val sexo: String = "",
    val celular: String = "",
    val telefono: String = "",
    val errores: Map<String, String> = emptyMap()
)

@HiltViewModel
class ClienteViewModel @Inject constructor(
    private val clienteRepository: ClienteRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(ClienteUiState())
    val uiState: StateFlow<ClienteUiState> = _uiState.asStateFlow()
    
    private val _formState = MutableStateFlow(ClienteFormState())
    val formState: StateFlow<ClienteFormState> = _formState.asStateFlow()
    
    init {
        cargarClientes()
    }
    
    private fun cargarClientes() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            
            clienteRepository.getAllClientes().collect { clientes ->
                _uiState.value = _uiState.value.copy(
                    clientes = clientes,
                    clientesFiltrados = if (_uiState.value.busqueda.isEmpty()) clientes else filtrarClientes(clientes, _uiState.value.busqueda),
                    isLoading = false
                )
            }
        }
    }
    
    fun buscarClientes(busqueda: String) {
        _uiState.value = _uiState.value.copy(busqueda = busqueda)
        
        if (busqueda.isEmpty()) {
            _uiState.value = _uiState.value.copy(clientesFiltrados = _uiState.value.clientes)
        } else {
            viewModelScope.launch {
                try {
                    val clientesFiltrados = clienteRepository.buscarClientes(busqueda)
                    _uiState.value = _uiState.value.copy(clientesFiltrados = clientesFiltrados)
                } catch (e: Exception) {
                    _uiState.value = _uiState.value.copy(
                        error = "Error al buscar clientes: ${e.message}"
                    )
                }
            }
        }
    }
    
    private fun filtrarClientes(clientes: List<ClienteEntity>, busqueda: String): List<ClienteEntity> {
        val busquedaLower = busqueda.lowercase()
        return clientes.filter {
            it.nombres.lowercase().contains(busquedaLower) ||
            it.apellidos.lowercase().contains(busquedaLower) ||
            it.dni.contains(busquedaLower) ||
            it.clienteId.lowercase().contains(busquedaLower)
        }
    }
    
    // Funciones para manejar formularios
    fun actualizarFormulario(
        nombres: String = _formState.value.nombres,
        apellidos: String = _formState.value.apellidos,
        dni: String = _formState.value.dni,
        direccion: String = _formState.value.direccion,
        sexo: String = _formState.value.sexo,
        celular: String = _formState.value.celular,
        telefono: String = _formState.value.telefono
    ) {
        _formState.value = _formState.value.copy(
            nombres = nombres,
            apellidos = apellidos,
            dni = dni,
            direccion = direccion,
            sexo = sexo,
            celular = celular,
            telefono = telefono,
            errores = emptyMap()
        )
    }
    
    private fun validarFormulario(): Map<String, String> {
        val errores = mutableMapOf<String, String>()
        val form = _formState.value
        
        if (form.nombres.isBlank()) {
            errores["nombres"] = "Los nombres son obligatorios"
        }
        
        if (form.apellidos.isBlank()) {
            errores["apellidos"] = "Los apellidos son obligatorios"
        }
        
        if (form.dni.isBlank()) {
            errores["dni"] = "El DNI es obligatorio"
        } else if (form.dni.length != 8 || !form.dni.all { it.isDigit() }) {
            errores["dni"] = "El DNI debe tener 8 dígitos"
        }
        
        if (form.direccion.isBlank()) {
            errores["direccion"] = "La dirección es obligatoria"
        }
        
        if (form.sexo.isBlank()) {
            errores["sexo"] = "El sexo es obligatorio"
        }
        
        if (form.celular.isBlank()) {
            errores["celular"] = "El celular es obligatorio"
        } else if (form.celular.length != 9 || !form.celular.all { it.isDigit() }) {
            errores["celular"] = "El celular debe tener 9 dígitos"
        }
        
        return errores
    }
    
    fun guardarCliente() {
        val errores = validarFormulario()
        if (errores.isNotEmpty()) {
            _formState.value = _formState.value.copy(errores = errores)
            return
        }
        
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            
            val form = _formState.value
            val resultado = clienteRepository.insertarCliente(
                nombres = form.nombres,
                apellidos = form.apellidos,
                dni = form.dni,
                direccion = form.direccion,
                sexo = form.sexo,
                celular = form.celular,
                telefono = form.telefono.ifBlank { null }
            )
            
            when (resultado) {
                is ClienteResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        mensajeExito = "Cliente guardado exitosamente",
                        mostrarDialogoAgregar = false
                    )
                    limpiarFormulario()
                }
                is ClienteResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = resultado.message
                    )
                }
            }
        }
    }
    
    fun editarCliente() {
        val cliente = _uiState.value.clienteSeleccionado ?: return
        
        val errores = validarFormulario()
        if (errores.isNotEmpty()) {
            _formState.value = _formState.value.copy(errores = errores)
            return
        }
        
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            
            val form = _formState.value
            val resultado = clienteRepository.actualizarCliente(
                clienteId = cliente.clienteId,
                nombres = form.nombres,
                apellidos = form.apellidos,
                dni = form.dni,
                direccion = form.direccion,
                sexo = form.sexo,
                celular = form.celular,
                telefono = form.telefono.ifBlank { null }
            )
            
            when (resultado) {
                is ClienteResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        mensajeExito = "Cliente editado exitosamente",
                        mostrarDialogoEditar = false,
                        clienteSeleccionado = null
                    )
                    limpiarFormulario()
                }
                is ClienteResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = resultado.message
                    )
                }
            }
        }
    }
    
    fun eliminarCliente() {
        val cliente = _uiState.value.clienteSeleccionado ?: return
        
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            
            val resultado = clienteRepository.eliminarCliente(cliente.clienteId)
            
            when (resultado) {
                is ClienteResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        mensajeExito = "Cliente eliminado exitosamente",
                        mostrarDialogoEliminar = false,
                        clienteSeleccionado = null
                    )
                }
                is ClienteResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = resultado.message
                    )
                }
            }
        }
    }
    
    // Funciones para manejar diálogos
    fun mostrarDialogoAgregar() {
        limpiarFormulario()
        _uiState.value = _uiState.value.copy(mostrarDialogoAgregar = true)
    }
    
    fun mostrarDialogoEditar(cliente: ClienteEntity) {
        _uiState.value = _uiState.value.copy(
            clienteSeleccionado = cliente,
            mostrarDialogoEditar = true
        )
        
        _formState.value = ClienteFormState(
            nombres = cliente.nombres,
            apellidos = cliente.apellidos,
            dni = cliente.dni,
            direccion = cliente.direccion,
            sexo = cliente.sexo,
            celular = cliente.celular,
            telefono = cliente.telefono ?: ""
        )
    }
    
    fun mostrarDialogoEliminar(cliente: ClienteEntity) {
        _uiState.value = _uiState.value.copy(
            clienteSeleccionado = cliente,
            mostrarDialogoEliminar = true
        )
    }
    
    fun cerrarDialogos() {
        _uiState.value = _uiState.value.copy(
            mostrarDialogoAgregar = false,
            mostrarDialogoEditar = false,
            mostrarDialogoEliminar = false,
            clienteSeleccionado = null
        )
        limpiarFormulario()
    }
    
    private fun limpiarFormulario() {
        _formState.value = ClienteFormState()
    }
    
    fun limpiarError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
    
    fun limpiarMensajeExito() {
        _uiState.value = _uiState.value.copy(mensajeExito = null)
    }
    
    // Métodos de sincronización con Firebase
    fun sincronizarConFirebase() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            try {
                val result = clienteRepository.syncClientesFromFirebase()
                
                if (result.isSuccess) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        mensajeExito = "Sincronización con Firebase completada exitosamente"
                    )
                    // Recargar clientes después de la sincronización
                    cargarClientes()
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Error en la sincronización: ${result.exceptionOrNull()?.message}"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "Error inesperado en la sincronización: ${e.message}"
                )
            }
        }
    }
    
    fun forzarSincronizacionCliente(cliente: ClienteEntity) {
        viewModelScope.launch {
            try {
                val result = clienteRepository.syncClienteToFirebase(cliente)
                
                if (result.isSuccess) {
                    _uiState.value = _uiState.value.copy(
                        mensajeExito = "Cliente ${cliente.clienteId} sincronizado con Firebase"
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        error = "Error al sincronizar cliente: ${result.exceptionOrNull()?.message}"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Error inesperado: ${e.message}"
                )
            }
        }
    }
}