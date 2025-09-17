package com.brayandeveloper.tuyyojoyeria.presentation.screen

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.brayandeveloper.tuyyojoyeria.presentation.viewmodel.TicketViewModel
import com.brayandeveloper.tuyyojoyeria.presentation.viewmodel.VentaViewModel
import com.brayandeveloper.tuyyojoyeria.presentation.components.KeyboardDismissHandler
import com.brayandeveloper.tuyyojoyeria.ui.theme.*
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TicketsScreen(
    ticketViewModel: TicketViewModel = hiltViewModel(),
    ventaViewModel: VentaViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by ticketViewModel.uiState.collectAsState()
    val ventasRecientes by ventaViewModel.ventasRecientes.collectAsState()
    
    var mostrarDialogoVenta by remember { mutableStateOf(false) }
    var mostrarDialogoTelefono by remember { mutableStateOf(false) }
    var ventaSeleccionada by remember { mutableLongStateOf(0L) }
    var numeroTelefono by remember { mutableStateOf("") }
    var tipoCompartir by remember { mutableStateOf(TipoCompartir.PDF_WHATSAPP) }
    
    // Launcher para abrir WhatsApp
    val whatsAppLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        ticketViewModel.limpiarIntent()
    }
    
    // Observar intent de WhatsApp
    LaunchedEffect(uiState.intentWhatsApp) {
        uiState.intentWhatsApp?.let { intent ->
            try {
                whatsAppLauncher.launch(intent)
            } catch (e: Exception) {
                // Manejar error si WhatsApp no está instalado
            }
        }
    }
    
    // Cargar ventas recientes al iniciar
    LaunchedEffect(Unit) {
        ventaViewModel.cargarVentasRecientes()
    }
    
    // Abrir PDF cuando se genera exitosamente
    LaunchedEffect(uiState.ticketGenerado, uiState.rutaArchivo) {
        if (uiState.ticketGenerado && !uiState.rutaArchivo.isNullOrEmpty()) {
            try {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        File(uiState.rutaArchivo)
                    )
                    setDataAndType(uri, "application/pdf")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(intent)
            } catch (e: Exception) {
                // Si no hay app para abrir PDF, mostrar mensaje
                Toast.makeText(context, "No se encontró una aplicación para abrir PDF", Toast.LENGTH_SHORT).show()
            }
            // Limpiar el estado después de abrir
            ticketViewModel.limpiarTicketGenerado()
        }
    }
    
    KeyboardDismissHandler(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp)
        ) {
        // Header
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Tickets Digitales",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Generar y compartir tickets de venta",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    
                    Icon(
                        imageVector = Icons.Default.List,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Botones de acción
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = { mostrarDialogoVenta = true },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Generar Ticket")
            }
            
            OutlinedButton(
                onClick = { 
                    // Refrescar lista de tickets guardados
                    ventaViewModel.cargarVentasRecientes()
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Actualizar")
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Estado de carga
        if (uiState.isLoading) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Generando ticket...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        
        // Lista de ventas recientes
        if (ventasRecientes.isNotEmpty()) {
            Text(
                text = "Ventas Recientes",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(vertical = 8.dp)
            )
            
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ventasRecientes) { venta ->
                    VentaTicketCard(
                        venta = venta,
                        onGenerarTicket = { ventaId ->
                            ventaSeleccionada = ventaId
                            tipoCompartir = TipoCompartir.SOLO_PDF
                            ticketViewModel.generarTicketPDF(ventaId)
                        },
                        onCompartirWhatsApp = { ventaId ->
                            ventaSeleccionada = ventaId
                            tipoCompartir = TipoCompartir.PDF_WHATSAPP
                            mostrarDialogoTelefono = true
                        }
                    )
                }
            }
        } else {
            // Estado vacío
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.List,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No hay ventas recientes",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Las ventas aparecerán aquí para generar tickets",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
        }
    }
    
    // Diálogo para seleccionar venta
    if (mostrarDialogoVenta) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoVenta = false },
            title = {
                Text("Seleccionar Venta")
            },
            text = {
                LazyColumn {
                    items(ventasRecientes) { venta ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            onClick = {
                                ventaSeleccionada = venta.id
                                mostrarDialogoVenta = false
                                mostrarDialogoTelefono = true
                            }
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Text(
                                    text = "Ticket #${venta.id}",
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(venta.fechaVenta)),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "Total: $${String.format("%.2f", venta.totalVenta)}",
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { mostrarDialogoVenta = false }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
    
    // Diálogo para ingresar teléfono
    if (mostrarDialogoTelefono) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoTelefono = false },
            title = {
                Text("Compartir por WhatsApp")
            },
            text = {
                Column {
                    Text(
                        text = "Ingrese el número de teléfono (opcional):",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    
                    OutlinedTextField(
                        value = numeroTelefono,
                        onValueChange = { numeroTelefono = it },
                        label = { Text("Número de teléfono") },
                        placeholder = { Text("+57 300 123 4567") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Text(
                        text = "Si no ingresa un número, se abrirá WhatsApp para seleccionar el contacto.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Row {
                    TextButton(
                        onClick = {
                            mostrarDialogoTelefono = false
                            numeroTelefono = ""
                        }
                    ) {
                        Text("Cancelar")
                    }
                    
                    Spacer(modifier = Modifier.width(8.dp))
                    
                    Button(
                        onClick = {
                            mostrarDialogoTelefono = false
                            when (tipoCompartir) {
                                TipoCompartir.PDF_WHATSAPP -> {
                                    ticketViewModel.compartirPorWhatsApp(
                                        numeroTelefono = numeroTelefono.ifBlank { null }
                                    )
                                }
                                TipoCompartir.SOLO_MENSAJE -> {
                                    ticketViewModel.compartirSoloMensaje(
                                        numeroTelefono = numeroTelefono.ifBlank { null }
                                    )
                                }
                                TipoCompartir.SOLO_PDF -> {
                                    ticketViewModel.generarTicketPDF(ventaSeleccionada)
                                }
                            }
                            numeroTelefono = ""
                        }
                    ) {
                        Text("Compartir")
                    }
                }
            }
        )
    }
    
    // Mostrar errores
    uiState.error?.let { error ->
        LaunchedEffect(error) {
            // Aquí podrías mostrar un Snackbar
            ticketViewModel.limpiarError()
        }
    }
    
    // Mostrar mensajes de éxito
    uiState.mensaje?.let { mensaje ->
        LaunchedEffect(mensaje) {
            // Aquí podrías mostrar un Snackbar
            ticketViewModel.limpiarMensaje()
        }
    }
}

@Composable
fun VentaTicketCard(
    venta: com.brayandeveloper.tuyyojoyeria.data.database.entities.VentaEntity,
    onGenerarTicket: (Long) -> Unit,
    onCompartirWhatsApp: (Long) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Ticket #${venta.id}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    
                    Text(
                        text = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(venta.fechaVenta)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    Text(
                        text = "Total: $${String.format("%.2f", venta.totalVenta)}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (venta.estado == "PENDIENTE") MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                    )
                    
                    if (venta.estado == "PENDIENTE") {
                        Text(
                            text = "Saldo: $${String.format("%.2f", venta.saldoPendiente)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (venta.saldoPendiente > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }
                }
                
                // Estado de la venta
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = when {
                        venta.estado == "PENDIENTE" && venta.saldoPendiente > 0 -> MaterialTheme.colorScheme.error.copy(alpha = 0.1f)
                         venta.estado == "PENDIENTE" && venta.saldoPendiente <= 0 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                    }
                ) {
                    Text(
                        text = when {
                            venta.estado == "PENDIENTE" && venta.saldoPendiente > 0 -> "Pendiente"
                            venta.estado == "PENDIENTE" && venta.saldoPendiente <= 0 -> "Pagado"
                            else -> "Contado"
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = when {
                            venta.estado == "PENDIENTE" && venta.saldoPendiente > 0 -> MaterialTheme.colorScheme.error
                              venta.estado == "PENDIENTE" && venta.saldoPendiente <= 0 -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.primary
                        }
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Botones de acción
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onGenerarTicket(venta.id) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("PDF")
                }
                
                Button(
                    onClick = { onCompartirWhatsApp(venta.id) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("WhatsApp")
                }
            }
        }
    }
}

enum class TipoCompartir {
    PDF_WHATSAPP,
    SOLO_MENSAJE,
    SOLO_PDF
}

// Preview Composables
@Preview(showBackground = true)
@Composable
fun VentaTicketCardPreview() {
    MaterialTheme {
        VentaTicketCard(
            venta = com.brayandeveloper.tuyyojoyeria.data.database.entities.VentaEntity(
                clienteId = 1,
                numeroVenta = "VE0001",
                totalVenta = 1500000.0,
                descuento = 0.0,
                subtotal = 1500000.0,
                montoPagado = 1500000.0,
                saldoPendiente = 0.0,
                estado = "COMPLETADA",
                metodoPago = "EFECTIVO",
                observaciones = "Venta de contado"
            ),
            onGenerarTicket = {},
            onCompartirWhatsApp = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun VentaTicketCardCreditoPreview() {
    MaterialTheme {
        VentaTicketCard(
            venta = com.brayandeveloper.tuyyojoyeria.data.database.entities.VentaEntity(
                clienteId = 2,
                numeroVenta = "VE0002",
                totalVenta = 2500000.0,
                descuento = 10.0,
                subtotal = 2250000.0,
                montoPagado = 0.0,
                saldoPendiente = 2250000.0,
                estado = "PENDIENTE",
                metodoPago = "CREDITO",
                observaciones = "Venta a crédito con descuento"
            ),
            onGenerarTicket = {},
            onCompartirWhatsApp = {}
        )
    }
}