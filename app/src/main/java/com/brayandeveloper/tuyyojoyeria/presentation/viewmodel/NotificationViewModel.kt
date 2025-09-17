package com.brayandeveloper.tuyyojoyeria.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brayandeveloper.tuyyojoyeria.domain.repository.NotificationRepository
import com.brayandeveloper.tuyyojoyeria.domain.repository.NotificationAlert
import com.brayandeveloper.tuyyojoyeria.domain.repository.AlertType
import com.brayandeveloper.tuyyojoyeria.domain.repository.AlertPriority
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NotificationUiState(
    val alertas: List<NotificationAlert> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val hayAlertasCriticas: Boolean = false,
    val resumenAlertas: Map<AlertType, Int> = emptyMap(),
    val mostrarNotificaciones: Boolean = false
)

data class AlertaUI(
    val id: String,
    val titulo: String,
    val mensaje: String,
    val tipo: AlertType,
    val prioridad: AlertPriority,
    val timestamp: Long,
    val icono: String,
    val color: String,
    val accion: String? = null
) {
    companion object {
        fun fromNotificationAlert(alert: NotificationAlert): AlertaUI {
            return AlertaUI(
                id = alert.id,
                titulo = alert.title,
                mensaje = alert.message,
                tipo = alert.type,
                prioridad = alert.priority,
                timestamp = alert.timestamp,
                icono = when (alert.type) {
                    AlertType.STOCK_BAJO -> "inventory"
                    AlertType.DEUDA_PROXIMA_VENCER -> "schedule"
                    AlertType.DEUDA_VENCIDA -> "warning"
                    AlertType.SISTEMA -> "info"
                },
                color = when (alert.priority) {
                    AlertPriority.LOW -> "#4CAF50"
                    AlertPriority.MEDIUM -> "#FF9800"
                    AlertPriority.HIGH -> "#F44336"
                    AlertPriority.CRITICAL -> "#D32F2F"
                },
                accion = when (alert.type) {
                    AlertType.STOCK_BAJO -> "Ver Inventario"
                    AlertType.DEUDA_PROXIMA_VENCER, AlertType.DEUDA_VENCIDA -> "Ver Créditos"
                    AlertType.SISTEMA -> null
                }
            )
        }
    }
}

@HiltViewModel
class NotificationViewModel @Inject constructor(
    private val notificationRepository: NotificationRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(NotificationUiState())
    val uiState: StateFlow<NotificationUiState> = _uiState.asStateFlow()
    
    // Flow de alertas en tiempo real
    val alertasEnTiempoReal: StateFlow<List<AlertaUI>> = notificationRepository
        .observarAlertas()
        .map { alertas -> alertas.map { AlertaUI.fromNotificationAlert(it) } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    
    // Contador de alertas críticas
    val contadorAlertasCriticas: StateFlow<Int> = alertasEnTiempoReal
        .map { alertas -> 
            alertas.count { it.prioridad == AlertPriority.HIGH || it.prioridad == AlertPriority.CRITICAL }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )
    
    init {
        cargarAlertas()
        observarAlertasEnTiempoReal()
    }
    
    private fun cargarAlertas() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            try {
                val alertas = notificationRepository.generarAlertas()
                val resumen = notificationRepository.getResumenAlertas()
                val hayAlertasCriticas = notificationRepository.hayAlertasCriticas()
                
                _uiState.value = _uiState.value.copy(
                    alertas = alertas,
                    resumenAlertas = resumen,
                    hayAlertasCriticas = hayAlertasCriticas,
                    isLoading = false
                )
                
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Error al cargar alertas: ${e.message}",
                    isLoading = false
                )
            }
        }
    }
    
    private fun observarAlertasEnTiempoReal() {
        viewModelScope.launch {
            notificationRepository.observarAlertas().collect { alertas ->
                _uiState.value = _uiState.value.copy(
                    alertas = alertas,
                    hayAlertasCriticas = alertas.any { 
                        it.priority == AlertPriority.HIGH || it.priority == AlertPriority.CRITICAL 
                    }
                )
            }
        }
    }
    
    fun enviarNotificacionesCriticas() {
        viewModelScope.launch {
            try {
                notificationRepository.enviarNotificacionesCriticas()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Error al enviar notificaciones: ${e.message}"
                )
            }
        }
    }
    
    fun marcarAlertaComoVista(alertaId: String) {
        viewModelScope.launch {
            try {
                notificationRepository.marcarAlertaComoVista(alertaId)
                cargarAlertas() // Recargar alertas
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Error al marcar alerta: ${e.message}"
                )
            }
        }
    }
    
    fun mostrarNotificaciones() {
        _uiState.value = _uiState.value.copy(mostrarNotificaciones = true)
    }
    
    fun ocultarNotificaciones() {
        _uiState.value = _uiState.value.copy(mostrarNotificaciones = false)
    }
    
    fun limpiarError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
    
    fun refrescarAlertas() {
        cargarAlertas()
    }
    
    // Métodos para obtener alertas por tipo
    fun getAlertasStockBajo(): List<AlertaUI> {
        return alertasEnTiempoReal.value.filter { it.tipo == AlertType.STOCK_BAJO }
    }
    
    fun getAlertasDeudas(): List<AlertaUI> {
        return alertasEnTiempoReal.value.filter { 
            it.tipo == AlertType.DEUDA_PROXIMA_VENCER || it.tipo == AlertType.DEUDA_VENCIDA 
        }
    }
    
    fun getAlertasPorPrioridad(prioridad: AlertPriority): List<AlertaUI> {
        return alertasEnTiempoReal.value.filter { it.prioridad == prioridad }
    }
    
    // Método para verificar si hay nuevas alertas
    fun hayNuevasAlertas(): Boolean {
        return contadorAlertasCriticas.value > 0
    }
    
    // Método para obtener el texto del resumen de alertas
    fun getTextoResumenAlertas(): String {
        val resumen = _uiState.value.resumenAlertas
        val partes = mutableListOf<String>()
        
        resumen[AlertType.STOCK_BAJO]?.let { cantidad ->
            if (cantidad > 0) partes.add("$cantidad productos con stock bajo")
        }
        
        resumen[AlertType.DEUDA_PROXIMA_VENCER]?.let { cantidad ->
            if (cantidad > 0) partes.add("$cantidad deudas próximas a vencer")
        }
        
        resumen[AlertType.DEUDA_VENCIDA]?.let { cantidad ->
            if (cantidad > 0) partes.add("$cantidad deudas vencidas")
        }
        
        return when {
            partes.isEmpty() -> "No hay alertas"
            partes.size == 1 -> partes.first()
            else -> partes.joinToString(", ")
        }
    }
}