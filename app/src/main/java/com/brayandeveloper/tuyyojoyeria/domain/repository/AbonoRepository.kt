package com.brayandeveloper.tuyyojoyeria.domain.repository

import com.brayandeveloper.tuyyojoyeria.data.database.dao.AbonoDao
import com.brayandeveloper.tuyyojoyeria.data.database.entities.AbonoEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AbonoRepository @Inject constructor(
    private val abonoDao: AbonoDao
) {
    
    fun getAllAbonos(): Flow<List<AbonoEntity>> {
        return abonoDao.getAllAbonos()
    }
    
    suspend fun getAbonosPorVenta(ventaId: Long): List<AbonoEntity> {
        return abonoDao.getAbonosPorVenta(ventaId)
    }
    
    suspend fun getAbonosPorPeriodo(fechaInicio: Long, fechaFin: Long): List<AbonoEntity> {
        return abonoDao.getAbonosPorPeriodo(fechaInicio, fechaFin)
    }
    
    suspend fun getTotalAbonosPorVenta(ventaId: Long): Double {
        return abonoDao.getTotalAbonosPorVenta(ventaId) ?: 0.0
    }
    
    suspend fun getTotalAbonosPeriodo(fechaInicio: Long, fechaFin: Long): Double {
        return abonoDao.getTotalAbonosPeriodo(fechaInicio, fechaFin) ?: 0.0
    }
    
    suspend fun insertAbono(abono: AbonoEntity): Long {
        return abonoDao.insertAbono(abono)
    }
    
    suspend fun updateAbono(abono: AbonoEntity) {
        abonoDao.updateAbono(abono)
    }
    
    suspend fun deleteAbono(abono: AbonoEntity) {
        abonoDao.deleteAbono(abono)
    }
    
    suspend fun deleteAbonosPorVenta(ventaId: Long) {
        abonoDao.deleteAbonosPorVenta(ventaId)
    }
    
    // Métodos de negocio
    suspend fun registrarAbono(
        ventaId: Long,
        montoAbono: Double,
        metodoPago: String,
        notas: String? = null
    ): Result<Long> {
        return try {
            // Obtener el saldo actual de la venta
            val totalAbonos = getTotalAbonosPorVenta(ventaId)
            val saldoAnterior = totalAbonos // Aquí deberías calcular el saldo real
            val saldoNuevo = saldoAnterior + montoAbono
            
            val abono = AbonoEntity(
                ventaId = ventaId,
                montoAbono = montoAbono,
                fechaAbono = System.currentTimeMillis(),
                metodoPago = metodoPago,
                notas = notas,
                saldoAnterior = saldoAnterior,
                saldoNuevo = saldoNuevo
            )
            
            val id = insertAbono(abono)
            Result.success(id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun calcularSaldoPendiente(ventaId: Long, totalVenta: Double): Double {
        val totalAbonos = getTotalAbonosPorVenta(ventaId)
        return totalVenta - totalAbonos
    }
    
    suspend fun isVentaPagada(ventaId: Long, totalVenta: Double): Boolean {
        val saldoPendiente = calcularSaldoPendiente(ventaId, totalVenta)
        return saldoPendiente <= 0.01 // Considerando pequeños errores de redondeo
    }
}