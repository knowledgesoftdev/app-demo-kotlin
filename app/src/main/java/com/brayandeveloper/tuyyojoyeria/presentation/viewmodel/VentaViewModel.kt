package com.brayandeveloper.tuyyojoyeria.presentation.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brayandeveloper.tuyyojoyeria.data.database.entities.ProductoEntity
import com.brayandeveloper.tuyyojoyeria.data.database.entities.ClienteEntity
import com.brayandeveloper.tuyyojoyeria.domain.model.*
import com.brayandeveloper.tuyyojoyeria.domain.repository.VentaRepository
import com.brayandeveloper.tuyyojoyeria.domain.repository.ClienteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class VentaViewModel @Inject constructor(
    private val ventaRepository: VentaRepository,
    private val clienteRepository: ClienteRepository
) : ViewModel() {
    
    // Estados de UI
    private val _uiState = MutableStateFlow(VentaUiState())
    val uiState: StateFlow<VentaUiState> = _uiState.asStateFlow()
    
    // Carrito de compras
    private val _carrito = MutableStateFlow(CarritoVenta())
    val carrito: StateFlow<CarritoVenta> = _carrito.asStateFlow()
    
    // Estado de búsqueda
    private val _busquedaState = MutableStateFlow(BusquedaState())
    val busquedaState: StateFlow<BusquedaState> = _busquedaState.asStateFlow()
    
    private val _ventasRecientes = MutableStateFlow<List<com.brayandeveloper.tuyyojoyeria.data.database.entities.VentaEntity>>(emptyList())
    val ventasRecientes: StateFlow<List<com.brayandeveloper.tuyyojoyeria.data.database.entities.VentaEntity>> = _ventasRecientes.asStateFlow()
    
    // Clientes disponibles
    val clientes: StateFlow<List<ClienteEntity>> = clienteRepository.getAllClientes()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    
    init {
        cargarDatosIniciales()
    }
    
    private fun cargarDatosIniciales() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = false)
        }
    }
    
    // Búsqueda de productos
    fun buscarProductos(query: String) {
        if (query.isBlank()) {
            _busquedaState.value = BusquedaState()
            return
        }
        
        viewModelScope.launch {
            _busquedaState.value = _busquedaState.value.copy(
                isSearching = true,
                error = null
            )
            
            try {
                val productos = ventaRepository.buscarProductosParaVenta(query)
                val tipoBusqueda = when {
                    query.matches(Regex("^(PU|CO|AR|DU|TR)\\d{4}$")) -> TipoBusqueda.CODIGO
                    query.contains("TuYYo") -> TipoBusqueda.QR
                    else -> TipoBusqueda.NOMBRE
                }
                
                val resultado = ResultadoBusqueda(
                    productos = productos,
                    tipoBusqueda = tipoBusqueda,
                    query = query
                )
                
                _busquedaState.value = _busquedaState.value.copy(
                    isSearching = false,
                    resultado = resultado,
                    query = query
                )
                
                // Si es un resultado único de QR o código, agregarlo automáticamente
                if (resultado.esResultadoUnico && 
                    (tipoBusqueda == TipoBusqueda.QR || tipoBusqueda == TipoBusqueda.CODIGO)) {
                    agregarProductoAlCarrito(productos.first())
                    limpiarBusqueda()
                }
                
            } catch (e: Exception) {
                _busquedaState.value = _busquedaState.value.copy(
                    isSearching = false,
                    error = e.message ?: "Error al buscar productos"
                )
            }
        }
    }
    
    fun limpiarBusqueda() {
        _busquedaState.value = BusquedaState()
    }
    
    // Gestión del carrito
    fun agregarProductoAlCarrito(producto: ProductoEntity, cantidad: Int = 1) {
        // Validar stock mínimo (no agregar productos con stock <= 3)
        if (producto.cantidadDisponible <= 3) {
            _uiState.value = _uiState.value.copy(
                error = "No se puede agregar este producto. Stock mínimo alcanzado (${producto.cantidadDisponible} unidades)"
            )
            return
        }
        
        if (producto.cantidadDisponible < cantidad) {
            _uiState.value = _uiState.value.copy(
                error = "Stock insuficiente. Disponible: ${producto.cantidadDisponible}"
            )
            return
        }
        
        val carritoActual = _carrito.value
        val productoEnCarrito = carritoActual.productos.find { it.producto.id == producto.id }
        val cantidadTotal = (productoEnCarrito?.cantidad ?: 0) + cantidad
        
        // Verificar que después de agregar no se exceda el stock mínimo
        val stockRestante = producto.cantidadDisponible - cantidadTotal
        if (stockRestante < 3) {
            _uiState.value = _uiState.value.copy(
                error = "No se puede agregar esa cantidad. Debe mantener stock mínimo de 3 unidades. Stock disponible para venta: ${producto.cantidadDisponible - 3}"
            )
            return
        }
        
        if (cantidadTotal > producto.cantidadDisponible) {
            _uiState.value = _uiState.value.copy(
                error = "No hay suficiente stock. Disponible: ${producto.cantidadDisponible}, en carrito: ${productoEnCarrito?.cantidad ?: 0}"
            )
            return
        }
        
        _carrito.value = carritoActual.agregarProducto(producto, cantidad)
        _uiState.value = _uiState.value.copy(error = null)
    }
    
    fun actualizarCantidadEnCarrito(productoId: Long, nuevaCantidad: Int) {
        val carritoActual = _carrito.value
        val producto = carritoActual.productos.find { it.producto.id == productoId }?.producto
        
        if (producto != null && nuevaCantidad > producto.cantidadDisponible) {
            _uiState.value = _uiState.value.copy(
                error = "Stock insuficiente. Disponible: ${producto.cantidadDisponible}"
            )
            return
        }
        
        _carrito.value = carritoActual.actualizarCantidad(productoId, nuevaCantidad)
        _uiState.value = _uiState.value.copy(error = null)
    }
    
    fun removerProductoDelCarrito(productoId: Long) {
        _carrito.value = _carrito.value.removerProducto(productoId)
    }
    
    fun limpiarCarrito() {
        _carrito.value = _carrito.value.limpiar()
    }
    
    fun cargarVentasRecientes(limite: Int = 20) {
        viewModelScope.launch {
            try {
                val ventas = ventaRepository.obtenerVentasRecientes(limite)
                _ventasRecientes.value = ventas
            } catch (e: Exception) {
                // Manejar error silenciosamente o mostrar mensaje
            }
        }
    }
    
    // Configuración de venta
    fun seleccionarCliente(cliente: ClienteEntity?) {
        Log.d("VentaViewModel", "Seleccionando cliente: ${cliente?.nombres} ${cliente?.apellidos}, ClienteId: ${cliente?.clienteId}")
        _carrito.value = _carrito.value.copy(clienteId = cliente?.clienteId)
        Log.d("VentaViewModel", "ClienteId en carrito actualizado: ${_carrito.value.clienteId}")
    }
    
    fun configurarVentaCredito(esCredito: Boolean) {
        _carrito.value = _carrito.value.copy(esCredito = esCredito)
    }
    
    fun aplicarDescuento(descuento: Double) {
        val descuentoValido = descuento.coerceIn(0.0, _carrito.value.subtotal)
        _carrito.value = _carrito.value.copy(descuento = descuentoValido)
    }
    
    fun actualizarObservaciones(observaciones: String) {
        _carrito.value = _carrito.value.copy(observaciones = observaciones)
    }
    
    // Procesar venta
    fun procesarVenta() {
        val carritoActual = _carrito.value
        
        Log.d("VentaViewModel", "Procesando venta con clienteId: ${carritoActual.clienteId}")
        Log.d("VentaViewModel", "Carrito completo: $carritoActual")
        
        if (carritoActual.estaVacio) {
            _uiState.value = _uiState.value.copy(
                error = "El carrito está vacío"
            )
            return
        }
        
        if (carritoActual.esCredito && carritoActual.clienteId == null) {
            _uiState.value = _uiState.value.copy(
                error = "Debe seleccionar un cliente para venta a crédito"
            )
            return
        }
        
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isProcessing = true,
                error = null
            )
            
            try {
                Log.d("VentaViewModel", "Llamando a crearVenta con clienteId: ${carritoActual.clienteId}")
                val resultado = ventaRepository.crearVenta(
                    clienteId = carritoActual.clienteId,
                    productos = carritoActual.productos,
                    esCredito = carritoActual.esCredito,
                    descuento = carritoActual.descuento,
                    observaciones = carritoActual.observaciones
                )
                
                resultado.fold(
                    onSuccess = { ventaId ->
                        _uiState.value = _uiState.value.copy(
                            isProcessing = false,
                            ventaCompletada = ventaId
                        )
                        limpiarCarrito()
                        limpiarBusqueda()
                    },
                    onFailure = { error ->
                        _uiState.value = _uiState.value.copy(
                            isProcessing = false,
                            error = error.message ?: "Error al procesar la venta"
                        )
                    }
                )
                
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isProcessing = false,
                    error = e.message ?: "Error inesperado"
                )
            }
        }
    }
    
    // Limpiar estados
    fun limpiarError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
    
    fun limpiarVentaCompletada() {
        _uiState.value = _uiState.value.copy(ventaCompletada = null)
    }
    
    fun reiniciarVenta() {
        limpiarCarrito()
        limpiarBusqueda()
        limpiarError()
        limpiarVentaCompletada()
    }
    
    // Métodos de sincronización con Firebase
    fun sincronizarConFirebase() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            try {
                // Sincronizar ventas desde Firebase
                ventaRepository.syncVentasFromFirebase()
                
                // Sincronizar detalles de ventas desde Firebase
                ventaRepository.syncVentaDetallesFromFirebase()
                
                _uiState.value = _uiState.value.copy(
                    isLoading = false
                )
                
                // Recargar datos después de la sincronización
                cargarVentasRecientes()
                
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "Error en la sincronización: ${e.message}"
                )
            }
        }
    }
    
    fun forzarSincronizacionVenta(venta: com.brayandeveloper.tuyyojoyeria.data.database.entities.VentaEntity) {
        viewModelScope.launch {
            try {
                val result = ventaRepository.syncVentaToFirebase(venta)
                
                if (result.isFailure) {
                    _uiState.value = _uiState.value.copy(
                        error = "Error al sincronizar venta: ${result.exceptionOrNull()?.message}"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Error inesperado: ${e.message}"
                )
            }
        }
    }
    
    // Procesar código QR escaneado
    fun procesarCodigoQR(codigoQR: String) {
        // Usar la función de búsqueda existente que ya maneja códigos QR
        buscarProductos(codigoQR)
    }
}

// Estados de UI
data class VentaUiState(
    val isLoading: Boolean = true,
    val isProcessing: Boolean = false,
    val error: String? = null,
    val ventaCompletada: Long? = null
)

data class BusquedaState(
    val query: String = "",
    val isSearching: Boolean = false,
    val resultado: ResultadoBusqueda? = null,
    val error: String? = null
) {
    val hayResultados: Boolean get() = resultado?.hayResultados == true
    val esResultadoUnico: Boolean get() = resultado?.esResultadoUnico == true
}