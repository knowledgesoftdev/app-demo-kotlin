package com.brayandeveloper.tuyyojoyeria.data.database.dao

import androidx.room.*
import com.brayandeveloper.tuyyojoyeria.data.database.entities.AbonoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AbonoDao {
    
    @Query("SELECT * FROM abonos WHERE ventaId = :ventaId ORDER BY fechaAbono DESC")
    suspend fun getAbonosPorVenta(ventaId: Long): List<AbonoEntity>
    
    @Query("SELECT * FROM abonos ORDER BY fechaAbono DESC")
    fun getAllAbonos(): Flow<List<AbonoEntity>>
    
    @Query("SELECT * FROM abonos WHERE fechaAbono BETWEEN :fechaInicio AND :fechaFin ORDER BY fechaAbono DESC")
    suspend fun getAbonosPorPeriodo(fechaInicio: Long, fechaFin: Long): List<AbonoEntity>
    
    @Query("SELECT SUM(montoAbono) FROM abonos WHERE ventaId = :ventaId")
    suspend fun getTotalAbonosPorVenta(ventaId: Long): Double?
    
    @Query("SELECT SUM(montoAbono) FROM abonos WHERE fechaAbono BETWEEN :fechaInicio AND :fechaFin")
    suspend fun getTotalAbonosPeriodo(fechaInicio: Long, fechaFin: Long): Double?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAbono(abono: AbonoEntity): Long
    
    @Update
    suspend fun updateAbono(abono: AbonoEntity)
    
    @Delete
    suspend fun deleteAbono(abono: AbonoEntity)
    
    @Query("DELETE FROM abonos WHERE ventaId = :ventaId")
    suspend fun deleteAbonosPorVenta(ventaId: Long)
}