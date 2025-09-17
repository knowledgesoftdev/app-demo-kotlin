package com.brayandeveloper.tuyyojoyeria.data.database.dao

import androidx.room.*
import com.brayandeveloper.tuyyojoyeria.data.database.entities.VentaDetalleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VentaDetalleDao {
    
    @Query("SELECT * FROM venta_detalles WHERE ventaId = :ventaId")
    suspend fun getDetallesPorVenta(ventaId: Long): List<VentaDetalleEntity>
    
    @Query("SELECT * FROM venta_detalles WHERE ventaId = :ventaId")
    fun getDetallesByVentaId(ventaId: Long): Flow<List<VentaDetalleEntity>>
    
    @Query("SELECT * FROM venta_detalles WHERE productoId = :productoId ORDER BY ventaId DESC")
    suspend fun getDetallesPorProducto(productoId: Long): List<VentaDetalleEntity>
    
    @Query("""
        SELECT vd.codigoProducto, vd.nombreProducto, SUM(vd.cantidad) as totalVendido, SUM(vd.subtotal) as totalIngresos
        FROM venta_detalles vd
        INNER JOIN ventas v ON vd.ventaId = v.id
        WHERE v.fechaVenta BETWEEN :fechaInicio AND :fechaFin
        GROUP BY vd.codigoProducto, vd.nombreProducto
        ORDER BY totalVendido DESC
        LIMIT :limit
    """)
    suspend fun getProductosMasVendidos(fechaInicio: Long, fechaFin: Long, limit: Int = 10): List<ProductoVendidoStats>
    
    @Query("""
        SELECT codigoProducto, nombreProducto, SUM(cantidad) as totalVendido, SUM(venta_detalles.subtotal) as totalIngresos
        FROM venta_detalles
        GROUP BY codigoProducto, nombreProducto
        ORDER BY totalVendido DESC
        LIMIT :limit
    """)
    suspend fun getProductosMasVendidosHistorico(limit: Int = 10): List<ProductoVendidoStats>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDetalle(detalle: VentaDetalleEntity): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDetalles(detalles: List<VentaDetalleEntity>)
    
    @Update
    suspend fun updateDetalle(detalle: VentaDetalleEntity)
    
    @Delete
    suspend fun deleteDetalle(detalle: VentaDetalleEntity)
    
    @Query("DELETE FROM venta_detalles WHERE ventaId = :ventaId")
    suspend fun deleteDetallesPorVenta(ventaId: Long)
    
    // Métodos adicionales para sincronización con Firebase
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateDetalle(detalle: VentaDetalleEntity): Long
    
    @Query("SELECT * FROM venta_detalles ORDER BY fechaCreacion DESC")
    suspend fun getAllDetallesSync(): List<VentaDetalleEntity>
    
    @Query("SELECT COUNT(*) FROM venta_detalles")
    suspend fun getDetalleCount(): Int
    
    @Query("SELECT detalleId FROM venta_detalles WHERE detalleId IS NOT NULL ORDER BY detalleId DESC LIMIT 1")
    suspend fun getUltimoDetalleId(): String?
    
    @Query("SELECT * FROM venta_detalles WHERE detalleId = :detalleId LIMIT 1")
    suspend fun getDetalleByDetalleId(detalleId: String): VentaDetalleEntity?
    
    @Query("DELETE FROM venta_detalles")
    suspend fun deleteAllDetalles()
}

data class ProductoVendidoStats(
    val codigoProducto: String,
    val nombreProducto: String,
    val totalVendido: Int,
    val totalIngresos: Double
)