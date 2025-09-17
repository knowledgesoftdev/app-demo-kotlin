package com.brayandeveloper.tuyyojoyeria.data.database.dao

import androidx.room.*
import com.brayandeveloper.tuyyojoyeria.data.database.entities.VentaEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VentaDao {
    
    @Query("SELECT * FROM ventas ORDER BY fechaVenta DESC")
    fun getAllVentas(): Flow<List<VentaEntity>>
    
    @Query("SELECT * FROM ventas WHERE id = :id")
    suspend fun getVentaById(id: Long): VentaEntity?
    
    @Query("SELECT * FROM ventas WHERE ventaId = :ventaId")
    suspend fun getVentaByVentaId(ventaId: String): VentaEntity?
    
    @Query("SELECT * FROM ventas WHERE numeroVenta = :numeroVenta")
    suspend fun getVentaPorNumero(numeroVenta: String): VentaEntity?
    
    @Query("SELECT * FROM ventas WHERE clienteId = :clienteId ORDER BY fechaVenta DESC")
    suspend fun getVentasPorCliente(clienteId: Long): List<VentaEntity>
    
    @Query("SELECT * FROM ventas WHERE estado = 'PENDIENTE' ORDER BY fechaVencimiento ASC")
    fun getVentasPendientes(): Flow<List<VentaEntity>>
    
    @Query("SELECT * FROM ventas WHERE estado = 'PAGADA' ORDER BY fechaVenta DESC")
    fun getVentasPagadas(): Flow<List<VentaEntity>>
    
    @Query("SELECT * FROM ventas WHERE estado = 'PENDIENTE' AND fechaVencimiento <= :fecha ORDER BY fechaVencimiento ASC")
    suspend fun getVentasVencidas(fecha: Long = System.currentTimeMillis()): List<VentaEntity>
    
    @Query("SELECT * FROM ventas WHERE estado = 'PENDIENTE' AND fechaVencimiento BETWEEN :fechaInicio AND :fechaFin ORDER BY fechaVencimiento ASC")
    suspend fun getVentasProximasAVencer(fechaInicio: Long, fechaFin: Long): List<VentaEntity>
    
    @Query("SELECT SUM(totalVenta) FROM ventas WHERE fechaVenta BETWEEN :fechaInicio AND :fechaFin")
    suspend fun getTotalVentasPeriodo(fechaInicio: Long, fechaFin: Long): Double?
    
    @Query("SELECT SUM(totalVenta) FROM ventas WHERE estado = 'PAGADA' AND fechaVenta BETWEEN :fechaInicio AND :fechaFin")
    suspend fun getTotalVentasPagadasPeriodo(fechaInicio: Long, fechaFin: Long): Double?
    
    @Query("SELECT COUNT(*) FROM ventas WHERE fechaVenta BETWEEN :fechaInicio AND :fechaFin")
    suspend fun getCantidadVentasByPeriodo(fechaInicio: Long, fechaFin: Long): Int
    
    @Query("SELECT SUM(totalVenta) FROM ventas WHERE estado = 'PENDIENTE' AND fechaVenta BETWEEN :fechaInicio AND :fechaFin")
    suspend fun getTotalVentasCreditoByPeriodo(fechaInicio: Long, fechaFin: Long): Double?
    
    @Query("SELECT SUM(saldoPendiente) FROM ventas WHERE estado = 'PENDIENTE'")
    suspend fun getTotalDeudaPendiente(): Double?
    
    @Query("SELECT MAX(CAST(SUBSTR(numeroVenta, 2) AS INTEGER)) FROM ventas")
    suspend fun getUltimoNumeroVenta(): Int?
    
    @Query("SELECT ventaId FROM ventas WHERE ventaId IS NOT NULL ORDER BY fechaCreacion DESC LIMIT 1")
    suspend fun getUltimoVentaId(): String?
    
    @Query("SELECT * FROM ventas ORDER BY fechaVenta DESC LIMIT :limite")
    suspend fun getVentasRecientes(limite: Int): List<VentaEntity>
    
    @Query("SELECT * FROM ventas WHERE metodoPago = :metodoPago ORDER BY fechaVenta DESC")
    suspend fun getVentasPorTipo(metodoPago: String): List<VentaEntity>
    
    @Query("SELECT * FROM ventas WHERE fechaVenta BETWEEN :fechaInicio AND :fechaFin ORDER BY fechaVenta DESC")
    fun getVentasByPeriodo(fechaInicio: Long, fechaFin: Long): Flow<List<VentaEntity>>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVenta(venta: VentaEntity): Long
    
    @Update
    suspend fun updateVenta(venta: VentaEntity)
    
    @Delete
    suspend fun deleteVenta(venta: VentaEntity)
    
    @Query("UPDATE ventas SET saldoPendiente = :nuevoSaldo, estado = :nuevoEstado WHERE id = :id")
    suspend fun actualizarSaldoVenta(id: Long, nuevoSaldo: Double, nuevoEstado: String)
    
    // Métodos adicionales para sincronización con Firebase
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateVenta(venta: VentaEntity): Long
    
    @Query("SELECT * FROM ventas ORDER BY fechaVenta DESC")
    suspend fun getAllVentasSync(): List<VentaEntity>
    
    @Query("SELECT COUNT(*) FROM ventas")
    suspend fun getVentaCount(): Int
    
    @Query("DELETE FROM ventas")
    suspend fun deleteAllVentas()
}