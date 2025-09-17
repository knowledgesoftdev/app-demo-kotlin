package com.brayandeveloper.tuyyojoyeria.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.platform.LocalContext
import com.brayandeveloper.tuyyojoyeria.data.database.entities.ProductoEntity
import com.brayandeveloper.tuyyojoyeria.domain.model.ProductCategory
import com.brayandeveloper.tuyyojoyeria.ui.theme.BackgroundSecondary
import com.brayandeveloper.tuyyojoyeria.ui.theme.BackgroundPrimary
import com.brayandeveloper.tuyyojoyeria.ui.theme.PrimaryGreen
import com.brayandeveloper.tuyyojoyeria.presentation.viewmodel.ProductoViewModel
import com.brayandeveloper.tuyyojoyeria.presentation.components.KeyboardDismissHandler
import com.brayandeveloper.tuyyojoyeria.ads.InterstitialAdManager
import com.brayandeveloper.tuyyojoyeria.ads.RewardAdManager
import com.brayandeveloper.tuyyojoyeria.ui.components.AdBannerComponent
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ProductosInterstitialAdEntryPoint {
    fun interstitialAdManager(): InterstitialAdManager
    fun rewardAdManager(): RewardAdManager
}

@Composable
fun StockBajoAlert(
    productos: List<ProductoEntity>,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = Color.Red.copy(alpha = 0.1f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = "Advertencia",
                tint = Color.Red,
                modifier = Modifier.size(24.dp)
            )
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Column {
                Text(
                    text = "⚠️ Stock bajo",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.Red
                )
                Text(
                    text = "${productos.size} producto(s) con 3 unidades o menos",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Red.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
fun EmptyProductsState(
    searchQuery: String,
    onAddProduct: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.List,
            contentDescription = "Sin productos",
            modifier = Modifier.size(64.dp),
            tint = Color.Gray
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = if (searchQuery.isNotEmpty()) {
                "No se encontraron productos\ncon '$searchQuery'"
            } else {
                "No hay productos registrados"
            },
            style = MaterialTheme.typography.bodyLarge,
            color = Color.Gray,
            textAlign = TextAlign.Center
        )
        
        if (searchQuery.isEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            
            Button(
                onClick = onAddProduct,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Agregar primer producto")
            }
        }
    }
}

@Composable
fun ProductoCard(
    producto: ProductoEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onEdit() },
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Product info
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = producto.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                
                Text(
                    text = "Código: ${producto.codigo}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
                
                Text(
                    text = "Stock: ${producto.cantidadDisponible}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (producto.cantidadDisponible <= 3) Color.Red else Color.Gray
                )
                
                Text(
                    text = "$${String.format("%.2f", producto.precioVenta)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            
            // Actions
            Row {
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Editar",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Eliminar",
                        tint = Color.Red
                    )
                }
            }
        }
    }
}

@Composable
fun CustomSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(placeholder) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Buscar",
                tint = PrimaryGreen
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") }
                ) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = "Limpiar"
                    )
                }
            }
        },
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = Color.Gray.copy(alpha = 0.3f)
        )
    )
}

// Preview Composables
@Preview(showBackground = true)
@Composable
fun ProductoCardPreview() {
    MaterialTheme {
        ProductoCard(
            producto = ProductoEntity(
                productId = "PR0001",
                codigo = "ANI001",
                nombre = "Anillo de Oro 18k",
                categoryId = "AN",
                cantidadDisponible = 5,
                precioCompra = 650000.0,
                precioVenta = 850000.0,
                imagenPath = null,
                qrCode = "ANI001_QR"
            ),
            onEdit = {},
            onDelete = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ProductoCardStockBajoPreview() {
    MaterialTheme {
        ProductoCard(
            producto = ProductoEntity(
                productId = "PR0002",
                codigo = "COL002",
                nombre = "Collar de Plata",
                categoryId = "CO",
                cantidadDisponible = 2,
                precioCompra = 250000.0,
                precioVenta = 320000.0,
                imagenPath = null,
                qrCode = "COL002_QR"
            ),
            onEdit = {},
            onDelete = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun CustomSearchBarPreview() {
    MaterialTheme {
        CustomSearchBar(
            query = "Anillo",
            onQueryChange = {},
            placeholder = "Buscar productos..."
        )
    }
}

@Preview(showBackground = true)
@Composable
fun EmptyProductsStatePreview() {
    MaterialTheme {
        EmptyProductsState(
            searchQuery = "Producto inexistente",
            onAddProduct = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun StockBajoAlertPreview() {
    MaterialTheme {
        StockBajoAlert(
            productos = listOf(
                ProductoEntity(
                    productId = "PR0001",
                    codigo = "ANI001",
                    nombre = "Anillo Oro",
                    categoryId = "AN",
                    cantidadDisponible = 2,
                    precioCompra = 650000.0,
                    precioVenta = 850000.0,
                    imagenPath = null,
                    qrCode = "ANI001_QR"
                ),
                ProductoEntity(
                    productId = "PR0002",
                    codigo = "COL002",
                    nombre = "Collar Plata",
                    categoryId = "CO",
                    cantidadDisponible = 1,
                    precioCompra = 250000.0,
                    precioVenta = 320000.0,
                    imagenPath = null,
                    qrCode = "COL002_QR"
                )
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductosScreen(
    onNavigateToAddProduct: () -> Unit = {},
    onNavigateToEditProduct: (ProductoEntity) -> Unit = {},
    viewModel: ProductoViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val interstitialAdManager = remember {
        val hiltEntryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            ProductosInterstitialAdEntryPoint::class.java
        )
        hiltEntryPoint.interstitialAdManager()
    }
    
    val rewardAdManager = remember {
        val hiltEntryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            ProductosInterstitialAdEntryPoint::class.java
        )
        hiltEntryPoint.rewardAdManager()
    }
    
    // Load ads when screen is first composed
    LaunchedEffect(Unit) {
        interstitialAdManager.loadInterstitialAd(context)
        rewardAdManager.loadRewardedAd(context)
    }
    
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val operationResult by viewModel.operationResult.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    
    var showDeleteDialog by remember { mutableStateOf<ProductoEntity?>(null) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showQuantityDialog by remember { mutableStateOf(false) }
    
    // Debug log para showQuantityDialog
    LaunchedEffect(showQuantityDialog) {
        android.util.Log.d("ProductosScreen", "showQuantityDialog cambió a: $showQuantityDialog")
    }
    var scannedProductCode by remember { mutableStateOf("") }
    var scannedProductName by remember { mutableStateOf("") }

    // Handle operation results
    LaunchedEffect(operationResult) {
        operationResult?.let { result ->
            if (result.isFailure) {
                snackbarHostState.showSnackbar(
                    message = result.exceptionOrNull()?.message ?: "Error desconocido"
                )
            }
            viewModel.clearOperationResult()
        }
    }
    
    // Handle error messages
    LaunchedEffect(uiState.error) {
        uiState.error?.let { error ->
            snackbarHostState.showSnackbar(
                message = error
            )
            viewModel.clearError()
        }
    }
    
    // Handle success messages
    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let { message ->
            snackbarHostState.showSnackbar(
                message = message
            )
            viewModel.clearSuccessMessage()
        }
    }
    
    // Handle QR scan results
    LaunchedEffect(uiState.qrScanResult) {
        uiState.qrScanResult?.let { result ->
            android.util.Log.d("ProductosScreen", "QR Result: isSuccess=${result.isSuccess}, requiresQuantityInput=${result.requiresQuantityInput}, message=${result.message}")
            if (result.isSuccess && result.requiresQuantityInput) {
                scannedProductCode = result.productCode ?: ""
                scannedProductName = result.productName ?: ""
                showQuantityDialog = true
                android.util.Log.d("ProductosScreen", "Mostrando diálogo de cantidad: $showQuantityDialog")
                viewModel.clearQRScanResult()
            } else if (result.isSuccess) {
                // Mostrar mensaje de éxito sin diálogo
                snackbarHostState.showSnackbar(
                    message = result.message
                )
                viewModel.clearQRScanResult()
            } else {
                snackbarHostState.showSnackbar(
                    message = result.message
                )
                viewModel.clearQRScanResult()
            }
        }
    }
    
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = BackgroundPrimary
    ) { paddingValues ->
        KeyboardDismissHandler(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Productos",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    
                    Row {
                        // Reward ad button for special discounts
                        IconButton(
                            onClick = {
                                // if (rewardAdManager.isAdReady()) {
                                //     rewardAdManager.showRewardedAd(context as androidx.fragment.app.FragmentActivity) { rewardAmount, rewardType ->
                                //         // Apply special discount or bonus
                                //         // This could trigger a special discount in the app
                                //     }
                                // } else {
                                //     // Load ad if not ready
                                //     rewardAdManager.loadRewardedAd(context)
                                // }
                            },
                            enabled = true // rewardAdManager.isAdReady()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Obtener Descuento Especial",
                                tint = Color(0xFFFFD700) // if (rewardAdManager.isAdReady()) Color(0xFFFFD700) else Color.Gray
                            )
                        }
                        
                        IconButton(
                            onClick = { showFilterSheet = true }
                        ) {
                            Icon(
                                imageVector = Icons.Default.List,
                                contentDescription = "Filtrar",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        
                        FloatingActionButton(
                            onClick = {
                                // Show interstitial ad before navigating
                                // if (interstitialAdManager.isAdReady()) {
                                //     interstitialAdManager.showInterstitialAd(context as android.app.Activity)
                                // }
                                onNavigateToAddProduct()
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Agregar producto",
                                tint = Color.White
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Banner Ad
                AdBannerComponent(
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // Search bar
                CustomSearchBar(
                    query = uiState.searchQuery,
                    onQueryChange = viewModel::searchProductos,
                    placeholder = "Buscar productos..."
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Stock bajo alert
                if (uiState.productosStockBajo.isNotEmpty()) {
                    StockBajoAlert(
                        productos = uiState.productosStockBajo,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
                
                // Products list
                if (uiState.filteredProductos.isEmpty()) {
                    EmptyProductsState(
                        searchQuery = uiState.searchQuery,
                        onAddProduct = onNavigateToAddProduct,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(uiState.filteredProductos) { producto ->
                            ProductoCard(
                                producto = producto,
                                onEdit = { onNavigateToEditProduct(producto) },
                                onDelete = { showDeleteDialog = producto }
                            )
                        }
                    }
                }
            }
        }
    }
    
    // Delete confirmation dialog
    showDeleteDialog?.let { producto ->
        AlertDialog(
            onDismissRequest = { showDeleteDialog = null },
            title = { Text("Eliminar producto") },
            text = { Text("¿Estás seguro de que deseas eliminar '${producto.nombre}'?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.eliminarProducto(producto)
                        showDeleteDialog = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
    
    // Filter bottom sheet
    if (showFilterSheet) {
        FilterBottomSheet(
            selectedCategory = uiState.selectedCategory,
            availableCategories = uiState.availableCategories,
            onCategorySelected = { category: ProductCategory? ->
                viewModel.filterByCategory(category)
                showFilterSheet = false
            },
            onDismiss = { showFilterSheet = false }
        )
    }
    
    // Quantity Dialog for scanned products
    if (showQuantityDialog) {
        android.util.Log.d("ProductosScreen", "Renderizando diálogo de cantidad")
        ProductQuantityInputDialog(
            productCode = scannedProductCode,
            productName = scannedProductName,
            onConfirm = { quantity: Int ->
                viewModel.updateProductQuantity(scannedProductCode, quantity)
                showQuantityDialog = false
                scannedProductCode = ""
                scannedProductName = ""
            },
            onDismiss = {
                showQuantityDialog = false
                scannedProductCode = ""
                scannedProductName = ""
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterBottomSheet(
    selectedCategory: ProductCategory?,
    availableCategories: List<com.brayandeveloper.tuyyojoyeria.presentation.model.CategoryUiModel>,
    onCategorySelected: (ProductCategory?) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = BackgroundSecondary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Filtrar por categoría",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            // Todas las categorías
            FilterCategoryItem(
                text = "Todas las categorías",
                isSelected = selectedCategory == null,
                onClick = { onCategorySelected(null) }
            )
            
            // Categorías específicas
            availableCategories.forEach { categoryUiModel ->
                // Mapear CategoryUiModel a ProductCategory usando el nombre (más confiable)
                val productCategory = when (categoryUiModel.name.lowercase()) {
                    "pulsera", "pulseras" -> ProductCategory.PULSERA
                    "collar", "collares" -> ProductCategory.COLLAR
                    "arete", "aretes", "pendiente", "pendientes" -> ProductCategory.ARETE
                    "dúo", "duo", "conjunto de dos", "dos piezas" -> ProductCategory.DUO
                    "trío", "trio", "conjunto de tres", "tres piezas" -> ProductCategory.TRIO
                    else -> {
                        // Fallback: mapeo por categoryId si es necesario
                        when (categoryUiModel.categoryId.uppercase()) {
                            "CA0001" -> ProductCategory.ARETE
                            "CA0002" -> ProductCategory.COLLAR
                            "CA0003" -> ProductCategory.PULSERA
                            "CA0004" -> ProductCategory.DUO
                            "CA0005" -> ProductCategory.TRIO
                            else -> null
                        }
                    }
                }
                
                productCategory?.let { category ->
                    FilterCategoryItem(
                        text = categoryUiModel.name,
                        isSelected = selectedCategory == category,
                        onClick = { onCategorySelected(category) }
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun ProductQuantityInputDialog(
    productCode: String,
    productName: String? = null,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var quantity by remember { mutableStateOf("1") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Cantidad a agregar",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                // Mostrar nombre del producto solo si está disponible
                productName?.let { name ->
                    Text(
                        text = "Producto: $name",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "Código: $productCode",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = quantity,
                    onValueChange = { quantity = it },
                    label = { Text("Cantidad") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    quantity.toIntOrNull()?.let { qty ->
                        if (qty > 0) {
                            onConfirm(qty)
                        }
                    }
                },
                enabled = quantity.toIntOrNull()?.let { it > 0 } == true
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

@Composable
fun FilterCategoryItem(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .background(
                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else Color.Transparent
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = isSelected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(
                selectedColor = MaterialTheme.colorScheme.primary
            )
        )
        
        Spacer(modifier = Modifier.width(12.dp))
        
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Black
        )
    }
}