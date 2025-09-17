package com.brayandeveloper.tuyyojoyeria.presentation.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import com.brayandeveloper.tuyyojoyeria.data.database.entities.ProductoEntity
import com.brayandeveloper.tuyyojoyeria.data.database.entities.ClienteEntity
import com.brayandeveloper.tuyyojoyeria.presentation.components.KeyboardDismissHandler
import com.brayandeveloper.tuyyojoyeria.domain.model.ProductoVenta
import com.brayandeveloper.tuyyojoyeria.domain.model.CarritoVenta
import com.brayandeveloper.tuyyojoyeria.presentation.viewmodel.VentaViewModel
import com.brayandeveloper.tuyyojoyeria.ads.InterstitialAdManager
import com.brayandeveloper.tuyyojoyeria.ads.RewardAdManager
import com.brayandeveloper.tuyyojoyeria.ui.components.AdBannerComponent
import androidx.compose.ui.platform.LocalContext
// import dagger.hilt.android.EntryPoint
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import com.brayandeveloper.tuyyojoyeria.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

// @EntryPoint
// interface VentasInterstitialAdEntryPoint {
//     fun interstitialAdManager(): InterstitialAdManager
//     fun rewardAdManager(): RewardAdManager
// }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VentasScreen(
    onNavigateToQRScanner: () -> Unit = {},
    viewModel: VentaViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    // val interstitialAdManager = remember {
    //     val hiltEntryPoint = EntryPointAccessors.fromApplication(
    //         context.applicationContext,
    //         VentasInterstitialAdEntryPoint::class.java
    //     )
    //     hiltEntryPoint.interstitialAdManager()
    // }
    // 
    // val rewardAdManager = remember {
    //     val hiltEntryPoint = EntryPointAccessors.fromApplication(
    //         context.applicationContext,
    //         VentasInterstitialAdEntryPoint::class.java
    //     )
    //     hiltEntryPoint.rewardAdManager()
    // }
    // 
    // // Load ads when screen is first composed
    // LaunchedEffect(Unit) {
    //     interstitialAdManager.loadInterstitialAd(context)
    //     rewardAdManager.loadRewardedAd(context)
    // }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val carrito by viewModel.carrito.collectAsStateWithLifecycle()
    val busquedaState by viewModel.busquedaState.collectAsStateWithLifecycle()
    val clientes by viewModel.clientes.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    
    var showClienteDialog by remember { mutableStateOf(false) }
    var showDescuentoDialog by remember { mutableStateOf(false) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    
    // Manejar venta completada
    LaunchedEffect(uiState.ventaCompletada) {
        if (uiState.ventaCompletada != null) {
            snackbarHostState.showSnackbar(
                message = "Venta procesada exitosamente"
            )
            viewModel.limpiarVentaCompletada()
        }
    }
    
    // Manejar errores
    LaunchedEffect(uiState.error) {
        uiState.error?.let { error ->
            snackbarHostState.showSnackbar(
                message = error
            )
            viewModel.limpiarError()
        }
    }
    

    

    
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
    ) { paddingValues ->
        KeyboardDismissHandler(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Layout vertical - Búsqueda arriba, carrito abajo
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.1f),
                                MaterialTheme.colorScheme.background
                            )
                        )
                    )
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Panel superior - Búsqueda y productos
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        // Header del panel de productos
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Buscar Productos",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // Banner Ad
                        AdBannerComponent(
                            modifier = Modifier.fillMaxWidth()
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // Barra de búsqueda mejorada
                        SearchProductosSection(
                            busquedaState = busquedaState,
                            onSearch = viewModel::buscarProductos,
                            onClearSearch = viewModel::limpiarBusqueda,
                            onAddProduct = viewModel::agregarProductoAlCarrito,
                            onNavigateToQRScanner = onNavigateToQRScanner
                        )
                        
                        Spacer(modifier = Modifier.height(20.dp))
                        
                        // Resultados de búsqueda con mejor diseño
                        if (busquedaState.hayResultados) {
                            ResultadosBusqueda(
                                resultado = busquedaState.resultado!!,
                                onAddProduct = viewModel::agregarProductoAlCarrito
                            )
                        } else {
                            // Estado vacío mejorado
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(64.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = "Busca productos por nombre o código",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Los resultados aparecerán aquí",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
                
                // Panel inferior - Carrito y configuración
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        // Header del carrito
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ShoppingCart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Carrito de Ventas",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(20.dp))
                        
                        // Carrito con scroll mejorado
                        CarritoSection(
                            carrito = carrito,
                            onUpdateQuantity = viewModel::actualizarCantidadEnCarrito,
                            onRemoveProduct = viewModel::removerProductoDelCarrito,
                            onClearCart = viewModel::limpiarCarrito
                        )
                        
                        Spacer(modifier = Modifier.height(20.dp))
                        
                        // Configuración de venta mejorada
                        VentaConfigSection(
                            carrito = carrito,
                            clientes = clientes,
                            onShowClienteDialog = { showClienteDialog = true },
                            onShowDescuentoDialog = { showDescuentoDialog = true },
                            onToggleCredito = viewModel::configurarVentaCredito,
                            context = context,
                            viewModel = viewModel
                        )
                        
                        Spacer(modifier = Modifier.height(20.dp))
                        
                        // Botón de procesar venta mejorado
                        Button(
                            onClick = { showConfirmDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            enabled = !carrito.estaVacio && !uiState.isProcessing,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = 6.dp,
                                pressedElevation = 8.dp,
                                disabledElevation = 0.dp
                            )
                        ) {
                            if (uiState.isProcessing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Procesando...",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.ShoppingCart,
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Procesar Venta",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    
    // Diálogos
    if (showClienteDialog) {
        ClienteSelectionDialog(
            clientes = clientes,
            clienteSeleccionado = clientes.find { it.clienteId == carrito.clienteId },
            onClienteSelected = { cliente ->
                viewModel.seleccionarCliente(cliente)
                showClienteDialog = false
            },
            onDismiss = { showClienteDialog = false }
        )
    }
    
    if (showDescuentoDialog) {
        DescuentoDialog(
            descuentoActual = carrito.descuento,
            subtotal = carrito.subtotal,
            onDescuentoChanged = { descuento ->
                viewModel.aplicarDescuento(descuento)
                showDescuentoDialog = false
            },
            onDismiss = { showDescuentoDialog = false }
        )
    }
    
    if (showConfirmDialog) {
        ConfirmVentaDialog(
            carrito = carrito,
            cliente = clientes.find { it.clienteId == carrito.clienteId },
            onConfirm = {
                viewModel.procesarVenta()
                showConfirmDialog = false
                // Show interstitial ad after completing sale
                // if (interstitialAdManager.isAdReady()) {
                //     interstitialAdManager.showInterstitialAd(context as androidx.fragment.app.FragmentActivity)
                // }
            },
            onDismiss = { showConfirmDialog = false }
        )
    }
}

// Preview Composables
@Preview(showBackground = true)
@Composable
fun ProductoSearchCardPreview() {
    MaterialTheme {
        ProductoSearchCard(
            producto = ProductoEntity(
                productId = "PR0002",
                codigo = "ANI001",
                nombre = "Anillo de Oro 18k",
                categoryId = "ANILLOS",
                cantidadDisponible = 5,
                precioCompra = 650000.0,
                precioVenta = 850000.0,
                imagenPath = null,
                qrCode = "ANI001_QR"
            ),
            onAddToCart = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun CarritoItemCardPreview() {
    MaterialTheme {
        CarritoItemCard(
            productoVenta = ProductoVenta(
                producto = ProductoEntity(
                    productId = "PR0001",
                    codigo = "COL001",
                    nombre = "Collar de Plata",
                    categoryId = "COLLARES",
                    cantidadDisponible = 10,
                    precioCompra = 250000.0,
                    precioVenta = 320000.0,
                    imagenPath = null,
                    qrCode = "COL001_QR"
                ),
                cantidad = 2,
                precioUnitario = 320000.0,
                subtotal = 640000.0
            ),
            onUpdateQuantity = {},
            onRemove = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun SearchOptionsDialogPreview() {
    MaterialTheme {
        SearchOptionsDialog(
            onDismiss = {},
            onSearchByText = {},
            onSearchByQR = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun DescuentoDialogPreview() {
    MaterialTheme {
        DescuentoDialog(
            descuentoActual = 10.0,
            subtotal = 1000000.0,
            onDescuentoChanged = {},
            onDismiss = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ClienteSelectionDialogPreview() {
    MaterialTheme {
        ClienteSelectionDialog(
            clientes = listOf(
                ClienteEntity(
                    clienteId = "CL0001",
                    nombres = "Juan",
                    apellidos = "Pérez",
                    dni = "12345678",
                    direccion = "Calle 123",
                    sexo = "M",
                    celular = "3001234567"
                ),
                ClienteEntity(
                    clienteId = "CL0002",
                    nombres = "María",
                    apellidos = "García",
                    dni = "87654321",
                    direccion = "Carrera 456",
                    sexo = "F",
                    celular = "3009876543"
                )
            ),
            clienteSeleccionado = null,
            onClienteSelected = {},
            onDismiss = {}
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchProductosSection(
    busquedaState: com.brayandeveloper.tuyyojoyeria.presentation.viewmodel.BusquedaState,
    onSearch: (String) -> Unit,
    onClearSearch: () -> Unit,
    onAddProduct: (ProductoEntity) -> Unit,
    onNavigateToQRScanner: () -> Unit = {}
) {
    var showSearchDialog by remember { mutableStateOf(false) }
    
    Column {
        // Botón principal de búsqueda
        Button(
            onClick = { showSearchDialog = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            ),
            shape = RoundedCornerShape(12.dp),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 4.dp,
                pressedElevation = 8.dp
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Buscar Producto",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        
        // Indicador de búsqueda mejorado
        if (busquedaState.isSearching) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Buscando productos...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
        
        busquedaState.error?.let { error ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
    
    // Diálogo de opciones de búsqueda
    if (showSearchDialog) {
        SearchOptionsDialog(
            onDismiss = { showSearchDialog = false },
            onSearchByText = { query ->
                onSearch(query)
                showSearchDialog = false
            },
            onSearchByQR = {
                onNavigateToQRScanner()
                showSearchDialog = false
            }
        )
    }
}

@Composable
fun SearchOptionsDialog(
    onDismiss: () -> Unit,
    onSearchByText: (String) -> Unit,
    onSearchByQR: () -> Unit
) {
    var searchText by remember { mutableStateOf("") }
    val keyboardController = LocalSoftwareKeyboardController.current
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Buscar Producto",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Opción de búsqueda por texto
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Buscar por texto",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        OutlinedTextField(
                            value = searchText,
                            onValueChange = { searchText = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Código o nombre") },
                            placeholder = { Text("Ej: AR001 o Aretes") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            trailingIcon = {
                                if (searchText.isNotEmpty()) {
                                    IconButton(
                                        onClick = { searchText = "" }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Limpiar"
                                        )
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(
                                imeAction = ImeAction.Search
                            ),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    if (searchText.isNotBlank()) {
                                        onSearchByText(searchText)
                                        keyboardController?.hide()
                                    }
                                }
                            ),
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp)
                        )
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Button(
                            onClick = {
                                if (searchText.isNotBlank()) {
                                    onSearchByText(searchText)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = searchText.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Buscar")
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Opción de búsqueda por QR
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSearchByQR() },
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Escanear código QR",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "Buscar producto escaneando",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss
            ) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
fun ResultadosBusqueda(
    resultado: com.brayandeveloper.tuyyojoyeria.domain.model.ResultadoBusqueda,
    onAddProduct: (ProductoEntity) -> Unit
) {
    Column {
        Text(
            text = "Resultados (${resultado.productos.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        // Limitar la altura del LazyColumn para evitar conflictos con el scroll padre
        LazyColumn(
            modifier = Modifier.heightIn(max = 300.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(resultado.productos) { producto ->
                ProductoSearchCard(
                    producto = producto,
                    onAddToCart = { onAddProduct(producto) }
                )
            }
        }
    }
}

@Composable
fun ProductoSearchCard(
    producto: ProductoEntity,
    onAddToCart: () -> Unit
) {
    val formatter = NumberFormat.getCurrencyInstance(Locale("es", "CO"))
    val isAvailable = producto.cantidadDisponible > 0
    val stockColor = when {
        producto.cantidadDisponible > 10 -> Color(0xFF4CAF50)
        producto.cantidadDisponible > 3 -> Color(0xFFFF9800)
        producto.cantidadDisponible > 0 -> Color(0xFFFF5722)
        else -> MaterialTheme.colorScheme.error
    }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = isAvailable) { onAddToCart() },
        colors = CardDefaults.cardColors(
            containerColor = if (isAvailable) 
                MaterialTheme.colorScheme.surface 
            else 
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isAvailable) 2.dp else 0.dp
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isAvailable) 
                MaterialTheme.colorScheme.primary.copy(alpha = 0.3f) 
            else 
                MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Información del producto
            Column(
                modifier = Modifier.weight(1f)
            ) {
                // Nombre del producto
                Text(
                    text = producto.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = if (isAvailable) 
                        MaterialTheme.colorScheme.onSurface 
                    else 
                        MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                Spacer(modifier = Modifier.height(4.dp))
                
                // Código del producto
                Text(
                    text = "Código: ${producto.codigo}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                Spacer(modifier = Modifier.height(6.dp))
                
                // Precio y stock en una fila
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Precio
                    Text(
                        text = formatter.format(producto.precioVenta),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isAvailable) 
                            MaterialTheme.colorScheme.primary 
                        else 
                            MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    // Stock con indicador visual
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(
                                    color = stockColor,
                                    shape = androidx.compose.foundation.shape.CircleShape
                                )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Stock: ${producto.cantidadDisponible}",
                            style = MaterialTheme.typography.bodySmall,
                            color = stockColor,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.width(12.dp))
            
            // Botón de agregar mejorado
            Button(
                onClick = onAddToCart,
                enabled = isAvailable,
                modifier = Modifier.size(48.dp),
                contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                ),
                shape = RoundedCornerShape(12.dp),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 4.dp,
                    pressedElevation = 6.dp,
                    disabledElevation = 0.dp
                )
            ) {
                Icon(
                    imageVector = if (isAvailable) Icons.Default.Add else Icons.Default.Close,
                    contentDescription = if (isAvailable) "Agregar" else "Sin stock",
                    modifier = Modifier.size(24.dp),
                    tint = if (isAvailable) 
                        MaterialTheme.colorScheme.onPrimary 
                    else 
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                )
            }
        }
    }
}

@Composable
fun CarritoSection(
    carrito: CarritoVenta,
    onUpdateQuantity: (Long, Int) -> Unit,
    onRemoveProduct: (Long) -> Unit,
    onClearCart: () -> Unit
) {
    val formatter = NumberFormat.getCurrencyInstance(Locale("es", "CO"))
    
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Carrito (${carrito.cantidadProductos})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            
            if (!carrito.estaVacio) {
                TextButton(
                    onClick = onClearCart,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Limpiar")
                }
            }
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        
        if (carrito.estaVacio) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.ShoppingCart,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Carrito vacío",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.Gray
                    )
                    Text(
                        text = "Busca y agrega productos",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.heightIn(max = 300.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(carrito.productos) { productoVenta ->
                    CarritoItemCard(
                        productoVenta = productoVenta,
                        onUpdateQuantity = { cantidad ->
                            onUpdateQuantity(productoVenta.producto.id, cantidad)
                        },
                        onRemove = {
                            onRemoveProduct(productoVenta.producto.id)
                        }
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Resumen
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Subtotal:")
                        Text(
                            text = formatter.format(carrito.subtotal),
                            fontWeight = FontWeight.Medium
                        )
                    }
                    
                    if (carrito.descuento > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Descuento:")
                            Text(
                                text = "-${formatter.format(carrito.descuento)}",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    
                    Divider(modifier = Modifier.padding(vertical = 8.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Total:",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = formatter.format(carrito.total),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CarritoItemCard(
    productoVenta: ProductoVenta,
    onUpdateQuantity: (Int) -> Unit,
    onRemove: () -> Unit
) {
    val formatter = NumberFormat.getCurrencyInstance(Locale("es", "CO"))
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Información del producto
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    // Nombre del producto - MÁS PROMINENTE
                    Text(
                        text = productoVenta.producto.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    // Código del producto
                    Text(
                        text = "Código: ${productoVenta.producto.codigo}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    // Precio unitario
                    Text(
                        text = "Precio: ${formatter.format(productoVenta.precioUnitario)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                    
                    // Stock disponible
                    Text(
                        text = "Stock: ${productoVenta.producto.cantidadDisponible}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (productoVenta.producto.cantidadDisponible > 10) {
                            Color(0xFF4CAF50)
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                }
                
                // Botón eliminar
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Eliminar producto",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Controles de cantidad y subtotal
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Controles de cantidad - MÁS VISIBLES
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "CANTIDAD",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Botón disminuir
                        IconButton(
                            onClick = { 
                                if (productoVenta.cantidad > 1) {
                                    onUpdateQuantity(productoVenta.cantidad - 1)
                                }
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ),
                            enabled = productoVenta.cantidad > 1
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Disminuir cantidad",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        
                        // Cantidad actual - MÁS PROMINENTE
                        Text(
                            text = productoVenta.cantidad.toString(),
                            modifier = Modifier
                                .background(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .widthIn(min = 40.dp),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            textAlign = TextAlign.Center
                        )
                        
                        // Botón aumentar
                        IconButton(
                            onClick = { 
                                if (productoVenta.cantidad < productoVenta.producto.cantidadDisponible) {
                                    onUpdateQuantity(productoVenta.cantidad + 1)
                                }
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ),
                            enabled = productoVenta.cantidad < productoVenta.producto.cantidadDisponible
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Aumentar cantidad",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                
                // Subtotal - MÁS PROMINENTE
                Column(
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "SUBTOTAL",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    Text(
                        text = formatter.format(productoVenta.subtotal),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun VentaConfigSection(
    carrito: CarritoVenta,
    clientes: List<ClienteEntity>,
    onShowClienteDialog: () -> Unit,
    onShowDescuentoDialog: () -> Unit,
    onToggleCredito: (Boolean) -> Unit,
    context: android.content.Context,
    viewModel: VentaViewModel
) {
    val clienteSeleccionado = clientes.find { it.clienteId == carrito.clienteId }
    val formatter = NumberFormat.getCurrencyInstance(Locale("es", "CO"))
    
    Column {
        // Título con estilo mejorado
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Configuración de Venta",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Cliente - Diseño mejorado
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onShowClienteDialog() },
            colors = CardDefaults.cardColors(
                containerColor = if (clienteSeleccionado != null) 
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                else 
                    MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            border = BorderStroke(
                width = 1.dp,
                color = if (clienteSeleccionado != null)
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                else
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Icono con fondo
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            color = if (clienteSeleccionado != null)
                                MaterialTheme.colorScheme.primary
                            else
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                            shape = androidx.compose.foundation.shape.CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = if (clienteSeleccionado != null)
                            MaterialTheme.colorScheme.onPrimary
                        else
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (clienteSeleccionado != null) "Cliente Seleccionado" else "Seleccionar Cliente",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    
                    Spacer(modifier = Modifier.height(2.dp))
                    
                    Text(
                        text = clienteSeleccionado?.let { "${it.nombres} ${it.apellidos}" } ?: "Toca para seleccionar",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (clienteSeleccionado != null) FontWeight.Medium else FontWeight.Normal,
                        color = if (clienteSeleccionado != null)
                            MaterialTheme.colorScheme.onSurface
                        else
                            MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    if (clienteSeleccionado != null && !clienteSeleccionado.telefono.isNullOrBlank()) {
                        Text(
                            text = "📞 ${clienteSeleccionado.telefono}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        // Reward Ad Button for Special Discount
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    // if (rewardAdManager.isAdReady()) {
                    //     rewardAdManager.showRewardedAd(context as androidx.fragment.app.FragmentActivity) { rewardAmount, rewardType ->
                    //         // Apply special discount (e.g., 10% extra discount)
                    //         val extraDiscount = carrito.subtotal * 0.10
                    //         viewModel.aplicarDescuento(carrito.descuento + extraDiscount)
                    //     }
                    // } else {
                    //     rewardAdManager.loadRewardedAd(context)
                    // }
                },
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            color = MaterialTheme.colorScheme.primary,
                            shape = androidx.compose.foundation.shape.CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Descuento Especial",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    
                    Text(
                        text = "Ver anuncio para 10% extra", // if (rewardAdManager.isAdReady()) "Ver anuncio para 10% extra" else "Cargando...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        // Descuento - Diseño mejorado
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onShowDescuentoDialog() },
            colors = CardDefaults.cardColors(
                containerColor = if (carrito.descuento > 0)
                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.3f)
                else
                    MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            border = BorderStroke(
                width = 1.dp,
                color = if (carrito.descuento > 0)
                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
                else
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Icono con fondo
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            color = if (carrito.descuento > 0)
                                MaterialTheme.colorScheme.tertiary
                            else
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                            shape = androidx.compose.foundation.shape.CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                         imageVector = if (carrito.descuento > 0) Icons.Default.Star else Icons.Default.Add,
                        contentDescription = null,
                        tint = if (carrito.descuento > 0)
                            MaterialTheme.colorScheme.onTertiary
                        else
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (carrito.descuento > 0) "Descuento Aplicado" else "Aplicar Descuento",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (carrito.descuento > 0)
                            MaterialTheme.colorScheme.tertiary
                        else
                            MaterialTheme.colorScheme.primary
                    )
                    
                    Spacer(modifier = Modifier.height(2.dp))
                    
                    Text(
                        text = if (carrito.descuento > 0) {
                            formatter.format(carrito.descuento)
                        } else {
                            "Toca para agregar descuento"
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (carrito.descuento > 0) FontWeight.Bold else FontWeight.Normal,
                        color = if (carrito.descuento > 0)
                            MaterialTheme.colorScheme.tertiary
                        else
                            MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        // Venta a crédito - Diseño mejorado
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (carrito.esCredito)
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
                else
                    MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            border = BorderStroke(
                width = 1.dp,
                color = if (carrito.esCredito)
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                else
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Icono con fondo
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            color = if (carrito.esCredito)
                                MaterialTheme.colorScheme.secondary
                            else
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                            shape = androidx.compose.foundation.shape.CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                         imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = if (carrito.esCredito)
                            MaterialTheme.colorScheme.onSecondary
                        else
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Venta a Crédito",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    
                    if (carrito.esCredito) {
                        Text(
                            text = "✓ Habilitado",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Medium
                        )
                    } else {
                        Text(
                            text = "Pago de contado",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                
                Switch(
                    checked = carrito.esCredito,
                    onCheckedChange = onToggleCredito,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.secondary,
                        checkedTrackColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f),
                        uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                        uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            }
        }
        
        // Mensaje de advertencia para crédito sin cliente
        if (carrito.esCredito && carrito.clienteId == null) {
            Spacer(modifier = Modifier.height(8.dp))
            
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Debe seleccionar un cliente para venta a crédito",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun ClienteSelectionDialog(
    clientes: List<ClienteEntity>,
    clienteSeleccionado: ClienteEntity?,
    onClienteSelected: (ClienteEntity?) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Seleccionar Cliente") },
        text = {
            LazyColumn {
                item {
                    // Opción "Sin cliente"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onClienteSelected(null) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = clienteSeleccionado == null,
                            onClick = { onClienteSelected(null) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sin cliente (Venta de contado)")
                    }
                }
                
                items(clientes) { cliente ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onClienteSelected(cliente) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = clienteSeleccionado?.id == cliente.id,
                            onClick = { onClienteSelected(cliente) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "${cliente.nombres} ${cliente.apellidos}",
                                fontWeight = FontWeight.Medium
                            )
                            if (!cliente.telefono.isNullOrBlank()) {
                                Text(
                                    text = cliente.telefono!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DescuentoDialog(
    descuentoActual: Double,
    subtotal: Double,
    onDescuentoChanged: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    var descuentoText by remember { mutableStateOf(descuentoActual.toString()) }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Aplicar Descuento") },
        text = {
            Column {
                Text(
                    text = "Subtotal: ${NumberFormat.getCurrencyInstance(Locale("es", "CO")).format(subtotal)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                OutlinedTextField(
                    value = descuentoText,
                    onValueChange = { descuentoText = it },
                    label = { Text("Descuento") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal
                    ),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val descuento = descuentoText.toDoubleOrNull() ?: 0.0
                    onDescuentoChanged(descuento)
                }
            ) {
                Text("Aplicar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
fun ConfirmVentaDialog(
    carrito: CarritoVenta,
    cliente: ClienteEntity?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val formatter = NumberFormat.getCurrencyInstance(Locale("es", "CO"))
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Confirmar Venta") },
        text = {
            Column {
                Text(
                    text = "¿Confirmar la siguiente venta?",
                    style = MaterialTheme.typography.bodyLarge
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                if (cliente != null) {
                    Text("Cliente: ${cliente.nombres} ${cliente.apellidos}")
                    Spacer(modifier = Modifier.height(4.dp))
                }
                
                Text("Productos: ${carrito.cantidadProductos}")
                Text("Subtotal: ${formatter.format(carrito.subtotal)}")
                
                if (carrito.descuento > 0) {
                    Text("Descuento: ${formatter.format(carrito.descuento)}")
                }
                
                Text(
                    text = "Total: ${formatter.format(carrito.total)}",
                    fontWeight = FontWeight.Bold
                )
                
                if (carrito.esCredito) {
                    Text(
                        text = "Tipo: Venta a Crédito",
                        color = MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text("Confirmar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}