package com.brayandeveloper.tuyyojoyeria.domain.repository

import com.brayandeveloper.tuyyojoyeria.data.database.entities.ProductoEntity
import com.brayandeveloper.tuyyojoyeria.data.database.entities.VentaEntity
import com.brayandeveloper.tuyyojoyeria.data.database.entities.ClienteEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

data class ProductoVendido(
    val producto: ProductoEntity,
    val cantidadVendida: Int,
    val totalVentas: Double
)

data class VentasPorPeriodo(
    val periodo: String,
    val totalVentas: Double,
    val cantidadVentas: Int
)

data class ResumenFinanciero(
    val ventasHoy: Double,
    val ventasSemana: Double,
    val ventasMes: Double,
    val deudasPendientes: Double,
    val productosStockBajo: Int
)

data class ClienteDeudor(
    val cliente: ClienteEntity?,
    val totalDeuda: Double,
    val ventasPendientes: Int
)

@Singleton
class ReportRepository @Inject constructor(
    private val productoRepository: ProductoRepository,
    private val ventaRepository: VentaRepository,
    private val clienteRepository: ClienteRepository
) {
    
    companion object {
        const val STOCK_MINIMO_THRESHOLD = 3
    }
    
    /**
     * Obtiene los productos más vendidos
     */
    suspend fun getProductosMasVendidos(limite: Int = 10): List<ProductoVendido> {
        // Esta implementación requeriría una consulta más compleja en el DAO
        // Por ahora, retornamos una lista simulada basada en productos existentes
        val productos = productoRepository.getAllProductos().first()
        
        return productos.take(limite).map { producto ->
            ProductoVendido(
                producto = producto,
                cantidadVendida = (10..50).random(), // Simulado
                totalVentas = producto.precioVenta * (10..50).random()
            )
        }.sortedByDescending { it.cantidadVendida }
    }
    
    /**
     * Obtiene productos con stock bajo
     */
    fun getProductosStockBajo(): Flow<List<ProductoEntity>> {
        return productoRepository.getAllProductos().map { productos ->
            productos.filter { it.cantidadDisponible <= STOCK_MINIMO_THRESHOLD }
        }
    }
    
    /**
     * Obtiene el resumen financiero
     */
    suspend fun getResumenFinanciero(): ResumenFinanciero {
        val calendar = Calendar.getInstance()
        
        // Fecha de hoy
        val hoy = calendar.time
        calendar.add(Calendar.DAY_OF_YEAR, -1)
        val ayer = calendar.time
        
        // Fecha de hace una semana
        calendar.time = hoy
        calendar.add(Calendar.DAY_OF_YEAR, -7)
        val haceSemana = calendar.time
        
        // Fecha de hace un mes
        calendar.time = hoy
        calendar.add(Calendar.MONTH, -1)
        val haceMes = calendar.time
        
        // Obtener ventas por período
        val ventasHoy = ventaRepository.getVentasByPeriodo(ayer, hoy)
            .first().sumOf { it.totalVenta }
        
        val ventasSemana = ventaRepository.getVentasByPeriodo(haceSemana, hoy)
            .first().sumOf { it.totalVenta }
        
        val ventasMes = ventaRepository.getVentasByPeriodo(haceMes, hoy)
            .first().sumOf { it.totalVenta }
        
        // Obtener deudas pendientes
        val deudasPendientes = ventaRepository.getVentasPorTipo("CREDITO")
            .sumOf { it.saldoPendiente }
        
        // Obtener productos con stock bajo
        val productosStockBajo = getProductosStockBajo().first().size
        
        return ResumenFinanciero(
            ventasHoy = ventasHoy,
            ventasSemana = ventasSemana,
            ventasMes = ventasMes,
            deudasPendientes = deudasPendientes,
            productosStockBajo = productosStockBajo
        )
    }
    
    /**
     * Obtiene las ventas por período
     */
    suspend fun getVentasPorPeriodo(dias: Int = 30): List<VentasPorPeriodo> {
        val calendar = Calendar.getInstance()
        val hoy = calendar.time
        
        calendar.add(Calendar.DAY_OF_YEAR, -dias)
        val fechaInicio = calendar.time
        
        val ventas = ventaRepository.getVentasByPeriodo(fechaInicio, hoy).first()
        return ventas.groupBy { venta ->
            val cal = Calendar.getInstance()
            cal.timeInMillis = venta.fechaVenta
            "${cal.get(Calendar.DAY_OF_MONTH)}/${cal.get(Calendar.MONTH) + 1}"
        }.map { (periodo, ventasDelDia) ->
            VentasPorPeriodo(
                periodo = periodo,
                totalVentas = ventasDelDia.sumOf { it.totalVenta },
                cantidadVentas = ventasDelDia.size
            )
        }.sortedBy { it.periodo }
    }
    
    /**
     * Obtiene los clientes con más deudas
     */
    suspend fun getClientesConMasDeudas(limite: Int = 10): List<ClienteDeudor> {
        val ventasCredito = ventaRepository.getVentasPorTipo("CREDITO")
        return ventasCredito.groupBy { it.clienteId }
            .map { (clienteId, ventasCliente) ->
                val cliente = clienteId?.let { clienteRepository.getClienteById(it) }
                ClienteDeudor(
                    cliente = cliente,
                    totalDeuda = ventasCliente.sumOf { it.saldoPendiente },
                    ventasPendientes = ventasCliente.size
                )
            }
            .sortedByDescending { it.totalDeuda }
            .take(limite)
    }
    
    /**
     * Obtiene estadísticas generales
     */
    suspend fun getEstadisticasGenerales(): Map<String, Any> {
        val totalProductos = productoRepository.getAllProductos().first().size
        val totalClientes = clienteRepository.getAllClientes().first().size
        val totalVentas = ventaRepository.getAllVentas().first().size
        val ventasCredito = ventaRepository.getVentasPorTipo("CREDITO").size
        
        return mapOf(
            "totalProductos" to totalProductos,
            "totalClientes" to totalClientes,
            "totalVentas" to totalVentas,
            "ventasCredito" to ventasCredito
        )
    }
}