package com.brayandeveloper.tuyyojoyeria.presentation.screen

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.brayandeveloper.tuyyojoyeria.data.database.entities.ProductoEntity
import com.brayandeveloper.tuyyojoyeria.domain.model.ProductCategory
import com.brayandeveloper.tuyyojoyeria.domain.service.QRCodeService
import com.brayandeveloper.tuyyojoyeria.presentation.components.QRCodeDisplay
import com.brayandeveloper.tuyyojoyeria.presentation.components.QRScannerView
import com.brayandeveloper.tuyyojoyeria.presentation.model.CategoryUiModel
import com.brayandeveloper.tuyyojoyeria.presentation.viewmodel.ProductoViewModel
import com.brayandeveloper.tuyyojoyeria.presentation.components.KeyboardDismissHandler
import com.brayandeveloper.tuyyojoyeria.ui.theme.*
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditProductScreen(
    producto: ProductoEntity? = null,
    onNavigateBack: () -> Unit,
    onNavigateToQRScanner: () -> Unit = {},
    onNavigateToProducts: () -> Unit = {},
    viewModel: ProductoViewModel = hiltViewModel()
) {
    val formState by viewModel.formState.collectAsStateWithLifecycle()
    val operationResult by viewModel.operationResult.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    
    var showCategoryDropdown by remember { mutableStateOf(false) }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var inputMode by remember { mutableStateOf(if (producto != null) "manual" else "selection") }
    var showQuantityDialog by remember { mutableStateOf(false) }
    var scannedProductCode by remember { mutableStateOf("") }
    var shouldShowSuccessAndNavigate by remember { mutableStateOf(false) }
    
    // Image picker launcher
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            selectedImageUri = it
            // Save image to internal storage
            val fileName = "product_${System.currentTimeMillis()}.jpg"
            val file = File(context.filesDir, "product_images")
            if (!file.exists()) file.mkdirs()
            val imageFile = File(file, fileName)
            
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(imageFile).use { output ->
                        input.copyTo(output)
                    }
                }
                viewModel.updateImagenPath(imageFile.absolutePath)
            } catch (e: Exception) {
                // Handle error
            }
        }
    }
    
    // Initialize form for editing
    LaunchedEffect(producto) {
        producto?.let {
            viewModel.editarProducto(it)
            selectedImageUri = it.imagenPath?.let { path -> Uri.fromFile(File(path)) }
        }
    }
    
    // Handle operation results
    LaunchedEffect(operationResult) {
        operationResult?.let { result ->
            if (result.isSuccess) {
                snackbarHostState.showSnackbar(
                    message = if (formState.isEditing) "Producto editado exitosamente" else "Producto creado exitosamente"
                )
                // Si es edición, regresar. Si es creación, ir a productos
                if (formState.isEditing) {
                    onNavigateBack()
                } else {
                    onNavigateToProducts()
                }
            } else {
                snackbarHostState.showSnackbar(
                    message = result.exceptionOrNull()?.message ?: "Error al procesar el producto"
                )
            }
            viewModel.clearOperationResult()
        }
    }
    
    // Handle QR scan result
    LaunchedEffect(uiState.qrScanResult) {
        uiState.qrScanResult?.let { result ->
            if (result.isSuccess) {
                snackbarHostState.showSnackbar(
                    message = result.message
                )
                onNavigateBack()
            } else if (result.isError) {
                if (result.message.contains("no encontrado", ignoreCase = true)) {
                    scannedProductCode = ""
                    showQuantityDialog = true
                } else {
                    snackbarHostState.showSnackbar(
                        message = result.message
                    )
                    inputMode = "manual"
                }
            }
            viewModel.clearQRScanResult()
        }
    }
    
    // Handle success message and navigation after quantity update
    LaunchedEffect(shouldShowSuccessAndNavigate) {
        if (shouldShowSuccessAndNavigate) {
            snackbarHostState.showSnackbar("Producto agregado exitosamente")
            onNavigateToProducts()
            shouldShowSuccessAndNavigate = false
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
                modifier = Modifier.fillMaxSize()
            ) {
                // Top App Bar
                TopAppBar(
                    title = {
                        Text(
                            text = if (formState.isEditing) "Editar Producto" else "Agregar Producto",
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Volver"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = BackgroundPrimary,
                        titleContentColor = Color.Black
                    )
                )
                
                // Content based on input mode
                when (inputMode) {
                    "selection" -> {
                        InputModeSelection(
                            onManualSelected = { inputMode = "manual" },
                            onQRSelected = { 
                                onNavigateToQRScanner()
                            },
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                    "manual" -> {
                        // Form Content
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Image Section - TODO: Implementar ImageSection
                             // ImageSection(
                             //     imageUri = selectedImageUri,
                             //     imagePath = formState.imagenPath,
                             //     onImageClick = { imagePickerLauncher.launch("image/*") }
                             // )
                            
                            // Product Name
                            OutlinedTextField(
                                value = formState.nombre,
                                onValueChange = { viewModel.updateFormField("nombre", it) },
                                label = { Text("Nombre del producto") },
                                modifier = Modifier.fillMaxWidth(),
                                isError = formState.errors.containsKey("nombre"),
                                supportingText = {
                                    formState.errors["nombre"]?.let {
                                        Text(it, color = MaterialTheme.colorScheme.error)
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = BorderColor
                                )
                            )
                            
                            // Category Dropdown
                            CategoryDropdown(
                                selectedCategory = formState.categoria,
                                availableCategories = uiState.availableCategories,
                                onCategorySelected = viewModel::updateCategoria,
                                isError = formState.errors.containsKey("categoria"),
                                errorMessage = formState.errors["categoria"]
                            )
                            
                            // Quantity
                            OutlinedTextField(
                                value = formState.cantidadDisponible,
                                onValueChange = { viewModel.updateFormField("cantidadDisponible", it) },
                                label = { Text("Cantidad disponible") },
                                modifier = Modifier.fillMaxWidth(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                isError = formState.errors.containsKey("cantidadDisponible"),
                                supportingText = {
                                    formState.errors["cantidadDisponible"]?.let {
                                        Text(it, color = ErrorRed)
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PrimaryGreen,
                                    unfocusedBorderColor = BorderColor
                                )
                            )
                            
                            // Prices Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Purchase Price
                                OutlinedTextField(
                                    value = formState.precioCompra,
                                    onValueChange = { viewModel.updateFormField("precioCompra", it) },
                                    label = { Text("Precio de compra") },
                                    modifier = Modifier.weight(1f),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    isError = formState.errors.containsKey("precioCompra"),
                                    supportingText = {
                                        formState.errors["precioCompra"]?.let {
                                            Text(it, color = ErrorRed)
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = PrimaryGreen,
                                        unfocusedBorderColor = BorderColor
                                    )
                                )
                                
                                // Sale Price
                                OutlinedTextField(
                                    value = formState.precioVenta,
                                    onValueChange = { viewModel.updateFormField("precioVenta", it) },
                                    label = { Text("Precio de venta") },
                                    modifier = Modifier.weight(1f),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    isError = formState.errors.containsKey("precioVenta"),
                                    supportingText = {
                                        formState.errors["precioVenta"]?.let {
                                            Text(it, color = ErrorRed)
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = PrimaryGreen,
                                        unfocusedBorderColor = BorderColor
                                    )
                                )
                            }
                            
                            // Profit Calculation
                            if (formState.precioCompra.toDoubleOrNull() != null && 
                                formState.precioVenta.toDoubleOrNull() != null) {
                                val ganancia = formState.precioVenta.toDouble() - formState.precioCompra.toDouble()
                                val porcentajeGanancia = if (formState.precioCompra.toDouble() > 0) {
                                    (ganancia / formState.precioCompra.toDouble()) * 100
                                } else 0.0
                                
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (ganancia > 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                        else MaterialTheme.colorScheme.error.copy(alpha = 0.1f)
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp)
                                    ) {
                                        Text(
                                            text = "Ganancia calculada",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "$${String.format("%.2f", ganancia)} (${String.format("%.1f", porcentajeGanancia)}%)",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = if (ganancia > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            
                            // Custom Code (Optional)
                            OutlinedTextField(
                                value = formState.codigoPersonalizado,
                                onValueChange = { viewModel.updateFormField("codigoPersonalizado", it) },
                                label = { Text("Código personalizado (opcional)") },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("Se generará automáticamente si se deja vacío") },
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PrimaryGreen,
                                    unfocusedBorderColor = BorderColor
                                )
                            )
                            
                            // QR Code Display (only show for existing products)
                            if (formState.isEditing && !formState.nombre.isBlank() && !formState.codigoPersonalizado.isBlank()) {
                                Spacer(modifier = Modifier.height(16.dp))
                                
                                QRCodeDisplay(
                                    productCode = formState.codigoPersonalizado,
                                    productName = formState.nombre,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            // Action Buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Cancel Button
                                OutlinedButton(
                                    onClick = onNavigateBack,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = Color.Gray
                                    )
                                ) {
                                    Text("Cancelar")
                                }
                                
                                // Save Button
                                Button(
                                    onClick = {
                                        if (formState.isEditing) {
                                            viewModel.actualizarProducto()
                                        } else {
                                            viewModel.crearProducto()
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    enabled = formState.isValid,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        disabledContainerColor = Color.Gray.copy(alpha = 0.3f)
                                    )
                                ) {
                                    Text(
                                        text = if (formState.isEditing) "Actualizar" else "Guardar",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(32.dp))
                        }
                    }
                }
            }
        }
        
        // Quantity Dialog for scanned products
        if (showQuantityDialog) {
            ProductQuantityInputDialog(
                productCode = scannedProductCode,
                productName = null, // Para productos nuevos no tenemos nombre
                onConfirm = { quantity ->
                    viewModel.updateProductQuantity(scannedProductCode, quantity)
                    showQuantityDialog = false
                    scannedProductCode = ""
                    // Activar el mensaje de éxito y navegación
                    shouldShowSuccessAndNavigate = true
                },
                onDismiss = {
                    showQuantityDialog = false
                    scannedProductCode = ""
                }
            )
        }
    }
}

@Composable
fun InputModeSelection(
    onManualSelected: () -> Unit,
    onQRSelected: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "¿Cómo deseas agregar el producto?",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        // Manual Entry Button
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onManualSelected() },
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Entrada manual",
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Entrada Manual",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Completa el formulario manualmente",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // QR Scanner Button
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onQRSelected() },
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Escáner QR",
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Escáner QR",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Escanea un código QR para agregar o actualizar producto",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryDropdown(
    selectedCategory: CategoryUiModel?,
    availableCategories: List<CategoryUiModel>,
    onCategorySelected: (CategoryUiModel) -> Unit,
    isError: Boolean = false,
    errorMessage: String? = null,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    
    Column(modifier = modifier) {
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded }
        ) {
            OutlinedTextField(
                value = selectedCategory?.name ?: "",
                onValueChange = { },
                readOnly = true,
                label = { Text("Categoría") },
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(),
                isError = isError,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryGreen,
                    unfocusedBorderColor = BorderColor
                )
            )
            
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                availableCategories.forEach { category ->
                    DropdownMenuItem(
                        text = { Text(category.name) },
                        onClick = {
                            onCategorySelected(category)
                            expanded = false
                        }
                    )
                }
            }
        }
        
        errorMessage?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 16.dp, top = 4.dp)
            )
        }
    }
}

// Nota: Faltan implementar estos composables que se referencian pero no están definidos:
// - ImageSection
// - ProductQuantityInputDialog