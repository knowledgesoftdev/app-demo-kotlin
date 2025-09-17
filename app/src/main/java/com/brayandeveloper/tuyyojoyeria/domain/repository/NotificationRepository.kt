package com.brayandeveloper.tuyyojoyeria.domain.repository

import com.brayandeveloper.tuyyojoyeria.data.database.entities.ProductoEntity
import com.brayandeveloper.tuyyojoyeria.data.database.entities.VentaEntity
import com.brayandeveloper.tuyyojoyeria.data.database.entities.ClienteEntity
import com.brayandeveloper.tuyyojoyeria.domain.service.NotificationService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

data class NotificationAlert(
    val id: String,
    val type: AlertType,
    val title: String,
    val message: String,
    val priority: AlertPriority,
    val timestamp: Long = System.currentTimeMillis(),
    val data: Any? = null
)

enum class AlertType {
    STOCK_BAJO,
    DEUDA_PROXIMA_VENCER,
    DEUDA_VENCIDA,
    SISTEMA
}

enum class AlertPriority {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL
}

@Singleton
class NotificationRepository @Inject constructor(
    private val productoRepository: ProductoRepository,
    private val ventaRepository: VentaRepository,
    private val clienteRepository: ClienteRepository,
    private val notificationService: NotificationService
) {
    
    companion object {
        const val STOCK_MINIMO_THRESHOLD = 3
        const val DIAS_AVISO_VENCIMIENTO = 7 // Avisar 7 días antes del vencimiento
    }
    
    /**
     * Obtiene todos los productos con stock bajo (≤3 unidades)
     */
    suspend fun getProductosStockBajo(): List<ProductoEntity> {
        return productoRepository.getAllProductos()
            .first()
            .filter { it.cantidadDisponible <= STOCK_MINIMO_THRESHOLD }
    }
    
    /**
     * Obtiene las ventas a crédito próximas a vencer (dentro de los próximos 7 días)
     */
    suspend fun getVentasProximasVencer(): List<Pair<VentaEntity, ClienteEntity?>> {
        val ventasCredito = ventaRepository.getVentasPorTipo("Crédito")
            .filter { it.estado == "Pendiente" && it.saldoPendiente > 0 }
        
        val fechaLimite = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, DIAS_AVISO_VENCIMIENTO)
        }.timeInMillis
        
        val ventasProximas = ventasCredito.filter { venta ->
            venta.fechaVencimiento?.let { fechaVencimiento ->
                fechaVencimiento <= fechaLimite && fechaVencimiento > System.currentTimeMillis()
            } ?: false
        }
        
        return ventasProximas.map { venta ->
            val cliente = venta.clienteId?.let { clienteRepository.getClienteById(it) }
            Pair(venta, cliente)
        }
    }
    
    /**
     * Obtiene las ventas a crédito que ya han vencido
     */
    suspend fun getVentasVencidas(): List<Pair<VentaEntity, ClienteEntity?>> {
        val ventasCredito = ventaRepository.getVentasPorTipo("Crédito")
            .filter { it.estado == "Pendiente" && it.saldoPendiente > 0 }
        
        val ahora = System.currentTimeMillis()
        
        val ventasVencidas = ventasCredito.filter { venta ->
            venta.fechaVencimiento?.let { fechaVencimiento ->
                fechaVencimiento < ahora
            } ?: false
        }
        
        return ventasVencidas.map { venta ->
            val cliente = venta.clienteId?.let { clienteRepository.getClienteById(it) }
            Pair(venta, cliente)
        }
    }
    
    /**
     * Genera todas las alertas activas del sistema
     */
    suspend fun generarAlertas(): List<NotificationAlert> {
        val alertas = mutableListOf<NotificationAlert>()
        
        // Alertas de stock bajo
        val productosStockBajo = getProductosStockBajo()
        if (productosStockBajo.isNotEmpty()) {
            alertas.add(
                NotificationAlert(
                    id = "stock_bajo_${System.currentTimeMillis()}",
                    type = AlertType.STOCK_BAJO,
                    title = if (productosStockBajo.size == 1) {
                        "Stock bajo: ${productosStockBajo.first().nombre}"
                    } else {
                        "${productosStockBajo.size} productos con stock bajo"
                    },
                    message = if (productosStockBajo.size == 1) {
                        val producto = productosStockBajo.first()
                        "${producto.nombre} (${producto.codigo}) - Quedan ${producto.cantidadDisponible} unidades"
                    } else {
                        "Revisa el inventario: ${productosStockBajo.joinToString(", ") { it.nombre }}"
                    },
                    priority = AlertPriority.MEDIUM,
                    data = productosStockBajo
                )
            )
        }
        
        // Alertas de deudas próximas a vencer
        val ventasProximas = getVentasProximasVencer()
        if (ventasProximas.isNotEmpty()) {
            alertas.add(
                NotificationAlert(
                    id = "deudas_proximas_${System.currentTimeMillis()}",
                    type = AlertType.DEUDA_PROXIMA_VENCER,
                    title = if (ventasProximas.size == 1) {
                        "Deuda próxima a vencer"
                    } else {
                        "${ventasProximas.size} deudas próximas a vencer"
                    },
                    message = if (ventasProximas.size == 1) {
                        val (venta, cliente) = ventasProximas.first()
                        val clienteNombre = cliente?.let { "${it.nombres} ${it.apellidos}" } ?: "Cliente no especificado"
                        "$clienteNombre debe $${String.format("%.2f", venta.saldoPendiente)}"
                    } else {
                        val totalDeuda = ventasProximas.sumOf { it.first.saldoPendiente }
                        "Total por vencer: $${String.format("%.2f", totalDeuda)}"
                    },
                    priority = AlertPriority.HIGH,
                    data = ventasProximas
                )
            )
        }
        
        // Alertas de deudas vencidas
        val ventasVencidas = getVentasVencidas()
        if (ventasVencidas.isNotEmpty()) {
            alertas.add(
                NotificationAlert(
                    id = "deudas_vencidas_${System.currentTimeMillis()}",
                    type = AlertType.DEUDA_VENCIDA,
                    title = if (ventasVencidas.size == 1) {
                        "¡Deuda vencida!"
                    } else {
                        "¡${ventasVencidas.size} deudas vencidas!"
                    },
                    message = if (ventasVencidas.size == 1) {
                        val (venta, cliente) = ventasVencidas.first()
                        val clienteNombre = cliente?.let { "${it.nombres} ${it.apellidos}" } ?: "Cliente no especificado"
                        "$clienteNombre debe $${String.format("%.2f", venta.saldoPendiente)}"
                    } else {
                        val totalDeuda = ventasVencidas.sumOf { it.first.saldoPendiente }
                        "Total vencido: $${String.format("%.2f", totalDeuda)}"
                    },
                    priority = AlertPriority.CRITICAL,
                    data = ventasVencidas
                )
            )
        }
        
        return alertas.sortedByDescending { it.priority.ordinal }
    }
    
    /**
     * Envía notificaciones push para las alertas críticas
     */
    suspend fun enviarNotificacionesCriticas() {
        // Notificar stock bajo
        val productosStockBajo = getProductosStockBajo()
        if (productosStockBajo.isNotEmpty()) {
            notificationService.notificarStockBajo(productosStockBajo)
        }
        
        // Notificar deudas próximas a vencer
        val ventasProximas = getVentasProximasVencer()
        if (ventasProximas.isNotEmpty()) {
            notificationService.notificarDeudaProximaVencer(ventasProximas)
        }
        
        // Notificar deudas vencidas
        val ventasVencidas = getVentasVencidas()
        if (ventasVencidas.isNotEmpty()) {
            notificationService.notificarDeudaVencida(ventasVencidas)
        }
    }
    
    /**
     * Obtiene un resumen de las alertas por tipo
     */
    suspend fun getResumenAlertas(): Map<AlertType, Int> {
        val alertas = generarAlertas()
        return alertas.groupBy { it.type }
            .mapValues { it.value.size }
    }
    
    /**
     * Verifica si hay alertas críticas que requieren atención inmediata
     */
    suspend fun hayAlertasCriticas(): Boolean {
        val alertas = generarAlertas()
        return alertas.any { it.priority == AlertPriority.CRITICAL || it.priority == AlertPriority.HIGH }
    }
    
    /**
     * Flow que emite alertas en tiempo real
     */
    fun observarAlertas(): Flow<List<NotificationAlert>> {
        return combine(
            productoRepository.observarProductos(),
            ventaRepository.observarVentas()
        ) { productos, ventas ->
            generarAlertas()
        }
    }
    
    /**
     * Marca una alerta como vista/resuelta
     */
    suspend fun marcarAlertaComoVista(alertaId: String) {
        // Aquí se podría implementar persistencia de alertas vistas
        // Por ahora solo cancelamos la notificación correspondiente
        when {
            alertaId.startsWith("stock_bajo") -> {
                notificationService.cancelarNotificacion(NotificationService.NOTIFICATION_STOCK_BASE_ID)
            }
            alertaId.startsWith("deudas_proximas") -> {
                notificationService.cancelarNotificacion(NotificationService.NOTIFICATION_DEUDA_BASE_ID)
            }
            alertaId.startsWith("deudas_vencidas") -> {
                notificationService.cancelarNotificacion(NotificationService.NOTIFICATION_DEUDA_BASE_ID + 1)
            }
        }
    }
}