package com.brayandeveloper.tuyyojoyeria.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brayandeveloper.tuyyojoyeria.domain.repository.AlertType
import com.brayandeveloper.tuyyojoyeria.domain.repository.AlertPriority
import com.brayandeveloper.tuyyojoyeria.presentation.viewmodel.NotificationViewModel
import com.brayandeveloper.tuyyojoyeria.presentation.viewmodel.AlertaUI
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationScreen(
    onNavigateToInventory: () -> Unit = {},
    onNavigateToCredits: () -> Unit = {},
    viewModel: NotificationViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val alertasEnTiempoReal by viewModel.alertasEnTiempoReal.collectAsStateWithLifecycle()
    val contadorCriticas by viewModel.contadorAlertasCriticas.collectAsStateWithLifecycle()
    
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Todas", "Stock Bajo", "Deudas", "Críticas")
    
    LaunchedEffect(Unit) {
        viewModel.refrescarAlertas()
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        NotificationHeader(
            contadorCriticas = contadorCriticas,
            onRefresh = { viewModel.refrescarAlertas() },
            onSendNotifications = { viewModel.enviarNotificacionesCriticas() }
        )
        
        // Tabs
        TabRow(
            selectedTabIndex = selectedTab,
            modifier = Modifier.fillMaxWidth()
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { 
                        Text(
                            text = title,
                            fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                )
            }
        }
        
        // Content
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            when {
                uiState.isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                
                uiState.error != null -> {
                    val errorMessage = uiState.error
                    if (errorMessage != null) {
                        ErrorMessage(
                            error = errorMessage,
                            onRetry = { viewModel.refrescarAlertas() },
                            onDismiss = { viewModel.limpiarError() }
                        )
                    }
                }
                
                else -> {
                    val alertasFiltradas = when (selectedTab) {
                        0 -> alertasEnTiempoReal // Todas
                        1 -> viewModel.getAlertasStockBajo() // Stock Bajo
                        2 -> viewModel.getAlertasDeudas() // Deudas
                        3 -> viewModel.getAlertasPorPrioridad(AlertPriority.HIGH) + 
                             viewModel.getAlertasPorPrioridad(AlertPriority.CRITICAL) // Críticas
                        else -> alertasEnTiempoReal
                    }
                    
                    if (alertasFiltradas.isEmpty()) {
                        EmptyNotifications(selectedTab = selectedTab)
                    } else {
                        NotificationList(
                            alertas = alertasFiltradas,
                            onAlertaClick = { alerta ->
                                when (alerta.tipo) {
                                    AlertType.STOCK_BAJO -> onNavigateToInventory()
                                    AlertType.DEUDA_PROXIMA_VENCER, AlertType.DEUDA_VENCIDA -> onNavigateToCredits()
                                    else -> {}
                                }
                                viewModel.marcarAlertaComoVista(alerta.id)
                            },
                            onDismissAlerta = { alertaId ->
                                viewModel.marcarAlertaComoVista(alertaId)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationHeader(
    contadorCriticas: Int,
    onRefresh: () -> Unit,
    onSendNotifications: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Notificaciones",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    
                    if (contadorCriticas > 0) {
                        Text(
                            text = "$contadorCriticas alertas críticas",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        Text(
                            text = "Todo bajo control",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                
                Row {
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Actualizar"
                        )
                    }
                    
                    if (contadorCriticas > 0) {
                        IconButton(onClick = onSendNotifications) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Enviar notificaciones",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationList(
    alertas: List<AlertaUI>,
    onAlertaClick: (AlertaUI) -> Unit,
    onDismissAlerta: (String) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(
            items = alertas,
            key = { it.id }
        ) { alerta ->
            NotificationCard(
                alerta = alerta,
                onClick = { onAlertaClick(alerta) },
                onDismiss = { onDismissAlerta(alerta.id) }
            )
        }
    }
}

@Composable
private fun NotificationCard(
    alerta: AlertaUI,
    onClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val priorityColor = when (alerta.prioridad) {
        AlertPriority.LOW -> Color(0xFF4CAF50)
        AlertPriority.MEDIUM -> Color(0xFFFF9800)
        AlertPriority.HIGH -> Color(0xFFF44336)
        AlertPriority.CRITICAL -> Color(0xFFD32F2F)
    }
    
    val icon = when (alerta.tipo) {
        AlertType.STOCK_BAJO -> Icons.Default.List
        AlertType.DEUDA_PROXIMA_VENCER -> Icons.Default.DateRange
        AlertType.DEUDA_VENCIDA -> Icons.Default.Warning
        AlertType.SISTEMA -> Icons.Default.Info
    }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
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
            // Indicador de prioridad
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(priorityColor)
            )
            
            Spacer(modifier = Modifier.width(12.dp))
            
            // Icono
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = priorityColor,
                modifier = Modifier.size(24.dp)
            )
            
            Spacer(modifier = Modifier.width(12.dp))
            
            // Contenido
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = alerta.titulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                
                Text(
                    text = alerta.mensaje,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                
                Spacer(modifier = Modifier.height(4.dp))
                
                Text(
                    text = formatTimestamp(alerta.timestamp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
            
            // Botón de acción
            alerta.accion?.let { accion ->
                OutlinedButton(
                    onClick = onClick,
                    modifier = Modifier.padding(start = 8.dp)
                ) {
                    Text(
                        text = accion,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            
            // Botón de cerrar
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cerrar",
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyNotifications(
    selectedTab: Int
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        val (icon, title, subtitle) = when (selectedTab) {
            1 -> Triple(
                Icons.Default.List,
                "Sin alertas de stock",
                "Todos los productos tienen stock suficiente"
            )
            2 -> Triple(
                Icons.Default.DateRange,
                "Sin alertas de deudas",
                "No hay deudas próximas a vencer"
            )
            3 -> Triple(
                Icons.Default.CheckCircle,
                "Sin alertas críticas",
                "Todo está funcionando correctamente"
            )
            else -> Triple(
                Icons.Default.Notifications,
                "Sin notificaciones",
                "No hay alertas en este momento"
            )
        }
        
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.outline
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.outline
        )
    }
}

@Composable
private fun ErrorMessage(
    error: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Error",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontWeight = FontWeight.Bold
                    )
                    
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
                
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cerrar",
                        tint = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text("Reintentar")
            }
        }
    }
}

private fun formatTimestamp(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp
    
    return when {
        diff < 60_000 -> "Hace un momento"
        diff < 3600_000 -> "Hace ${diff / 60_000} min"
        diff < 86400_000 -> "Hace ${diff / 3600_000} h"
        else -> {
            val formatter = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
            formatter.format(Date(timestamp))
        }
    }
}

// Preview Composables
@Preview(showBackground = true)
@Composable
fun NotificationCardPreview() {
    MaterialTheme {
        NotificationCard(
            alerta = AlertaUI(
                id = "1",
                titulo = "Stock Bajo",
                mensaje = "El producto Anillo de Oro tiene solo 2 unidades disponibles",
                tipo = AlertType.STOCK_BAJO,
                prioridad = AlertPriority.HIGH,
                timestamp = System.currentTimeMillis(),
                icono = "inventory",
                color = "#F44336",
                accion = "Ver Inventario"
            ),
            onClick = {},
            onDismiss = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun NotificationCardCriticaPreview() {
    MaterialTheme {
        NotificationCard(
            alerta = AlertaUI(
                id = "2",
                titulo = "Deuda Vencida",
                mensaje = "El cliente Juan Pérez tiene una deuda vencida de $500,000",
                tipo = AlertType.DEUDA_VENCIDA,
                prioridad = AlertPriority.CRITICAL,
                timestamp = System.currentTimeMillis() - 86400000, // 1 día atrás
                icono = "warning",
                color = "#D32F2F",
                accion = "Ver Créditos"
            ),
            onClick = {},
            onDismiss = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun NotificationHeaderPreview() {
    MaterialTheme {
        NotificationHeader(
            contadorCriticas = 3,
            onRefresh = {},
            onSendNotifications = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun EmptyNotificationsPreview() {
    MaterialTheme {
        EmptyNotifications(selectedTab = 0)
    }
}

@Preview(showBackground = true)
@Composable
fun ErrorMessagePreview() {
    MaterialTheme {
        ErrorMessage(
            error = "Error al cargar las notificaciones. Verifica tu conexión.",
            onRetry = {},
            onDismiss = {}
        )
    }
}