package com.brayandeveloper.tuyyojoyeria.presentation.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.brayandeveloper.tuyyojoyeria.presentation.viewmodel.CreditoViewModel
import com.brayandeveloper.tuyyojoyeria.presentation.components.KeyboardDismissHandler
import com.brayandeveloper.tuyyojoyeria.ads.InterstitialAdManager
import androidx.compose.ui.platform.LocalContext
import com.brayandeveloper.tuyyojoyeria.presentation.viewmodel.VentaCredito
import com.brayandeveloper.tuyyojoyeria.data.database.entities.AbonoEntity
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreditoScreen(
    viewModel: CreditoViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val selectedVenta by viewModel.selectedVenta.collectAsState()
    
    var showAbonoDialog by remember { mutableStateOf(false) }
    var selectedVentaForAbono by remember { mutableStateOf<VentaCredito?>(null) }
    
    KeyboardDismissHandler(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
        // Header con resumen
        CreditoHeader(
            totalDeudas = uiState.totalDeudas,
            totalAbonos = uiState.totalAbonos,
            cantidadVentas = uiState.ventasCredito.size
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Tabs para alternar entre ventas a crédito y abonos recientes
        var selectedTab by remember { mutableStateOf(0) }
        val tabs = listOf("Ventas a Crédito", "Abonos Recientes")
        
        TabRow(
            selectedTabIndex = selectedTab,
            modifier = Modifier.fillMaxWidth()
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title) }
                )
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Contenido según la tab seleccionada
        when (selectedTab) {
            0 -> {
                // Lista de ventas a crédito
                if (uiState.isLoading) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else if (uiState.ventasCredito.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Default.Settings,
                        title = "No hay ventas a crédito",
                        description = "Las ventas a crédito aparecerán aquí"
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(uiState.ventasCredito) { ventaCredito ->
                            VentaCreditoCard(
                                ventaCredito = ventaCredito,
                                onAbonoClick = {
                                    selectedVentaForAbono = ventaCredito
                                    showAbonoDialog = true
                                },
                                onDetalleClick = {
                                    viewModel.seleccionarVenta(ventaCredito)
                                }
                            )
                        }
                    }
                }
            }
            1 -> {
                // Lista de abonos recientes
                if (uiState.abonosRecientes.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Default.Settings,
                        title = "No hay abonos recientes",
                        description = "Los abonos de los últimos 30 días aparecerán aquí"
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(uiState.abonosRecientes) { abono ->
                            AbonoCard(abono = abono)
                        }
                    }
                }
            }
        }
        }
    }
    
    // Diálogo para registrar abono
    if (showAbonoDialog && selectedVentaForAbono != null) {
        AbonoDialog(
            ventaCredito = selectedVentaForAbono!!,
            onDismiss = {
                showAbonoDialog = false
                selectedVentaForAbono = null
            },
            onConfirm = { monto, metodoPago, notas ->
                viewModel.registrarAbono(
                    ventaId = selectedVentaForAbono!!.venta.id,
                    montoAbono = monto,
                    metodoPago = metodoPago,
                    notas = notas
                )
                showAbonoDialog = false
                selectedVentaForAbono = null
            }
        )
    }
    
    // Mostrar errores
    uiState.error?.let { error ->
        LaunchedEffect(error) {
            // Aquí podrías mostrar un SnackBar
        }
    }
}

@Composable
fun CreditoHeader(
    totalDeudas: Double,
    totalAbonos: Double,
    cantidadVentas: Int
) {
    val formatter = NumberFormat.getCurrencyInstance(Locale("es", "CO"))
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Resumen de Créditos",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Total Deudas",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatter.format(totalDeudas),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                
                Column {
                    Text(
                        text = "Total Abonos",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatter.format(totalAbonos),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF4CAF50)
                    )
                }
                
                Column {
                    Text(
                        text = "Ventas Pendientes",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = cantidadVentas.toString(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VentaCreditoCard(
    ventaCredito: VentaCredito,
    onAbonoClick: () -> Unit,
    onDetalleClick: () -> Unit
) {
    val formatter = NumberFormat.getCurrencyInstance(Locale("es", "CO"))
    val dateFormatter = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onDetalleClick
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Venta ${ventaCredito.venta.numeroVenta}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    
                    Text(
                        text = ventaCredito.cliente?.let { "${it.nombres} ${it.apellidos}" } ?: "Cliente no especificado",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    Text(
                        text = dateFormatter.format(Date(ventaCredito.venta.fechaVenta)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                Column(
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "Total: ${formatter.format(ventaCredito.venta.totalVenta)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Abonado: ${formatter.format(ventaCredito.totalAbonos)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF4CAF50)
                    )
                    Text(
                        text = "Pendiente: ${formatter.format(ventaCredito.saldoPendiente)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                OutlinedButton(
                    onClick = onAbonoClick,
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Abonar")
                }
            }
        }
    }
}

@Composable
fun AbonoCard(
    abono: AbonoEntity
) {
    val formatter = NumberFormat.getCurrencyInstance(Locale("es", "CO"))
    val dateFormatter = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = formatter.format(abono.montoAbono),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF4CAF50)
                )
                
                Text(
                    text = abono.metodoPago,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                Text(
                    text = dateFormatter.format(Date(abono.fechaAbono)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                abono.notas?.let { notas ->
                    if (notas.isNotBlank()) {
                        Text(
                            text = notas,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = null,
                tint = Color(0xFF4CAF50)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AbonoDialog(
    ventaCredito: VentaCredito,
    onDismiss: () -> Unit,
    onConfirm: (Double, String, String?) -> Unit
) {
    var monto by remember { mutableStateOf("") }
    var metodoPago by remember { mutableStateOf("EFECTIVO") }
    var notas by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    
    val metodosPago = listOf("EFECTIVO", "TRANSFERENCIA", "TARJETA")
    val formatter = NumberFormat.getCurrencyInstance(Locale("es", "CO"))
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Registrar Abono")
        },
        text = {
            Column {
                Text(
                    text = "Venta: ${ventaCredito.venta.numeroVenta}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Cliente: ${ventaCredito.cliente?.let { "${it.nombres} ${it.apellidos}" } ?: "No especificado"}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Saldo pendiente: ${formatter.format(ventaCredito.saldoPendiente)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                OutlinedTextField(
                    value = monto,
                    onValueChange = { monto = it },
                    label = { Text("Monto del abono") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = metodoPago,
                        onValueChange = { },
                        readOnly = true,
                        label = { Text("Método de pago") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        metodosPago.forEach { metodo ->
                            DropdownMenuItem(
                                text = { Text(metodo) },
                                onClick = {
                                    metodoPago = metodo
                                    expanded = false
                                }
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                OutlinedTextField(
                    value = notas,
                    onValueChange = { notas = it },
                    label = { Text("Notas (opcional)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val montoDouble = monto.toDoubleOrNull()
                    if (montoDouble != null && montoDouble > 0) {
                        onConfirm(montoDouble, metodoPago, notas.ifBlank { null })
                    }
                },
                enabled = monto.toDoubleOrNull()?.let { it > 0 } == true
            ) {
                Text("Registrar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        })
}

// Preview Composables
@Preview(showBackground = true)
@Composable
fun CreditoHeaderPreview() {
    MaterialTheme {
        CreditoHeader(
            totalDeudas = 2500000.0,
            totalAbonos = 800000.0,
            cantidadVentas = 5
        )
    }
}

@Preview(showBackground = true)
@Composable
fun VentaCreditoCardPreview() {
    MaterialTheme {
        VentaCreditoCard(
            ventaCredito = VentaCredito(
                venta = com.brayandeveloper.tuyyojoyeria.data.database.entities.VentaEntity(
                    numeroVenta = "V001",
                    totalVenta = 1500000.0,
                    subtotal = 1500000.0,
                    montoPagado = 750000.0,
                    saldoPendiente = 750000.0,
                    estado = "PENDIENTE",
                    metodoPago = "CREDITO"
                ),
                cliente = com.brayandeveloper.tuyyojoyeria.data.database.entities.ClienteEntity(
                    clienteId = "CL001",
                    nombres = "Juan",
                    apellidos = "Pérez",
                    dni = "87654321",
                    direccion = "Calle 456",
                    sexo = "M",
                    celular = "3001234567"
                ),
                totalAbonos = 750000.0,
                saldoPendiente = 750000.0,
                abonos = emptyList()
            ),
            onAbonoClick = {},
            onDetalleClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun AbonoCardPreview() {
    MaterialTheme {
        AbonoCard(
            abono = AbonoEntity(
                id = 1,
                ventaId = 1,
                montoAbono = 500000.0,
                fechaAbono = System.currentTimeMillis(),
                metodoPago = "EFECTIVO",
                notas = "Abono parcial",
                saldoAnterior = 1000000.0,
                saldoNuevo = 500000.0
            )
        )
    }
}

@Preview(showBackground = true)
@Composable
fun EmptyStateCardPreview() {
    MaterialTheme {
        EmptyStateCard(
            icon = Icons.Default.Info,
            title = "No hay ventas a crédito",
            description = "Las ventas realizadas a crédito aparecerán aquí"
        )
    }
}

@Preview(showBackground = true)
@Composable
fun AbonoDialogPreview() {
    MaterialTheme {
        AbonoDialog(
            ventaCredito = VentaCredito(
                venta = com.brayandeveloper.tuyyojoyeria.data.database.entities.VentaEntity(
                    numeroVenta = "V001",
                    totalVenta = 1200000.0,
                    subtotal = 1200000.0,
                    montoPagado = 600000.0,
                    saldoPendiente = 600000.0,
                    estado = "PENDIENTE",
                    metodoPago = "CREDITO"
                ),
                cliente = com.brayandeveloper.tuyyojoyeria.data.database.entities.ClienteEntity(
                    clienteId = "CL001",
                    nombres = "María",
                    apellidos = "García",
                    dni = "12345678",
                    direccion = "Calle 123",
                    sexo = "F",
                    celular = "3007654321"
                ),
                totalAbonos = 600000.0,
                saldoPendiente = 600000.0,
                abonos = emptyList()
            ),
            onDismiss = {},
            onConfirm = { _, _, _ -> }
        )
    }
}

@Composable
fun EmptyStateCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}