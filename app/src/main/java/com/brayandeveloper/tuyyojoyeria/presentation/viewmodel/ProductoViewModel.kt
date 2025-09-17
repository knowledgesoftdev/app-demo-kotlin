package com.brayandeveloper.tuyyojoyeria.presentation.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brayandeveloper.tuyyojoyeria.data.database.entities.ProductoEntity
import com.brayandeveloper.tuyyojoyeria.data.repository.CategoryRepository
import com.brayandeveloper.tuyyojoyeria.domain.model.ProductCategory
import com.brayandeveloper.tuyyojoyeria.domain.repository.ProductoRepository
import com.brayandeveloper.tuyyojoyeria.domain.service.QRCodeService
import com.brayandeveloper.tuyyojoyeria.presentation.model.CategoryUiModel
import com.brayandeveloper.tuyyojoyeria.utils.TextUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProductoUiState(
    val productos: List<ProductoEntity> = emptyList(),
    val productosStockBajo: List<ProductoEntity> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val successMessage: String? = null,
    val searchQuery: String = "",
    val filteredProductos: List<ProductoEntity> = emptyList(),
    val selectedCategory: ProductCategory? = null,
    val availableCategories: List<CategoryUiModel> = emptyList(),
    val qrScanResult: QRScanResult? = null
)

data class QRScanResult(
    val isSuccess: Boolean,
    val isError: Boolean,
    val message: String,
    val productCode: String? = null,
    val productName: String? = null,
    val requiresQuantityInput: Boolean = false
)

data class ProductoFormState(
    val nombre: String = "",
    val categoria: CategoryUiModel? = null,
    val cantidadDisponible: String = "",
    val precioCompra: String = "",
    val precioVenta: String = "",
    val imagenPath: String? = null,
    val codigoPersonalizado: String = "",
    val isEditing: Boolean = false,
    val productoId: Long? = null,
    val productId: String? = null, // ID de Firebase para edición
    val isValid: Boolean = false,
    val errors: Map<String, String> = emptyMap()
)

@HiltViewModel
class ProductoViewModel @Inject constructor(
    private val productoRepository: ProductoRepository,
    private val categoryRepository: CategoryRepository,
    private val qrCodeService: QRCodeService
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(ProductoUiState())
    val uiState: StateFlow<ProductoUiState> = _uiState.asStateFlow()
    
    private val _formState = MutableStateFlow(ProductoFormState())
    val formState: StateFlow<ProductoFormState> = _formState.asStateFlow()
    
    private val _operationResult = MutableStateFlow<Result<String>?>(null)
    val operationResult: StateFlow<Result<String>?> = _operationResult.asStateFlow()
    
    // Cache de categorías en memoria para evitar cargas repetidas
    private var cachedCategories: List<CategoryUiModel>? = null
    private var categoriesLastLoaded: Long = 0
    private val CATEGORIES_CACHE_DURATION = 5 * 60 * 1000L // 5 minutos
    
    init {
        syncAndLoadProductos()
        loadProductosStockBajo()
        loadCategories()
    }
    
    private fun syncAndLoadProductos() {
        viewModelScope.launch {
            // Cargar datos locales inmediatamente (carga perezosa)
            loadProductos()
            
            // Sincronizar en background sin bloquear la UI
            launch {
                try {
                    Log.d("ProductoViewModel", "Iniciando sincronización en background...")
                    productoRepository.syncProductsFromFirebase()
                    Log.d("ProductoViewModel", "Sincronización de productos completada en background")
                    
                    // Los datos se actualizarán automáticamente por el Flow de Room
                } catch (e: Exception) {
                    Log.e("ProductoViewModel", "Error en sincronización de productos en background", e)
                }
            }
        }
    }
    
    private fun loadProductos() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                productoRepository.getAllProductos().collect { productos ->
                    _uiState.value = _uiState.value.copy(
                        productos = productos,
                        filteredProductos = filterProductos(productos),
                        isLoading = false,
                        error = null
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Error desconocido"
                )
            }
        }
    }
    
    private fun loadProductosStockBajo() {
        viewModelScope.launch {
            try {
                productoRepository.getProductosStockBajo().collect { productos ->
                    _uiState.value = _uiState.value.copy(
                        productosStockBajo = productos
                    )
                }
            } catch (e: Exception) {
                Log.e("ProductoViewModel", "Error cargando productos con stock bajo", e)
            }
        }
    }
    
    private fun loadCategories() {
        viewModelScope.launch {
            try {
                // Verificar si tenemos categorías en cache y si no han expirado
                val currentTime = System.currentTimeMillis()
                if (cachedCategories != null && (currentTime - categoriesLastLoaded) < CATEGORIES_CACHE_DURATION) {
                    _uiState.value = _uiState.value.copy(
                        availableCategories = cachedCategories!!
                    )
                    Log.d("ProductoViewModel", "Categorías cargadas desde cache: ${cachedCategories!!.size}")
                    return@launch
                }
                
                // Cargar desde base de datos si no hay cache o ha expirado
                val firebaseCategories = categoryRepository.getAllCategories()
                val dynamicCategories = firebaseCategories.map { CategoryUiModel.fromCategory(it) }
                
                // Actualizar cache
                cachedCategories = dynamicCategories
                categoriesLastLoaded = currentTime
                
                _uiState.value = _uiState.value.copy(
                    availableCategories = dynamicCategories
                )
                
                Log.d("ProductoViewModel", "Categorías cargadas desde base de datos y cacheadas: ${dynamicCategories.size}")
            } catch (e: Exception) {
                Log.e("ProductoViewModel", "Error cargando categorías", e)
                // En caso de error, usar cache si está disponible
                if (cachedCategories != null) {
                    _uiState.value = _uiState.value.copy(
                        availableCategories = cachedCategories!!
                    )
                    Log.d("ProductoViewModel", "Usando categorías desde cache debido a error")
                } else {
                    _uiState.value = _uiState.value.copy(
                        availableCategories = emptyList()
                    )
                }
            }
        }
    }
    
    fun searchProductos(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        
        if (query.isBlank()) {
            _uiState.value = _uiState.value.copy(
                filteredProductos = filterProductos(_uiState.value.productos)
            )
            return
        }
        
        viewModelScope.launch {
            try {
                val resultados = productoRepository.buscarProductos(query)
                _uiState.value = _uiState.value.copy(
                    filteredProductos = filterProductos(resultados)
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Error en la búsqueda: ${e.message}"
                )
            }
        }
    }
    
    fun filterByCategory(category: ProductCategory?) {
        _uiState.value = _uiState.value.copy(selectedCategory = category)
        
        val productos = if (_uiState.value.searchQuery.isBlank()) {
            _uiState.value.productos
        } else {
            // Si hay búsqueda activa, mantener los resultados de búsqueda
            _uiState.value.filteredProductos
        }
        
        _uiState.value = _uiState.value.copy(
            filteredProductos = filterProductos(productos)
        )
    }
    
    private fun filterProductos(productos: List<ProductoEntity>): List<ProductoEntity> {
        return productos.filter { producto ->
            _uiState.value.selectedCategory?.let { category ->
                Log.d("ProductoViewModel", "Filtrando - Categoría seleccionada: ${category.displayName} (${category.prefix})")
                Log.d("ProductoViewModel", "Producto: ${producto.nombre}, categoryId: '${producto.categoryId}'")
                Log.d("ProductoViewModel", "Categorías disponibles: ${_uiState.value.availableCategories.map { "'${it.name}' (${it.categoryId})" }}")
                
                // Buscar la categoría correspondiente en availableCategories que coincida con la seleccionada
                val categoryUiModel = _uiState.value.availableCategories.find { availableCategory ->
                    // Mapear el ProductCategory seleccionado al nombre de la categoría disponible
                    when (category) {
                        ProductCategory.ARETE -> availableCategory.name.lowercase().contains("arete")
                        ProductCategory.COLLAR -> availableCategory.name.lowercase().contains("collar")
                        ProductCategory.PULSERA -> availableCategory.name.lowercase().contains("pulsera")
                        ProductCategory.DUO -> availableCategory.name.lowercase().contains("duo") || availableCategory.name.lowercase().contains("dúo")
                        ProductCategory.TRIO -> availableCategory.name.lowercase().contains("trio") || availableCategory.name.lowercase().contains("trío")
                    }
                }
                
                Log.d("ProductoViewModel", "CategoryUiModel encontrado: ${categoryUiModel?.name} (${categoryUiModel?.categoryId})")
                
                val matches = categoryUiModel?.categoryId?.equals(producto.categoryId, ignoreCase = true) ?: false
                
                Log.d("ProductoViewModel", "¿Coincide? $matches")
                matches
            } ?: true
        }
    }
    
    // Form management
    fun updateFormField(field: String, value: String) {
        val currentState = _formState.value
        val newState = when (field) {
            "nombre" -> {
                // Permitir espacios normales, solo aplicar formateo al guardar
                currentState.copy(nombre = value)
            }
            "cantidadDisponible" -> currentState.copy(cantidadDisponible = value)
            "precioCompra" -> currentState.copy(precioCompra = value)
            "precioVenta" -> currentState.copy(precioVenta = value)
            "codigoPersonalizado" -> currentState.copy(codigoPersonalizado = value)
            else -> currentState
        }
        
        _formState.value = newState.copy(
            isValid = validateForm(newState),
            errors = getFormErrors(newState)
        )
    }
    
    fun updateCategoria(categoria: CategoryUiModel) {
        val newState = _formState.value.copy(categoria = categoria)
        _formState.value = newState.copy(
            isValid = validateForm(newState),
            errors = getFormErrors(newState)
        )
    }
    
    fun updateImagenPath(path: String?) {
        _formState.value = _formState.value.copy(imagenPath = path)
    }
    
    private fun validateForm(state: ProductoFormState): Boolean {
        return state.nombre.isNotBlank() &&
                state.categoria != null &&
                state.cantidadDisponible.toIntOrNull() != null &&
                state.cantidadDisponible.toInt() >= 0 &&
                state.precioCompra.toDoubleOrNull() != null &&
                state.precioCompra.toDouble() >= 0 &&
                state.precioVenta.toDoubleOrNull() != null &&
                state.precioVenta.toDouble() >= 0
    }
    
    private fun getFormErrors(state: ProductoFormState): Map<String, String> {
        val errors = mutableMapOf<String, String>()
        
        if (state.nombre.isBlank()) {
            errors["nombre"] = "El nombre es requerido"
        }
        
        if (state.categoria == null) {
            errors["categoria"] = "La categoría es requerida"
        }
        
        val cantidad = state.cantidadDisponible.toIntOrNull()
        if (cantidad == null) {
            errors["cantidadDisponible"] = "Cantidad inválida"
        } else if (cantidad < 0) {
            errors["cantidadDisponible"] = "La cantidad no puede ser negativa"
        }
        
        val precioCompra = state.precioCompra.toDoubleOrNull()
        if (precioCompra == null) {
            errors["precioCompra"] = "Precio de compra inválido"
        } else if (precioCompra < 0) {
            errors["precioCompra"] = "El precio no puede ser negativo"
        }
        
        val precioVenta = state.precioVenta.toDoubleOrNull()
        if (precioVenta == null) {
            errors["precioVenta"] = "Precio de venta inválido"
        } else if (precioVenta < 0) {
            errors["precioVenta"] = "El precio no puede ser negativo"
        }
        
        return errors
    }
    
    fun crearProducto() {
        val state = _formState.value
        if (!state.isValid) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)

            // Usar categoryId de Firebase directamente
            Log.d("ProductoViewModel", "Creando producto con categoryId: '${state.categoria!!.categoryId}', nombre categoria: '${state.categoria!!.name}'")

            val result = productoRepository.crearProducto(
                nombre = TextUtils.formatProductName(state.nombre),
                categoryId = state.categoria!!.categoryId, // Pasar categoryId directamente
                cantidadDisponible = state.cantidadDisponible.toInt(),
                precioCompra = state.precioCompra.toDouble(),
                precioVenta = state.precioVenta.toDouble(),
                imagenPath = state.imagenPath,
                codigoPersonalizado = state.codigoPersonalizado.takeIf { it.isNotBlank() }
            )
            
            _uiState.value = _uiState.value.copy(isLoading = false)
            
            if (result.isSuccess) {
                val producto = result.getOrNull()
                val mensaje = if (producto != null) {
                    "Producto '${producto.nombre}' agregado exitosamente"
                } else {
                    "Producto creado exitosamente"
                }
                _uiState.value = _uiState.value.copy(successMessage = mensaje)
                _operationResult.value = Result.success(mensaje)
                clearForm()
            } else {
                _uiState.value = _uiState.value.copy(error = result.exceptionOrNull()?.message ?: "Error desconocido")
                _operationResult.value = Result.failure(
                    result.exceptionOrNull() ?: Exception("Error desconocido")
                )
            }
        }
    }
    
    fun editarProducto(producto: ProductoEntity) {
        viewModelScope.launch {
            // Asegurar que las categorías estén cargadas usando cache
            if (_uiState.value.availableCategories.isEmpty()) {
                // Usar cache si está disponible
                if (cachedCategories != null) {
                    _uiState.value = _uiState.value.copy(
                        availableCategories = cachedCategories!!
                    )
                    Log.d("ProductoViewModel", "Categorías cargadas desde cache para edición: ${cachedCategories!!.size}")
                } else {
                    // Solo cargar desde base de datos si no hay cache
                    try {
                        val firebaseCategories = categoryRepository.getAllCategories()
                        val dynamicCategories = firebaseCategories.map { CategoryUiModel.fromCategory(it) }
                        
                        // Actualizar cache
                        cachedCategories = dynamicCategories
                        categoriesLastLoaded = System.currentTimeMillis()
                        
                        _uiState.value = _uiState.value.copy(
                            availableCategories = dynamicCategories
                        )
                        
                        Log.d("ProductoViewModel", "Categorías cargadas desde base de datos para edición: ${dynamicCategories.size}")
                    } catch (e: Exception) {
                        Log.e("ProductoViewModel", "Error cargando categorías para edición", e)
                        _uiState.value = _uiState.value.copy(
                            availableCategories = emptyList()
                        )
                    }
                }
            }
            
            // Buscar la categoría correspondiente en las categorías de la base de datos
            val categoriasDisponibles = _uiState.value.availableCategories
            
            val categoria = categoriasDisponibles.find { 
                // Buscar por categoryId que coincida con el almacenado en la base de datos
                it.categoryId.equals(producto.categoryId, ignoreCase = true)
            } ?: categoriasDisponibles.find {
                // Buscar por prefijo del código del producto si existe
                producto.codigo.isNotBlank() && producto.codigo.length >= 2 && 
                it.categoryId.equals(producto.codigo.substring(0, 2), ignoreCase = true)
            }
            
            Log.d("ProductoViewModel", "Editando producto: ${producto.nombre}, categoryId almacenado: '${producto.categoryId}', categoría encontrada: ${categoria?.name}")
            Log.d("ProductoViewModel", "Categorías disponibles: ${categoriasDisponibles.map { "'${it.name}' (${it.categoryId})" }}")
            
            // Si no se encuentra, usar la primera categoría disponible como fallback
            val categoriaFallback = categoria ?: categoriasDisponibles.firstOrNull()
            
            Log.d("ProductoViewModel", "Categoría final seleccionada: ${categoriaFallback?.name}")
            
            val categoriaFinal = categoriaFallback
            
            _formState.value = ProductoFormState(
                nombre = producto.nombre,
                categoria = categoriaFinal,
                cantidadDisponible = producto.cantidadDisponible.toString(),
                precioCompra = producto.precioCompra.toString(),
                precioVenta = producto.precioVenta.toString(),
                imagenPath = producto.imagenPath,
                codigoPersonalizado = producto.codigo,
                isEditing = true,
                productoId = producto.id,
                productId = producto.productId, // Guardar el productId de Firebase
                isValid = true
            )
        }
    }
    
    fun actualizarProducto() {
        val state = _formState.value
        if (!state.isValid || !state.isEditing || state.productId.isNullOrBlank()) return
        
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            
            Log.d("ProductoViewModel", "Actualizando producto con ProductId: ${state.productId}")
            
            // Buscar producto por productId de Firebase
            val productoActual = productoRepository.getProductoByProductId(state.productId!!)
            Log.d("ProductoViewModel", "Buscando producto con ProductId: ${state.productId}, encontrado: ${productoActual?.nombre ?: "null"}")
            
            if (productoActual != null) {
                val productoActualizado = productoActual.copy(
                    nombre = TextUtils.formatProductName(state.nombre),
                    categoryId = state.categoria!!.categoryId,
                    cantidadDisponible = state.cantidadDisponible.toInt(),
                    precioCompra = state.precioCompra.toDouble(),
                    precioVenta = state.precioVenta.toDouble(),
                    imagenPath = state.imagenPath
                )
                
                val result = productoRepository.actualizarProducto(productoActualizado)
                
                _uiState.value = _uiState.value.copy(isLoading = false)
                
                if (result.isSuccess) {
                    val mensaje = "Producto '${productoActualizado.nombre}' editado exitosamente"
                    _uiState.value = _uiState.value.copy(successMessage = mensaje)
                    _operationResult.value = Result.success(mensaje)
                } else {
                    _uiState.value = _uiState.value.copy(error = result.exceptionOrNull()?.message ?: "Error desconocido")
                    _operationResult.value = Result.failure(
                        result.exceptionOrNull() ?: Exception("Error desconocido")
                    )
                }
            } else {
                _uiState.value = _uiState.value.copy(isLoading = false, error = "Producto no encontrado con ProductId: ${state.productId}")
                _operationResult.value = Result.failure(Exception("Producto no encontrado con ProductId: ${state.productId}"))
            }
        }
    }
    
    fun eliminarProducto(producto: ProductoEntity) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            
            val productoNombre = producto.nombre
            val result = productoRepository.eliminarProducto(producto)
            
            _uiState.value = _uiState.value.copy(isLoading = false)
            
            if (result.isSuccess) {
                val mensaje = "Producto '$productoNombre' eliminado exitosamente"
                _uiState.value = _uiState.value.copy(successMessage = mensaje)
                _operationResult.value = Result.success(mensaje)
            } else {
                _uiState.value = _uiState.value.copy(error = result.exceptionOrNull()?.message ?: "Error desconocido")
                _operationResult.value = Result.failure(
                    result.exceptionOrNull() ?: Exception("Error desconocido")
                )
            }
        }
    }
    
    fun clearForm() {
        _formState.value = ProductoFormState()
    }
    
    fun clearOperationResult() {
        _operationResult.value = null
    }
    
    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
    
    fun clearSuccessMessage() {
        _uiState.value = _uiState.value.copy(successMessage = null)
    }
    
    fun clearMessages() {
        _uiState.value = _uiState.value.copy(error = null, successMessage = null)
    }
    
    fun processScannedQR(qrContent: String) {
        viewModelScope.launch {
            try {
                Log.d("ProductoViewModel", "Procesando QR: $qrContent")
                
                // Primero verificar si es un QR válido de TuYYo Joyería
                val codigoProducto = if (qrCodeService.isValidTuYYoJoyeriaQR(qrContent)) {
                    // Extraer el código del producto del QR
                    val codigo = qrCodeService.extractProductCodeFromQR(qrContent)
                    Log.d("ProductoViewModel", "Código extraído del QR válido: $codigo")
                    codigo
                } else {
                    // Si no es un QR válido, usar el contenido directamente como código
                    Log.d("ProductoViewModel", "QR no válido, usando contenido directo: $qrContent")
                    qrContent
                }
                
                if (codigoProducto.isNullOrBlank()) {
                    Log.d("ProductoViewModel", "Código de producto vacío o nulo")
                    _uiState.value = _uiState.value.copy(
                        qrScanResult = QRScanResult(
                            isSuccess = false,
                            isError = true,
                            message = "Código QR inválido o vacío"
                        )
                    )
                    return@launch
                }
                
                Log.d("ProductoViewModel", "Buscando producto con código: $codigoProducto")
                // Buscar producto por código extraído
                val producto = productoRepository.getProductoByCodigo(codigoProducto)
                Log.d("ProductoViewModel", "Producto encontrado: ${producto?.nombre ?: "null"}")
                
                if (producto != null) {
                    // Producto encontrado, solicitar cantidad
                    val qrResult = QRScanResult(
                        isSuccess = true,
                        isError = false,
                        message = "Producto encontrado: ${producto.nombre}",
                        productCode = codigoProducto,
                        productName = producto.nombre,
                        requiresQuantityInput = true
                    )
                    Log.d("ProductoViewModel", "Estableciendo QRScanResult: isSuccess=${qrResult.isSuccess}, requiresQuantityInput=${qrResult.requiresQuantityInput}")
                    _uiState.value = _uiState.value.copy(qrScanResult = qrResult)
                } else {
                    _uiState.value = _uiState.value.copy(
                        qrScanResult = QRScanResult(
                            isSuccess = false,
                            isError = true,
                            message = "Producto no encontrado. Código: $codigoProducto"
                        )
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    qrScanResult = QRScanResult(
                        isSuccess = false,
                        isError = true,
                        message = "Error al procesar código QR: ${e.message}"
                    )
                )
            }
        }
    }
    
    fun processScannedQRWithQuantity(qrContent: String, quantity: Int) {
        viewModelScope.launch {
            try {
                Log.d("ProductoViewModel", "Procesando QR con cantidad: $qrContent, cantidad: $quantity")
                
                // Primero verificar si es un QR válido de TuYYo Joyería
                val codigoProducto = if (qrCodeService.isValidTuYYoJoyeriaQR(qrContent)) {
                    // Extraer el código del producto del QR
                    val codigo = qrCodeService.extractProductCodeFromQR(qrContent)
                    Log.d("ProductoViewModel", "Código extraído del QR válido: $codigo")
                    codigo
                } else {
                    // Si no es un QR válido, usar el contenido directamente como código
                    Log.d("ProductoViewModel", "QR no válido, usando contenido directo: $qrContent")
                    qrContent
                }
                
                if (codigoProducto.isNullOrBlank()) {
                    Log.d("ProductoViewModel", "Código de producto vacío o nulo")
                    _uiState.value = _uiState.value.copy(
                        qrScanResult = QRScanResult(
                            isSuccess = false,
                            isError = true,
                            message = "Código QR inválido o vacío"
                        )
                    )
                    return@launch
                }
                
                Log.d("ProductoViewModel", "Buscando producto con código: $codigoProducto")
                // Buscar producto por código extraído
                val producto = productoRepository.getProductoByCodigo(codigoProducto)
                Log.d("ProductoViewModel", "Producto encontrado: ${producto?.nombre ?: "null"}")
                
                if (producto != null) {
                    // Producto encontrado, actualizar cantidad directamente
                    val nuevaCantidad = producto.cantidadDisponible + quantity
                    
                    val result = productoRepository.actualizarCantidadProducto(producto.id, nuevaCantidad)
                    
                    if (result.isSuccess) {
                        // Recargar productos para reflejar cambios
                        loadProductos()
                        
                        _uiState.value = _uiState.value.copy(
                            qrScanResult = QRScanResult(
                                isSuccess = true,
                                isError = false,
                                message = "Inventario actualizado: ${producto.nombre} (+$quantity). Nueva cantidad: $nuevaCantidad"
                            )
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(
                            qrScanResult = QRScanResult(
                                isSuccess = false,
                                isError = true,
                                message = "Error al actualizar inventario: ${result.exceptionOrNull()?.message}"
                            )
                        )
                    }
                } else {
                    _uiState.value = _uiState.value.copy(
                        qrScanResult = QRScanResult(
                            isSuccess = false,
                            isError = true,
                            message = "Producto no encontrado. Código: $codigoProducto"
                        )
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    qrScanResult = QRScanResult(
                        isSuccess = false,
                        isError = true,
                        message = "Error al actualizar inventario: ${e.message}"
                    )
                )
            }
        }
    }
    
    fun clearQRScanResult() {
        _uiState.value = _uiState.value.copy(qrScanResult = null)
    }
    
    fun updateProductQuantity(productCode: String, quantity: Int) {
        viewModelScope.launch {
            try {
                Log.d("ProductoViewModel", "Actualizando cantidad para código: $productCode, cantidad: $quantity")
                
                val producto = productoRepository.getProductoByCodigo(productCode)
                if (producto != null) {
                    val result = productoRepository.actualizarCantidadProducto(
                        producto.id,
                        producto.cantidadDisponible + quantity
                    )
                    
                    if (result.isSuccess) {
                        _uiState.value = _uiState.value.copy(
                            qrScanResult = QRScanResult(
                                isSuccess = true,
                                isError = false,
                                message = "Cantidad actualizada: ${producto.nombre} (+$quantity). Total: ${producto.cantidadDisponible + quantity}"
                            )
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(
                            qrScanResult = QRScanResult(
                                isSuccess = false,
                                isError = true,
                                message = "Error al actualizar la cantidad del producto"
                            )
                        )
                    }
                } else {
                    _uiState.value = _uiState.value.copy(
                        qrScanResult = QRScanResult(
                            isSuccess = false,
                            isError = true,
                            message = "Producto no encontrado con código: $productCode"
                        )
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    qrScanResult = QRScanResult(
                        isSuccess = false,
                        isError = true,
                        message = "Error al actualizar cantidad: ${e.message}"
                    )
                )
            }
        }
    }
}