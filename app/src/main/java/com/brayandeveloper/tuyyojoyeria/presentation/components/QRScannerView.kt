package com.brayandeveloper.tuyyojoyeria.presentation.components

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.brayandeveloper.tuyyojoyeria.services.QRScannerService

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QRScannerView(
    onQRScanned: (String) -> Unit,
    onBackPressed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    
    var hasPermission by remember { mutableStateOf(false) }
    var isScanning by remember { mutableStateOf(false) }
    var scannerService by remember { mutableStateOf<QRScannerService?>(null) }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    // Estados para el input de cantidad
    var showQuantityInput by remember { mutableStateOf(false) }
    var scannedCode by remember { mutableStateOf("") }
    var quantityText by remember { mutableStateOf("") }
    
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
                    showQuantityInput = true
                    isScanning = false
                    scannerService?.stopScanning()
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
    
    Column(
        modifier = modifier.fillMaxSize()
    ) {
        // Top Bar
        TopAppBar(
            title = { Text("Escanear Código QR") },
            navigationIcon = {
                IconButton(onClick = onBackPressed) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                }
            }
        )
        
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            when {
                !hasPermission -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Se requiere permiso de cámara para escanear códigos QR",
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(16.dp)
                        )
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }
                        ) {
                            Text("Conceder Permiso")
                        }
                    }
                }
                errorMessage != null -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = errorMessage!!,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(16.dp)
                        )
                        Button(
                            onClick = {
                                errorMessage = null
                                isScanning = true
                            }
                        ) {
                            Text("Reintentar")
                        }
                    }
                }
                else -> {
                    AndroidView(
                        factory = { context ->
                            PreviewView(context).also {
                                previewView = it
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                    
                    // Overlay con instrucciones o input de cantidad
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        verticalArrangement = Arrangement.Bottom,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (showQuantityInput) {
                            // Input de cantidad
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "Producto encontrado",
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(bottom = 8.dp)
                                    )
                                    Text(
                                        text = "Código: $scannedCode",
                                        modifier = Modifier.padding(bottom = 16.dp)
                                    )
                                    
                                    OutlinedTextField(
                                        value = quantityText,
                                        onValueChange = { quantityText = it },
                                        label = { Text("Cantidad") },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true
                                    )
                                    
                                    Spacer(modifier = Modifier.height(16.dp))
                                    
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                showQuantityInput = false
                                                scannedCode = ""
                                                quantityText = ""
                                                isScanning = true
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Cancelar")
                                        }
                                        
                                        Button(
                                            onClick = {
                                                if (quantityText.isNotBlank()) {
                                                    onQRScanned("$scannedCode|$quantityText")
                                                }
                                            },
                                            modifier = Modifier.weight(1f),
                                            enabled = quantityText.isNotBlank()
                                        ) {
                                            Text("Confirmar")
                                        }
                                    }
                                }
                            }
                        } else {
                            // Instrucciones normales
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                                )
                            ) {
                                Text(
                                    text = "Apunta la cámara hacia el código QR",
                                    modifier = Modifier.padding(16.dp),
                                    textAlign = TextAlign.Center,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}