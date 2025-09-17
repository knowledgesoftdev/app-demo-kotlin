package com.brayandeveloper.tuyyojoyeria.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import com.brayandeveloper.tuyyojoyeria.domain.repository.ProductoVendido
import com.brayandeveloper.tuyyojoyeria.domain.repository.ClienteDeudor
import com.brayandeveloper.tuyyojoyeria.domain.repository.VentasPorPeriodo
import com.brayandeveloper.tuyyojoyeria.data.database.entities.ProductoEntity
import com.brayandeveloper.tuyyojoyeria.presentation.viewmodel.DashboardViewModel
import com.brayandeveloper.tuyyojoyeria.ui.components.AdBannerComponent
import com.brayandeveloper.tuyyojoyeria.ads.InterstitialAdManager
import androidx.compose.ui.platform.LocalContext
import java.text.NumberFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onNavigateToInventory: () -> Unit = {},
    onNavigateToSales: () -> Unit = {},
    onNavigateToCredits: () -> Unit = {},
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val productosStockBajo by viewModel.productosStockBajo.collectAsStateWithLifecycle()
    
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale("es", "CO")) }
    
    // Recargar datos cada vez que se navega a la pantalla
    LaunchedEffect(viewModel) {
        viewModel.refrescarDatos()
    }
    
    // Recargar datos cuando se regresa de otras pantallas
    LaunchedEffect(uiState.isLoading) {
        if (!uiState.isLoading && uiState.resumenFinanciero == null) {
            viewModel.refrescarDatos()
        }
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        DashboardHeader(
            onRefresh = { viewModel.refrescarDatos() }
        )
        
        if (uiState.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(16.dp)
            ) {
                // Resumen financiero
                item {
                    uiState.resumenFinanciero?.let { resumen ->
                        ResumenFinancieroCard(
                            resumen = resumen,
                            currencyFormat = currencyFormat
                        )
                    }
                }
                
                // Estadísticas rápidas
                item {
                    EstadisticasRapidasCard(
                        totalProductos = viewModel.getTotalProductos(),
                        totalClientes = viewModel.getTotalClientes(),
                        totalVentas = viewModel.getTotalVentas(),
                        ventasCredito = viewModel.getVentasCredito(),
                        onNavigateToInventory = onNavigateToInventory,
            onNavigateToSales = onNavigateToSales,
            onNavigateToCredits = onNavigateToCredits
                    )
                }
                
                // Anuncio Banner 1
                item {
                    AdBannerComponent(
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
                
                // Productos con stock bajo
                if (productosStockBajo.isNotEmpty()) {
                    item {
                        ProductosStockBajoCard(
                            productos = productosStockBajo,
                            onNavigateToInventory = onNavigateToInventory
                        )
                    }
                }
                
                // Productos más vendidos
                if (uiState.productosMasVendidos.isNotEmpty()) {
                    item {
                        ProductosMasVendidosCard(
                            productos = uiState.productosMasVendidos,
                            currencyFormat = currencyFormat
                        )
                    }
                }
                
                // Anuncio Banner 2
                item {
                    AdBannerComponent(
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
                
                // Clientes con más deudas
                if (uiState.clientesDeudores.isNotEmpty()) {
                    item {
                        ClientesDeudoresCard(
                            clientes = uiState.clientesDeudores,
                            currencyFormat = currencyFormat,
                            onNavigateToCredits = onNavigateToCredits
                        )
                    }
                }
                
                // Ventas por período
                if (uiState.ventasPorPeriodo.isNotEmpty()) {
                    item {
                        VentasPorPeriodoCard(
                            ventas = uiState.ventasPorPeriodo,
                            currencyFormat = currencyFormat,
                            periodoSeleccionado = uiState.periodoSeleccionado,
                            onCambiarPeriodo = { viewModel.cambiarPeriodo(it) }
                        )
                    }
                }
            }
        }
        
        // Mostrar error si existe
        uiState.error?.let { error ->
            LaunchedEffect(error) {
                // Aquí podrías mostrar un Snackbar
            }
        }
    }
}

@Composable
private fun DashboardHeader(
    onRefresh: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Dashboard",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Resumen de tu joyería",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                )
            }
            
            IconButton(
                onClick = onRefresh
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Refrescar",
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

@Composable
private fun ResumenFinancieroCard(
    resumen: com.brayandeveloper.tuyyojoyeria.domain.repository.ResumenFinanciero,
    currencyFormat: NumberFormat
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Resumen Financiero",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                FinancialMetricItem(
                    title = "Hoy",
                    value = currencyFormat.format(resumen.ventasHoy),
                    icon = Icons.Default.DateRange,
                    color = MaterialTheme.colorScheme.primary
                )
                
                FinancialMetricItem(
                    title = "Semana",
                    value = currencyFormat.format(resumen.ventasSemana),
                    icon = Icons.Default.DateRange,
                    color = MaterialTheme.colorScheme.secondary
                )
                
                FinancialMetricItem(
                    title = "Mes",
                    value = currencyFormat.format(resumen.ventasMes),
                    icon = Icons.Default.DateRange,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                FinancialMetricItem(
                    title = "Deudas",
                    value = currencyFormat.format(resumen.deudasPendientes),
                    icon = Icons.Default.Warning,
                    color = MaterialTheme.colorScheme.error
                )
                
                FinancialMetricItem(
                    title = "Stock Bajo",
                    value = "${resumen.productosStockBajo}",
                    icon = Icons.Default.List,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

@Composable
private fun FinancialMetricItem(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = color,
            modifier = Modifier.size(24.dp)
        )
        
        Spacer(modifier = Modifier.height(4.dp))
        
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

// Preview Composables
@Preview(showBackground = true)
@Composable
fun DashboardScreenPreview() {
    MaterialTheme {
        DashboardScreenContent()
    }
}

@Preview(showBackground = true)
@Composable
fun ResumenFinancieroCardPreview() {
    val currencyFormat = NumberFormat.getCurrencyInstance(Locale("es", "CO"))
    MaterialTheme {
        ResumenFinancieroCard(
            resumen = com.brayandeveloper.tuyyojoyeria.domain.repository.ResumenFinanciero(
                ventasHoy = 250000.0,
                ventasSemana = 850000.0,
                ventasMes = 3200000.0,
                deudasPendientes = 5000.0,
                productosStockBajo = 3
            ),
            currencyFormat = currencyFormat
        )
    }
}

@Preview(showBackground = true)
@Composable
fun EstadisticasRapidasCardPreview() {
    MaterialTheme {
        EstadisticasRapidasCard(
            totalProductos = 150,
            totalClientes = 45,
            totalVentas = 320,
            ventasCredito = 25,
            onNavigateToInventory = {},
            onNavigateToSales = {},
            onNavigateToCredits = {}
        )
    }
}

@Composable
private fun DashboardScreenContent() {
    val currencyFormat = NumberFormat.getCurrencyInstance(Locale("es", "CO"))
    
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            DashboardHeader(onRefresh = {})
        }
        
        item {
            ResumenFinancieroCard(
                resumen = com.brayandeveloper.tuyyojoyeria.domain.repository.ResumenFinanciero(
                    ventasHoy = 250000.0,
                    ventasSemana = 850000.0,
                    ventasMes = 3200000.0,
                    deudasPendientes = 5000.0,
                    productosStockBajo = 3
                ),
                currencyFormat = currencyFormat
            )
        }
        
        item {
            EstadisticasRapidasCard(
                totalProductos = 150,
                totalClientes = 45,
                totalVentas = 320,
                ventasCredito = 25,
                onNavigateToInventory = {},
                onNavigateToSales = {},
                onNavigateToCredits = {}
            )
        }
        
        item {
            ProductosStockBajoCard(
                productos = emptyList(),
                onNavigateToInventory = {}
            )
        }
    }
}

@Composable
private fun EstadisticasRapidasCard(
    totalProductos: Int,
    totalClientes: Int,
    totalVentas: Int,
    ventasCredito: Int,
    onNavigateToInventory: () -> Unit,
    onNavigateToSales: () -> Unit,
    onNavigateToCredits: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Estadísticas Generales",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatisticItem(
                    title = "Productos",
                    value = totalProductos.toString(),
                    icon = Icons.Default.List,
                    onClick = onNavigateToInventory
                )
                
                StatisticItem(
                    title = "Clientes",
                    value = totalClientes.toString(),
                    icon = Icons.Default.Person,
                    onClick = {}
                )
                
                StatisticItem(
                    title = "Ventas",
                    value = totalVentas.toString(),
                    icon = Icons.Default.ShoppingCart,
                    onClick = onNavigateToSales
                )
                
                StatisticItem(
                    title = "Créditos",
                    value = ventasCredito.toString(),
                    icon = Icons.Default.Settings,
                    onClick = onNavigateToCredits
                )
            }
        }
    }
}

@Composable
private fun StatisticItem(
    title: String,
    value: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            modifier = Modifier.size(32.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ProductosStockBajoCard(
    productos: List<ProductoEntity>,
    onNavigateToInventory: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Stock Bajo (${productos.size})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
                
                TextButton(
                    onClick = onNavigateToInventory
                ) {
                    Text("Ver todos")
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(productos.take(5)) { producto ->
                    ProductoStockBajoItem(producto = producto)
                }
            }
        }
    }
}

@Composable
private fun ProductoStockBajoItem(
    producto: ProductoEntity
) {
    Card(
        modifier = Modifier.width(120.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = producto.nombre,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            
            Spacer(modifier = Modifier.height(4.dp))
            
            Text(
                text = "${producto.cantidadDisponible} unidades",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun ProductosMasVendidosCard(
    productos: List<ProductoVendido>,
    currencyFormat: NumberFormat
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Productos Más Vendidos",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            productos.take(5).forEach { productoVendido ->
                ProductoVendidoItem(
                    productoVendido = productoVendido,
                    currencyFormat = currencyFormat
                )
                
                if (productoVendido != productos.last()) {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun ProductoVendidoItem(
    productoVendido: ProductoVendido,
    currencyFormat: NumberFormat
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = productoVendido.producto.nombre,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            
            Text(
                text = "${productoVendido.cantidadVendida} vendidos",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        
        Text(
            text = currencyFormat.format(productoVendido.totalVentas),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun ClientesDeudoresCard(
    clientes: List<ClienteDeudor>,
    currencyFormat: NumberFormat,
    onNavigateToCredits: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Mayores Deudores",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                
                TextButton(
                    onClick = onNavigateToCredits
                ) {
                    Text("Ver créditos")
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            clientes.take(5).forEach { clienteDeudor ->
                ClienteDeudorItem(
                    clienteDeudor = clienteDeudor,
                    currencyFormat = currencyFormat
                )
                
                if (clienteDeudor != clientes.last()) {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun ClienteDeudorItem(
    clienteDeudor: ClienteDeudor,
    currencyFormat: NumberFormat
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = clienteDeudor.cliente?.let { "${it.nombres} ${it.apellidos}" } ?: "Cliente no especificado",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            
            Text(
                text = "${clienteDeudor.ventasPendientes} ventas pendientes",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        
        Text(
            text = currencyFormat.format(clienteDeudor.totalDeuda),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.error
        )
    }
}

@Composable
private fun VentasPorPeriodoCard(
    ventas: List<VentasPorPeriodo>,
    currencyFormat: NumberFormat,
    periodoSeleccionado: Int,
    onCambiarPeriodo: (Int) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ventas por Período",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                
                // Selector de período
                Row {
                    listOf(7, 15, 30).forEach { dias ->
                        FilterChip(
                            onClick = { onCambiarPeriodo(dias) },
                            label = { Text("${dias}d") },
                            selected = periodoSeleccionado == dias,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Mostrar las últimas 7 entradas
            ventas.takeLast(7).forEach { ventaPeriodo ->
                VentaPeriodoItem(
                    ventaPeriodo = ventaPeriodo,
                    currencyFormat = currencyFormat
                )
                
                if (ventaPeriodo != ventas.last()) {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun VentaPeriodoItem(
    ventaPeriodo: VentasPorPeriodo,
    currencyFormat: NumberFormat
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = ventaPeriodo.periodo,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            
            Text(
                text = "${ventaPeriodo.cantidadVentas} ventas",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        
        Text(
            text = currencyFormat.format(ventaPeriodo.totalVentas),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}