package com.brayandeveloper.tuyyojoyeria.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brayandeveloper.tuyyojoyeria.domain.repository.ReportRepository
import com.brayandeveloper.tuyyojoyeria.domain.repository.ProductoVendido
import com.brayandeveloper.tuyyojoyeria.domain.repository.VentasPorPeriodo
import com.brayandeveloper.tuyyojoyeria.domain.repository.ResumenFinanciero
import com.brayandeveloper.tuyyojoyeria.domain.repository.ClienteDeudor
import com.brayandeveloper.tuyyojoyeria.data.database.entities.ProductoEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DashboardUiState(
    val resumenFinanciero: ResumenFinanciero? = null,
    val productosMasVendidos: List<ProductoVendido> = emptyList(),
    val productosStockBajo: List<ProductoEntity> = emptyList(),
    val ventasPorPeriodo: List<VentasPorPeriodo> = emptyList(),
    val clientesDeudores: List<ClienteDeudor> = emptyList(),
    val estadisticasGenerales: Map<String, Any> = emptyMap(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val periodoSeleccionado: Int = 30 // días
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val reportRepository: ReportRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()
    
    // Flow de productos con stock bajo en tiempo real
    val productosStockBajo: StateFlow<List<ProductoEntity>> = reportRepository
        .getProductosStockBajo()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    
    init {
        cargarDatosDashboard()
        observarProductosStockBajo()
    }
    
    private fun cargarDatosDashboard() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            try {
                // Cargar todos los datos en paralelo
                val resumenFinanciero = reportRepository.getResumenFinanciero()
                val productosMasVendidos = reportRepository.getProductosMasVendidos()
                val ventasPorPeriodo = reportRepository.getVentasPorPeriodo(_uiState.value.periodoSeleccionado)
                val clientesDeudores = reportRepository.getClientesConMasDeudas()
                val estadisticasGenerales = reportRepository.getEstadisticasGenerales()
                
                _uiState.value = _uiState.value.copy(
                    resumenFinanciero = resumenFinanciero,
                    productosMasVendidos = productosMasVendidos,
                    ventasPorPeriodo = ventasPorPeriodo,
                    clientesDeudores = clientesDeudores,
                    estadisticasGenerales = estadisticasGenerales,
                    isLoading = false
                )
                
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Error al cargar datos del dashboard: ${e.message}",
                    isLoading = false
                )
            }
        }
    }
    
    private fun observarProductosStockBajo() {
        viewModelScope.launch {
            productosStockBajo.collect { productos ->
                _uiState.value = _uiState.value.copy(
                    productosStockBajo = productos
                )
            }
        }
    }
    
    fun cambiarPeriodo(nuevoPeriodo: Int) {
        if (nuevoPeriodo != _uiState.value.periodoSeleccionado) {
            _uiState.value = _uiState.value.copy(periodoSeleccionado = nuevoPeriodo)
            cargarVentasPorPeriodo(nuevoPeriodo)
        }
    }
    
    private fun cargarVentasPorPeriodo(periodo: Int) {
        viewModelScope.launch {
            try {
                val ventasPorPeriodo = reportRepository.getVentasPorPeriodo(periodo)
                _uiState.value = _uiState.value.copy(
                    ventasPorPeriodo = ventasPorPeriodo
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Error al cargar ventas por período: ${e.message}"
                )
            }
        }
    }
    
    fun refrescarDatos() {
        cargarDatosDashboard()
    }
    
    fun limpiarError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
    
    // Métodos para obtener datos específicos
    fun getVentasDelDia(): Double {
        return _uiState.value.resumenFinanciero?.ventasHoy ?: 0.0
    }
    
    fun getVentasDeLaSemana(): Double {
        return _uiState.value.resumenFinanciero?.ventasSemana ?: 0.0
    }
    
    fun getVentasDelMes(): Double {
        return _uiState.value.resumenFinanciero?.ventasMes ?: 0.0
    }
    
    fun getDeudasPendientes(): Double {
        return _uiState.value.resumenFinanciero?.deudasPendientes ?: 0.0
    }
    
    fun getCantidadProductosStockBajo(): Int {
        return _uiState.value.productosStockBajo.size
    }
    
    fun getTotalProductos(): Int {
        return _uiState.value.estadisticasGenerales["totalProductos"] as? Int ?: 0
    }
    
    fun getTotalClientes(): Int {
        return _uiState.value.estadisticasGenerales["totalClientes"] as? Int ?: 0
    }
    
    fun getTotalVentas(): Int {
        return _uiState.value.estadisticasGenerales["totalVentas"] as? Int ?: 0
    }
    
    fun getVentasCredito(): Int {
        return _uiState.value.estadisticasGenerales["ventasCredito"] as? Int ?: 0
    }
}