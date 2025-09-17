package com.brayandeveloper.tuyyojoyeria.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brayandeveloper.tuyyojoyeria.domain.repository.ClienteRepository
import com.brayandeveloper.tuyyojoyeria.domain.repository.ProductoRepository
import com.brayandeveloper.tuyyojoyeria.data.repository.CategoryRepository
import com.brayandeveloper.tuyyojoyeria.domain.repository.VentaRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SyncUiState(
    val isSyncing: Boolean = false,
    val syncMessage: String = "",
    val syncProgress: Float = 0f,
    val error: String? = null,
    val showSuccessMessage: Boolean = false
)

@HiltViewModel
class SyncViewModel @Inject constructor(
    private val clienteRepository: ClienteRepository,
    private val productoRepository: ProductoRepository,
    private val categoryRepository: CategoryRepository,
    private val ventaRepository: VentaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SyncUiState())
    val uiState: StateFlow<SyncUiState> = _uiState.asStateFlow()

    fun sincronizarTodo() {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(
                    isSyncing = true,
                    syncMessage = "Iniciando sincronización...",
                    syncProgress = 0f,
                    error = null
                )

                // Sincronizar categorías
            _uiState.value = _uiState.value.copy(
                syncMessage = "Sincronizando categorías...",
                syncProgress = 0.2f
            )
            categoryRepository.syncAllCategories().getOrThrow()

                // Sincronizar productos
                _uiState.value = _uiState.value.copy(
                    syncMessage = "Sincronizando productos...",
                    syncProgress = 0.4f
                )
                productoRepository.syncProductsFromFirebase()

                // Sincronizar clientes
                _uiState.value = _uiState.value.copy(
                    syncMessage = "Sincronizando clientes...",
                    syncProgress = 0.6f
                )
                clienteRepository.syncClientesFromFirebase()

                // Sincronizar ventas
                _uiState.value = _uiState.value.copy(
                    syncMessage = "Sincronizando ventas...",
                    syncProgress = 0.8f
                )
                ventaRepository.syncVentasFromFirebase()

                // Sincronizar detalles de ventas
                _uiState.value = _uiState.value.copy(
                    syncMessage = "Sincronizando detalles de ventas...",
                    syncProgress = 0.9f
                )
                ventaRepository.syncVentaDetallesFromFirebase()

                // Completado
                _uiState.value = _uiState.value.copy(
                isSyncing = false,
                syncMessage = "Sincronización completada exitosamente",
                syncProgress = 1.0f,
                showSuccessMessage = true
            )

                // Limpiar mensaje después de 3 segundos
                kotlinx.coroutines.delay(3000)
                _uiState.value = _uiState.value.copy(
                    syncMessage = "",
                    syncProgress = 0f
                )

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSyncing = false,
                    syncMessage = "",
                    syncProgress = 0f,
                    error = "Error en la sincronización: ${e.message}"
                )

                // Limpiar error después de 5 segundos
                kotlinx.coroutines.delay(5000)
                _uiState.value = _uiState.value.copy(error = null)
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
    
    fun clearSuccessMessage() {
        _uiState.value = _uiState.value.copy(showSuccessMessage = false)
    }
}