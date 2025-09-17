package com.brayandeveloper.tuyyojoyeria.data.database.dao

import androidx.room.*
import com.brayandeveloper.tuyyojoyeria.data.database.entities.ClienteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ClienteDao {
    
    @Query("SELECT * FROM clientes ORDER BY apellidos ASC, nombres ASC")
    fun getAllClientes(): Flow<List<ClienteEntity>>
    
    @Query("SELECT * FROM clientes WHERE id = :id")
    suspend fun getClienteById(id: Long): ClienteEntity?
    
    @Query("SELECT * FROM clientes WHERE clienteId = :clienteId")
    suspend fun getClienteByClienteId(clienteId: String): ClienteEntity?
    
    @Query("SELECT * FROM clientes WHERE dni = :dni")
    suspend fun getClienteByDni(dni: String): ClienteEntity?
    
    @Query("SELECT * FROM clientes WHERE (nombres LIKE '%' || :busqueda || '%' OR apellidos LIKE '%' || :busqueda || '%' OR dni LIKE '%' || :busqueda || '%' OR clienteId LIKE '%' || :busqueda || '%') ORDER BY apellidos ASC, nombres ASC")
    suspend fun buscarClientes(busqueda: String): List<ClienteEntity>
    
    @Query("SELECT * FROM clientes WHERE telefono = :telefono OR celular = :telefono")
    suspend fun getClientePorTelefono(telefono: String): ClienteEntity?
    
    @Query("SELECT * FROM clientes WHERE totalDeuda > 0 ORDER BY totalDeuda DESC")
    fun getClientesConDeuda(): Flow<List<ClienteEntity>>
    
    @Query("SELECT * FROM clientes ORDER BY totalComprado DESC LIMIT :limit")
    suspend fun getTopClientesPorCompras(limit: Int = 10): List<ClienteEntity>
    
    @Query("SELECT COUNT(*) FROM clientes WHERE dni = :dni")
    suspend fun existeClienteConDni(dni: String): Int
    
    @Query("SELECT COUNT(*) FROM clientes WHERE dni = :dni AND id != :excludeId")
    suspend fun existeClienteConDniExcluyendo(dni: String, excludeId: Long): Int
    
    @Query("SELECT COUNT(*) FROM clientes")
    suspend fun getConteoClientes(): Int
    
    @Query("DELETE FROM clientes WHERE clienteId = :clienteId")
    suspend fun deleteClienteByClienteId(clienteId: String)
    
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCliente(cliente: ClienteEntity): Long
    
    @Update
    suspend fun updateCliente(cliente: ClienteEntity)
    
    @Delete
    suspend fun deleteCliente(cliente: ClienteEntity)
    
    @Query("UPDATE clientes SET totalComprado = totalComprado + :monto, fechaUltimaCompra = :fecha WHERE id = :id")
    suspend fun actualizarTotalComprado(id: Long, monto: Double, fecha: Long = System.currentTimeMillis())
    
    @Query("UPDATE clientes SET totalDeuda = totalDeuda + :monto WHERE id = :id")
    suspend fun actualizarDeuda(id: Long, monto: Double)
    
    @Query("UPDATE clientes SET totalDeuda = totalDeuda - :monto WHERE id = :id")
    suspend fun reducirDeuda(id: Long, monto: Double)
    
    // Métodos adicionales para sincronización con Firebase
    @Query("SELECT * FROM clientes ORDER BY apellidos ASC, nombres ASC")
    suspend fun getAllClientesSync(): List<ClienteEntity>
    
    @Query("SELECT COUNT(*) FROM clientes")
    suspend fun getClienteCount(): Int
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateCliente(cliente: ClienteEntity): Long
    
    @Query("DELETE FROM clientes")
    suspend fun deleteAllClientes()
    
    @Query("SELECT clienteId FROM clientes ORDER BY clienteId DESC LIMIT 1")
    suspend fun getLastClienteId(): String?
    
    @Query("UPDATE clientes SET nombres = :nombres, apellidos = :apellidos, dni = :dni, direccion = :direccion, sexo = :sexo, celular = :celular, telefono = :telefono, totalComprado = :totalComprado, totalDeuda = :totalDeuda, fechaUltimaCompra = :fechaUltimaCompra WHERE clienteId = :clienteId")
    suspend fun updateClienteByClienteId(
        clienteId: String,
        nombres: String,
        apellidos: String,
        dni: String,
        direccion: String,
        sexo: String,
        celular: String,
        telefono: String?,
        totalComprado: Double,
        totalDeuda: Double,
        fechaUltimaCompra: Long?
    )
}