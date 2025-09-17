package com.brayandeveloper.tuyyojoyeria.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brayandeveloper.tuyyojoyeria.data.database.entities.AbonoEntity
import com.brayandeveloper.tuyyojoyeria.data.database.entities.VentaEntity
import com.brayandeveloper.tuyyojoyeria.data.database.entities.ClienteEntity
import com.brayandeveloper.tuyyojoyeria.domain.repository.AbonoRepository
import com.brayandeveloper.tuyyojoyeria.domain.repository.VentaRepository
import com.brayandeveloper.tuyyojoyeria.domain.repository.ClienteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class VentaCredito(
    val venta: VentaEntity,
    val cliente: ClienteEntity?,
    val totalAbonos: Double,
    val saldoPendiente: Double,
    val abonos: List<AbonoEntity>
)

data class CreditoUiState(
    val ventasCredito: List<VentaCredito> = emptyList(),
    val abonosRecientes: List<AbonoEntity> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val totalDeudas: Double = 0.0,
    val totalAbonos: Double = 0.0
)

@HiltViewModel
class CreditoViewModel @Inject constructor(
    private val abonoRepository: AbonoRepository,
    private val ventaRepository: VentaRepository,
    private val clienteRepository: ClienteRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(CreditoUiState())
    val uiState: StateFlow<CreditoUiState> = _uiState.asStateFlow()
    
    private val _selectedVenta = MutableStateFlow<VentaCredito?>(null)
    val selectedVenta: StateFlow<VentaCredito?> = _selectedVenta.asStateFlow()
    
    init {
        cargarVentasCredito()
        cargarAbonosRecientes()
    }
    
    fun cargarVentasCredito() {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true, error = null)
                
                // Obtener ventas a crédito (método de pago "CREDITO")
                val ventasCredito = ventaRepository.getVentasPorTipo("CREDITO")
                val ventasCreditoCompletas = mutableListOf<VentaCredito>()
                var totalDeudas = 0.0
                var totalAbonos = 0.0
                
                for (venta in ventasCredito) {
                    val cliente = venta.clienteId?.let { clienteRepository.getClienteById(it) }
                    val abonos = abonoRepository.getAbonosPorVenta(venta.id)
                    val totalAbonosVenta = abonos.sumOf { it.montoAbono }
                    val saldoPendiente = venta.totalVenta - totalAbonosVenta
                    
                    if (saldoPendiente > 0.01) { // Solo mostrar ventas con saldo pendiente
                        ventasCreditoCompletas.add(
                            VentaCredito(
                                venta = venta,
                                cliente = cliente,
                                totalAbonos = totalAbonosVenta,
                                saldoPendiente = saldoPendiente,
                                abonos = abonos
                            )
                        )
                        totalDeudas += saldoPendiente
                        totalAbonos += totalAbonosVenta
                    }
                }
                
                _uiState.value = _uiState.value.copy(
                    ventasCredito = ventasCreditoCompletas,
                    totalDeudas = totalDeudas,
                    totalAbonos = totalAbonos,
                    isLoading = false
                )
                
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Error al cargar ventas a crédito: ${e.message}",
                    isLoading = false
                )
            }
        }
    }
    
    fun cargarAbonosRecientes() {
        viewModelScope.launch {
            try {
                val fechaDesde = System.currentTimeMillis() - (30 * 24 * 60 * 60 * 1000L) // Últimos 30 días
                val abonos = abonoRepository.getAbonosPorPeriodo(fechaDesde, System.currentTimeMillis())
                
                _uiState.value = _uiState.value.copy(abonosRecientes = abonos)
                
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Error al cargar abonos recientes: ${e.message}"
                )
            }
        }
    }
    
    fun registrarAbono(
        ventaId: Long,
        montoAbono: Double,
        metodoPago: String,
        notas: String? = null
    ) {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true, error = null)
                
                val result = abonoRepository.registrarAbono(
                    ventaId = ventaId,
                    montoAbono = montoAbono,
                    metodoPago = metodoPago,
                    notas = notas
                )
                
                if (result.isSuccess) {
                    // Recargar datos
                    cargarVentasCredito()
                    cargarAbonosRecientes()
                    
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = null
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        error = "Error al registrar abono: ${result.exceptionOrNull()?.message}",
                        isLoading = false
                    )
                }
                
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Error al registrar abono: ${e.message}",
                    isLoading = false
                )
            }
        }
    }
    
    fun seleccionarVenta(ventaCredito: VentaCredito) {
        _selectedVenta.value = ventaCredito
    }
    
    fun limpiarSeleccion() {
        _selectedVenta.value = null
    }
    
    fun calcularSaldoPendiente(venta: VentaEntity, abonos: List<AbonoEntity>): Double {
        val totalAbonos = abonos.sumOf { it.montoAbono }
        return venta.totalVenta - totalAbonos
    }
    
    fun isVentaPagada(venta: VentaEntity, abonos: List<AbonoEntity>): Boolean {
        val saldoPendiente = calcularSaldoPendiente(venta, abonos)
        return saldoPendiente <= 0.01
    }
    
    fun filtrarVentasPorCliente(clienteId: Long) {
        viewModelScope.launch {
            try {
                val ventasFiltradas = _uiState.value.ventasCredito.filter { 
                    it.venta.clienteId == clienteId 
                }
                
                _uiState.value = _uiState.value.copy(
                    ventasCredito = ventasFiltradas
                )
                
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Error al filtrar ventas: ${e.message}"
                )
            }
        }
    }
    
    fun limpiarFiltros() {
        cargarVentasCredito()
    }
    
    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}