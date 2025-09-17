package com.brayandeveloper.tuyyojoyeria.presentation.screen

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brayandeveloper.tuyyojoyeria.presentation.viewmodel.ConfiguracionViewModel
import com.brayandeveloper.tuyyojoyeria.presentation.viewmodel.AuthViewModel
import com.brayandeveloper.tuyyojoyeria.presentation.components.SyncStatusCard
import com.brayandeveloper.tuyyojoyeria.data.service.PrinterDevice
import com.brayandeveloper.tuyyojoyeria.data.service.WiFiPrinterDevice
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfiguracionScreen(
    viewModel: ConfiguracionViewModel = hiltViewModel(),
    authViewModel: AuthViewModel? = null
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val bluetoothPrinters by viewModel.bluetoothPrinters.collectAsStateWithLifecycle()
    val wifiPrinters by viewModel.wifiPrinters.collectAsStateWithLifecycle()
    val connectedBluetoothPrinter by viewModel.connectedBluetoothPrinter.collectAsStateWithLifecycle()
    val connectedWiFiPrinter by viewModel.connectedWiFiPrinter.collectAsStateWithLifecycle()
    val isBluetoothScanning by viewModel.isBluetoothScanning.collectAsStateWithLifecycle()
    val isWiFiScanning by viewModel.isWiFiScanning.collectAsStateWithLifecycle()
    var showBackupInfoDialog by remember { mutableStateOf(false) }
    var backupInfo by remember { mutableStateOf("") }
    var selectedBackupUri by remember { mutableStateOf<Uri?>(null) }
    var showPrinterDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    
    // Launcher para seleccionar archivo de respaldo
    val backupFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { selectedUri ->
            selectedBackupUri = selectedUri
            viewModel.mostrarInformacionBackup(selectedUri) { info ->
                backupInfo = info
                showBackupInfoDialog = true
            }
        }
    }
    
    // Configurar callback para notificar cuando se complete la configuración inicial
    LaunchedEffect(authViewModel) {
        authViewModel?.let { auth ->
            viewModel.onInitialSetupCompleted = {
                auth.markInitialSetupCompleted()
            }
        }
    }
    
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues)
        ) {
            // Header
            ConfiguracionHeader()
            
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(16.dp)
            ) {
            // Configuración de la Empresa
            item {
                ConfiguracionSection(
                    title = "Información de la Empresa",
                    items = listOf(
                        ConfiguracionItem(
                            title = "Nombre de la empresa",
                            subtitle = uiState.nombreEmpresa.ifEmpty { "No configurado" },
                            icon = Icons.Default.Settings,
                            onClick = { viewModel.mostrarDialogoNombreEmpresa() }
                        ),
                        ConfiguracionItem(
                            title = "Dirección",
                            subtitle = uiState.direccionEmpresa.ifEmpty { "No configurado" },
                            icon = Icons.Default.LocationOn,
                            onClick = { viewModel.mostrarDialogoDireccion() }
                        ),
                        ConfiguracionItem(
                            title = "Teléfono",
                            subtitle = uiState.telefonoEmpresa.ifEmpty { "No configurado" },
                            icon = Icons.Default.Phone,
                            onClick = { viewModel.mostrarDialogoTelefono() }
                        ),
                        ConfiguracionItem(
                            title = "Email",
                            subtitle = uiState.emailEmpresa.ifEmpty { "No configurado" },
                            icon = Icons.Default.Email,
                            onClick = { viewModel.mostrarDialogoEmail() }
                        ),
                        ConfiguracionItem(
                            title = "RUC",
                            subtitle = uiState.rucEmpresa.ifEmpty { "No configurado" },
                            icon = Icons.Default.AccountBox,
                            onClick = { viewModel.mostrarDialogoRuc() }
                        )
                    )
                )
            }
            
            // Configuración de Impresión
            item {
                ConfiguracionSection(
                    title = "Configuración de Impresión",
                    items = listOf(
                        ConfiguracionItem(
                            title = "Impresora predeterminada",
                            subtitle = uiState.impresoraPredeterminada.ifEmpty { "No configurado" },
                            icon = Icons.Default.Settings,
                            onClick = { viewModel.mostrarDialogoImpresora() }
                        ),
                        ConfiguracionItem(
                            title = "Tamaño de papel",
                            subtitle = uiState.tamanoPapel,
                            icon = Icons.Default.List,
                            onClick = { viewModel.mostrarDialogoTamanoPapel() }
                        )
                    )
                )
            }
            
            // Impresoras Disponibles
            item {
                PrinterDiscoverySection(
                    bluetoothPrinters = bluetoothPrinters,
                    wifiPrinters = wifiPrinters,
                    connectedBluetoothPrinter = connectedBluetoothPrinter,
                    connectedWiFiPrinter = connectedWiFiPrinter,
                    isBluetoothScanning = isBluetoothScanning,
                    isWiFiScanning = isWiFiScanning,
                    onStartBluetoothScan = { viewModel.iniciarDeteccionBluetooth() },
                    onStopBluetoothScan = { viewModel.detenerDeteccionBluetooth() },
                    onStartWiFiScan = { viewModel.iniciarDeteccionWiFi() },
                    onStopWiFiScan = { viewModel.detenerDeteccionWiFi() },
                    onConnectBluetooth = { printer -> viewModel.conectarImpresoraBluetooth(printer) },
                    onConnectWiFi = { printer -> viewModel.conectarImpresoraWiFi(printer) },
                    onDisconnect = { viewModel.desconectarImpresora() },
                    onPrintTest = { viewModel.imprimirTicketPrueba() }
                )
            }
            
            // Mostrar progreso de sincronización si está activa
            if (uiState.isSyncing && uiState.syncMessage.isNotEmpty()) {
                item {
                    SyncStatusCard(
                        isLoading = uiState.isSyncing,
                        message = uiState.syncMessage,
                        progress = uiState.syncProgress
                    )
                }
            }
            
            // Configuración de Firebase
            item {
                ConfiguracionSection(
                    title = "Sincronización",
                    items = listOf(
                        ConfiguracionItem(
                            title = "Estado de Firebase",
                            subtitle = if (uiState.firebaseConectado) "Conectado" else "Desconectado",
                            icon = Icons.Default.Settings,
                            onClick = { viewModel.verificarConexionFirebase() }
                        ),
                        ConfiguracionItem(
                            title = "Sincronización automática",
                            subtitle = if (uiState.sincronizacionAutomatica) "Activada" else "Desactivada",
                            icon = Icons.Default.Refresh,
                            onClick = { viewModel.toggleSincronizacionAutomatica() }
                        ),
                        ConfiguracionItem(
                            title = "Sincronización completa",
                            subtitle = if (uiState.isSyncing) "Sincronizando..." else "Sincronizar todas las entidades",
                            icon = Icons.Default.Refresh,
                            onClick = { viewModel.sincronizarConFirebase() },
                            isLoading = uiState.isSyncing
                        ),
                        ConfiguracionItem(
                            title = "Última sincronización",
                            subtitle = uiState.ultimaSincronizacion.ifEmpty { "Nunca" },
                            icon = Icons.Default.DateRange,
                            onClick = { }
                        )
                    )
                )
            }
            
            // Configuración de la Aplicación
            item {
                ConfiguracionSection(
                    title = "Aplicación",
                    items = listOf(
                        ConfiguracionItem(
                            title = "Versión",
                            subtitle = uiState.versionApp,
                            icon = Icons.Default.Info,
                            onClick = { }
                        ),
                        ConfiguracionItem(
                                  title = "Respaldo de datos",
                                  subtitle = "Exportar datos locales",
                                  icon = Icons.Default.Settings,
                                  onClick = { viewModel.exportarDatos() },
                                  isLoading = uiState.isLoading
                              ),
                        ConfiguracionItem(
                                  title = "Restaurar datos",
                                  subtitle = "Importar datos desde archivo",
                                  icon = Icons.Default.Refresh,
                                  onClick = { backupFileLauncher.launch("application/json") }
                              )
                    )
                )
            }
        }
    }
    
    // Diálogo de información del respaldo
    if (showBackupInfoDialog) {
        BackupInfoDialog(
            backupInfo = backupInfo,
            onConfirm = {
                selectedBackupUri?.let { uri ->
                    viewModel.importarDatos(uri)
                }
                showBackupInfoDialog = false
                selectedBackupUri = null
            },
            onDismiss = {
                showBackupInfoDialog = false
                selectedBackupUri = null
            }
        )
    }
    
    // Diálogos
    if (uiState.mostrarDialogoNombreEmpresa) {
        TextInputDialog(
            title = "Nombre de la Empresa",
            value = uiState.nombreEmpresa,
            onValueChange = { viewModel.actualizarNombreEmpresa(it) },
            onDismiss = { viewModel.ocultarDialogos() },
            onConfirm = { viewModel.guardarNombreEmpresa() }
        )
    }
    
    if (uiState.mostrarDialogoDireccion) {
        TextInputDialog(
            title = "Dirección",
            value = uiState.direccionEmpresa,
            onValueChange = { viewModel.actualizarDireccion(it) },
            onDismiss = { viewModel.ocultarDialogos() },
            onConfirm = { viewModel.guardarDireccion() }
        )
    }
    
    if (uiState.mostrarDialogoTelefono) {
        TextInputDialog(
            title = "Teléfono",
            value = uiState.telefonoEmpresa,
            onValueChange = { viewModel.actualizarTelefono(it) },
            onDismiss = { viewModel.ocultarDialogos() },
            onConfirm = { viewModel.guardarTelefono() }
        )
    }
    
    if (uiState.mostrarDialogoEmail) {
        TextInputDialog(
            title = "Email",
            value = uiState.emailEmpresa,
            onValueChange = { viewModel.actualizarEmail(it) },
            onDismiss = { viewModel.ocultarDialogos() },
            onConfirm = { viewModel.guardarEmail() }
        )
    }
    
    if (uiState.mostrarDialogoRuc) {
        TextInputDialog(
            title = "RUC",
            value = uiState.rucEmpresa,
            onValueChange = { viewModel.actualizarRuc(it) },
            onDismiss = { viewModel.ocultarDialogos() },
            onConfirm = { viewModel.guardarRuc() }
        )
    }
    
    if (uiState.mostrarDialogoImpresora) {
        TextInputDialog(
            title = "Impresora Predeterminada",
            value = uiState.impresoraPredeterminada,
            onValueChange = { viewModel.actualizarImpresoraPredeterminada(it) },
            onDismiss = { viewModel.ocultarDialogos() },
            onConfirm = { viewModel.guardarImpresoraPredeterminada() }
        )
    }
    
    if (uiState.mostrarDialogoTamanoPapel) {
        PaperSizeSelectionDialog(
            currentSize = uiState.tamanoPapel,
            onSizeSelected = { viewModel.actualizarTamanoPapel(it) },
            onDismiss = { viewModel.ocultarDialogos() },
            onConfirm = { viewModel.guardarTamanoPapel() }
        )
    }
    
    // Mostrar mensaje de éxito/error
    uiState.mensaje?.let { mensaje ->
        LaunchedEffect(mensaje) {
            snackbarHostState.showSnackbar(mensaje)
            viewModel.limpiarMensaje()
        }
    }
}
}

@Composable
private fun ConfiguracionHeader() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column {
                Text(
                    text = "Configuración",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Personaliza tu aplicación",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ConfiguracionSection(
    title: String,
    items: List<ConfiguracionItem>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            items.forEachIndexed { index, item ->
                ConfiguracionItemRow(
                    item = item
                )
                
                if (index < items.size - 1) {
                    Divider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ConfiguracionItemRow(
    item: ConfiguracionItem
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { if (!item.isLoading) item.onClick() }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        
        Spacer(modifier = Modifier.width(16.dp))
        
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = if (item.isLoading) "Sincronizando..." else item.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        
        if (item.isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary
            )
        } else {
            Icon(
                imageVector = Icons.Default.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun TextInputDialog(
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                label = { Text(title) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm
            ) {
                Text("Guardar")
            }
        },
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
private fun BackupInfoDialog(
    backupInfo: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Confirmar Importación",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column {
                Text(
                    text = backupInfo,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(16.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Esta acción reemplazará todos los datos actuales",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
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
                Text("Importar")
            }
        },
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
private fun PaperSizeSelectionDialog(
    currentSize: String,
    onSizeSelected: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val paperSizes = listOf(
        "A4" to "A4 (210 × 297 mm)",
        "A5" to "A5 (148 × 210 mm)",
        "Letter" to "Letter (8.5 × 11 in)",
        "Legal" to "Legal (8.5 × 14 in)",
        "Ticket" to "Ticket (80mm)"
    )
    
    var selectedSize by remember { mutableStateOf(currentSize) }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Tamaño de Papel",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column {
                Text(
                    text = "Selecciona el tamaño de papel para impresión:",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                
                paperSizes.forEach { (size, description) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedSize = size }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedSize == size,
                            onClick = { selectedSize = size }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = size,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSizeSelected(selectedSize)
                    onConfirm()
                }
            ) {
                Text("Guardar")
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
private fun PrinterDiscoverySection(
    bluetoothPrinters: List<PrinterDevice>,
    wifiPrinters: List<WiFiPrinterDevice>,
    connectedBluetoothPrinter: PrinterDevice?,
    connectedWiFiPrinter: WiFiPrinterDevice?,
    isBluetoothScanning: Boolean,
    isWiFiScanning: Boolean,
    onStartBluetoothScan: () -> Unit,
    onStopBluetoothScan: () -> Unit,
    onStartWiFiScan: () -> Unit,
    onStopWiFiScan: () -> Unit,
    onConnectBluetooth: (PrinterDevice) -> Unit,
    onConnectWiFi: (WiFiPrinterDevice) -> Unit,
    onDisconnect: () -> Unit,
    onPrintTest: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Impresoras Disponibles",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Sección Bluetooth
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Bluetooth",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
                
                Row {
                    if (isBluetoothScanning) {
                        IconButton(onClick = onStopBluetoothScan) {
                            Icon(Icons.Default.Close, contentDescription = "Detener búsqueda")
                        }
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        IconButton(onClick = onStartBluetoothScan) {
                            Icon(Icons.Default.Search, contentDescription = "Buscar impresoras")
                        }
                    }
                }
            }
            
            // Lista de impresoras Bluetooth
            if (bluetoothPrinters.isNotEmpty()) {
                bluetoothPrinters.forEach { printer ->
                    PrinterItem(
                        name = printer.name,
                        address = printer.address,
                        isConnected = connectedBluetoothPrinter?.address == printer.address,
                        onConnect = { onConnectBluetooth(printer) },
                        onDisconnect = onDisconnect
                    )
                }
            } else if (!isBluetoothScanning) {
                Text(
                    text = "No se encontraron impresoras Bluetooth",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Sección WiFi
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "WiFi",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
                
                Row {
                    if (isWiFiScanning) {
                        IconButton(onClick = onStopWiFiScan) {
                            Icon(Icons.Default.Close, contentDescription = "Detener búsqueda")
                        }
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        IconButton(onClick = onStartWiFiScan) {
                            Icon(Icons.Default.Search, contentDescription = "Buscar impresoras")
                        }
                    }
                }
            }
            
            // Lista de impresoras WiFi
            if (wifiPrinters.isNotEmpty()) {
                wifiPrinters.forEach { printer ->
                    PrinterItem(
                        name = printer.name,
                        address = printer.ipAddress,
                        isConnected = connectedWiFiPrinter?.ipAddress == printer.ipAddress,
                        onConnect = { onConnectWiFi(printer) },
                        onDisconnect = onDisconnect
                    )
                }
            } else if (!isWiFiScanning) {
                Text(
                    text = "No se encontraron impresoras WiFi",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
            
            // Botón de prueba si hay impresora conectada
            if (connectedBluetoothPrinter != null || connectedWiFiPrinter != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onPrintTest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Imprimir Ticket de Prueba")
                }
            }
        }
    }
}

@Composable
private fun PrinterItem(
    name: String,
    address: String,
    isConnected: Boolean,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isConnected) 
                MaterialTheme.colorScheme.primaryContainer 
            else 
                MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = address,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            if (isConnected) {
                Row {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = "Conectado",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = onDisconnect) {
                        Text("Desconectar")
                    }
                }
            } else {
                TextButton(onClick = onConnect) {
                    Text("Conectar")
                }
            }
        }
    }
}

data class ConfiguracionItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
    val isLoading: Boolean = false
)

// Preview Composables
@Preview(showBackground = true)
@Composable
fun ConfiguracionItemRowPreview() {
    MaterialTheme {
        ConfiguracionItemRow(
            item = ConfiguracionItem(
                title = "Información de la Empresa",
                subtitle = "Configurar datos de la empresa",
                icon = Icons.Default.Settings,
                onClick = {}
            )
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ConfiguracionItemRowLoadingPreview() {
    MaterialTheme {
        ConfiguracionItemRow(
            item = ConfiguracionItem(
                title = "Sincronización",
                subtitle = "Sincronizando datos...",
                icon = Icons.Default.Refresh,
                onClick = {},
                isLoading = true
            )
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ConfiguracionSectionPreview() {
    MaterialTheme {
        ConfiguracionSection(
            title = "General",
            items = listOf(
                ConfiguracionItem(
                    title = "Información de la Empresa",
                    subtitle = "Configurar datos de la empresa",
                    icon = Icons.Default.Settings,
                    onClick = {}
                ),
                ConfiguracionItem(
                    title = "Configuración de Impresión",
                    subtitle = "Tamaño de papel y formato",
                    icon = Icons.Default.Settings,
                    onClick = {}
                )
            )
        )
    }
}

@Preview(showBackground = true)
@Composable
fun PrinterItemPreview() {
    MaterialTheme {
        Column {
            PrinterItem(
                name = "Impresora Bluetooth",
                address = "00:11:22:33:44:55",
                isConnected = true,
                onConnect = {},
                onDisconnect = {}
            )
            Spacer(modifier = Modifier.height(8.dp))
            PrinterItem(
                name = "Impresora WiFi",
                address = "192.168.1.100",
                isConnected = false,
                onConnect = {},
                onDisconnect = {}
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ConfiguracionHeaderPreview() {
    MaterialTheme {
        ConfiguracionHeader()
    }
}