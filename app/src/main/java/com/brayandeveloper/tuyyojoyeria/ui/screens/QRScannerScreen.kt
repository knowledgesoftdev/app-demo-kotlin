package com.brayandeveloper.tuyyojoyeria.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brayandeveloper.tuyyojoyeria.services.QRScannerService
import com.brayandeveloper.tuyyojoyeria.presentation.viewmodel.ProductoViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QRScannerScreen(
    onNavigateBack: () -> Unit,
    onProductFound: (String) -> Unit,
    onNavigateToProducts: () -> Unit = {},
    viewModel: ProductoViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    
    var hasPermission by remember { mutableStateOf(false) }
    var isScanning by remember { mutableStateOf(false) }
    var flashEnabled by remember { mutableStateOf(false) }
    var scannerService by remember { mutableStateOf<QRScannerService?>(null) }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var scannedCode by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showQuantityInput by remember { mutableStateOf(false) }
    var scannedProductName by remember { mutableStateOf("") }
    var scannedProductCode by remember { mutableStateOf("") }
    var quantityText by remember { mutableStateOf("") }
    var shouldShowSuccessAndNavigate by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasPermission = isGranted
        if (isGranted) {
            isScanning = true
        }
    }
    
    LaunchedEffect(Unit) {
        permissionLauncher.launch(Manifest.permission.CAMERA)
    }
    
    LaunchedEffect(isScanning, previewView) {
        if (isScanning && previewView != null && hasPermission) {
            scannerService = QRScannerService()
            scannerService?.startScanning(
                context = context,
                lifecycleOwner = lifecycleOwner,
                previewView = previewView!!,
                onQRCodeDetected = { qrContent ->
                    scannedCode = qrContent
                    isScanning = false
                    scannerService?.stopScanning()
                    
                    // Procesar el código QR escaneado con formato código|cantidad
                    val parts = qrContent.split("|")
                    if (parts.size == 2) {
                        val code = parts[0]
                        val quantity = parts[1].toIntOrNull() ?: 1
                        viewModel.processScannedQRWithQuantity(code, quantity)
                    } else {
                        // Fallback para códigos sin cantidad
                        viewModel.processScannedQR(qrContent)
                    }
                    
                    // Llamar a onProductFound para manejar la navegación según el contexto
                    onProductFound(qrContent)
                },
                onError = { exception ->
                    errorMessage = "Error al escanear: ${exception.message}"
                    isScanning = false
                    scannerService?.stopScanning()
                }
            )
        }
    }
    
    DisposableEffect(Unit) {
        onDispose {
            scannerService?.stopScanning()
        }
    }
    
    // Observar el resultado del procesamiento del QR
    LaunchedEffect(uiState.qrScanResult) {
        uiState.qrScanResult?.let { result ->
            when {
                result.isSuccess && result.requiresQuantityInput -> {
                    // Mostrar input de cantidad
                    scannedProductName = result.productName ?: ""
                    scannedProductCode = result.productCode ?: ""
                    showQuantityInput = true
                    isScanning = false
                    scannerService?.stopScanning()
                }
                result.isSuccess -> {
                    // Para productos: no hacer nada aquí, onProductFound maneja ventas
                    // El flujo de ventas se maneja en Navigation.kt
                }
                result.isError -> {
                    errorMessage = result.message
                    isScanning = false
                    scannerService?.stopScanning()
                }
            }
            viewModel.clearQRScanResult()
        }
    }
    
    // Manejar mensaje de éxito y navegación
        LaunchedEffect(shouldShowSuccessAndNavigate) {
            if (shouldShowSuccessAndNavigate) {
                snackbarHostState.showSnackbar(
                    message = "Cantidad actualizada exitosamente",
                    duration = SnackbarDuration.Short
                )
                shouldShowSuccessAndNavigate = false
                onNavigateToProducts()
            }
        }
        
        // El input de cantidad se maneja en la interfaz principal, no como diálogo

        // El mensaje de éxito se maneja con snackbar en LaunchedEffect
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Escanear Código QR") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    if (isScanning) {
                        IconButton(
                            onClick = { flashEnabled = !flashEnabled }
                        ) {
                            Icon(
                                Icons.Default.Settings,
                                contentDescription = if (flashEnabled) "Apagar flash" else "Encender flash",
                                tint = if (flashEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (!hasPermission) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Permiso de cámara requerido",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Para escanear códigos QR necesitamos acceso a la cámara",
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }
                        ) {
                            Text("Conceder permiso")
                        }
                    }
                }
            } else if (showQuantityInput) {
                // Mostrar input de cantidad para el producto escaneado
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Producto Encontrado",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = scannedProductName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Código: $scannedProductCode",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { quantityText = it },
                    label = { Text("Cantidad a agregar") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            showQuantityInput = false
                            quantityText = ""
                            isScanning = true
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Escanear Otro")
                    }
                    
                    Button(
                        onClick = {
                            val quantity = quantityText.toIntOrNull()
                            if (quantity != null && quantity > 0) {
                                viewModel.updateProductQuantity(scannedProductCode, quantity)
                                showQuantityInput = false
                                quantityText = ""
                                shouldShowSuccessAndNavigate = true
                            }
                        },
                        enabled = quantityText.toIntOrNull()?.let { it > 0 } == true,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Agregar")
                    }
                }
            } else if (isScanning) {
                Text(
                    text = "Apunta la cámara hacia el código QR del producto",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    AndroidView(
                        factory = { context ->
                            PreviewView(context).also {
                                previewView = it
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Button(
                    onClick = {
                        isScanning = false
                        scannerService?.stopScanning()
                        onNavigateBack()
                    }
                ) {
                    Text("Cancelar")
                }
            } else {
                Text(
                    text = "Preparando cámara...",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(16.dp))
                CircularProgressIndicator()
            }
            
            // Mostrar errores
            errorMessage?.let { error ->
                Spacer(modifier = Modifier.height(16.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "Error",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row {
                            Button(
                                onClick = {
                                    errorMessage = null
                                    isScanning = true
                                    scannerService = null
                                }
                            ) {
                                Text("Reintentar")
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = onNavigateBack
                            ) {
                                Text("Cancelar")
                            }
                        }
                    }
                }
            }
        }
    }
}