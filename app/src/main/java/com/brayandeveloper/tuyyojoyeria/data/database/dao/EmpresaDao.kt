package com.brayandeveloper.tuyyojoyeria.data.database.dao

import androidx.room.*
import com.brayandeveloper.tuyyojoyeria.data.database.entities.EmpresaEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EmpresaDao {
    
    @Query("SELECT * FROM empresa WHERE id = 1")
    fun getEmpresaFlow(): Flow<EmpresaEntity?>
    
    @Query("SELECT * FROM empresa WHERE id = 1")
    suspend fun getEmpresa(): EmpresaEntity?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmpresa(empresa: EmpresaEntity): Long
    
    @Update
    suspend fun updateEmpresa(empresa: EmpresaEntity)
    
    @Query("UPDATE empresa SET nombre = :nombre, fechaActualizacion = :fecha WHERE id = 1")
    suspend fun updateNombre(nombre: String, fecha: Long = System.currentTimeMillis())
    
    @Query("UPDATE empresa SET direccion = :direccion, fechaActualizacion = :fecha WHERE id = 1")
    suspend fun updateDireccion(direccion: String, fecha: Long = System.currentTimeMillis())
    
    @Query("UPDATE empresa SET telefono = :telefono, fechaActualizacion = :fecha WHERE id = 1")
    suspend fun updateTelefono(telefono: String, fecha: Long = System.currentTimeMillis())
    
    @Query("UPDATE empresa SET email = :email, fechaActualizacion = :fecha WHERE id = 1")
    suspend fun updateEmail(email: String, fecha: Long = System.currentTimeMillis())
    
    @Query("UPDATE empresa SET ruc = :ruc, fechaActualizacion = :fecha WHERE id = 1")
    suspend fun updateRuc(ruc: String?, fecha: Long = System.currentTimeMillis())
    
    @Query("UPDATE empresa SET logoPath = :logoPath, fechaActualizacion = :fecha WHERE id = 1")
    suspend fun updateLogoPath(logoPath: String?, fecha: Long = System.currentTimeMillis())
    
    @Query("DELETE FROM empresa")
    suspend fun deleteEmpresa()
    
    @Query("SELECT COUNT(*) FROM empresa")
    suspend fun existeEmpresa(): Int
}