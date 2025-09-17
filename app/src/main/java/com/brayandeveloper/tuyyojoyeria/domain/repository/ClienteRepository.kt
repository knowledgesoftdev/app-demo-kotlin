package com.brayandeveloper.tuyyojoyeria.domain.repository

import android.util.Log
import com.brayandeveloper.tuyyojoyeria.data.database.dao.ClienteDao
import com.brayandeveloper.tuyyojoyeria.data.database.entities.ClienteEntity
import com.brayandeveloper.tuyyojoyeria.data.model.Cliente
import com.brayandeveloper.tuyyojoyeria.data.model.ClienteIdGenerator
import com.brayandeveloper.tuyyojoyeria.data.database.entity.toEntity
import com.brayandeveloper.tuyyojoyeria.data.database.entity.toCliente
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

sealed class ClienteResult {
    object Success : ClienteResult()
    data class Error(val message: String) : ClienteResult()
}

@Singleton
class ClienteRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val clienteDao: ClienteDao
) {
    
    private val clientesCollection = firestore.collection("clientes")
    
    fun getAllClientes(): Flow<List<ClienteEntity>> {
        return clienteDao.getAllClientes()
    }
    
    fun getClientesConDeuda(): Flow<List<ClienteEntity>> {
        return clienteDao.getClientesConDeuda()
    }
    
    suspend fun getClienteById(id: Long): ClienteEntity? {
        return clienteDao.getClienteById(id)
    }
    
    suspend fun getClienteByClienteId(clienteId: String): ClienteEntity? {
        return clienteDao.getClienteByClienteId(clienteId)
    }
    
    suspend fun buscarClientes(busqueda: String): List<ClienteEntity> {
        return clienteDao.buscarClientes(busqueda)
    }
    
    suspend fun getTopClientesPorCompras(limit: Int = 10): List<ClienteEntity> {
        return clienteDao.getTopClientesPorCompras(limit)
    }
    
    private suspend fun generarClienteId(): String {
        val conteo = clienteDao.getConteoClientes()
        val numero = (conteo + 1).toString().padStart(4, '0')
        return "CL$numero"
    }
    
    suspend fun insertarCliente(
        nombres: String,
        apellidos: String,
        dni: String,
        direccion: String,
        sexo: String,
        celular: String,
        telefono: String? = null
    ): ClienteResult {
        try {
            // Validar que el DNI no exista
            if (clienteDao.existeClienteConDni(dni) > 0) {
                return ClienteResult.Error("Ya existe un cliente con este DNI")
            }
            
            // Generar clienteId automático
            val clienteId = getNextClienteId()
            
            // Crear cliente con nombres en mayúsculas
            val cliente = ClienteEntity(
                clienteId = clienteId,
                nombres = nombres.uppercase(),
                apellidos = apellidos.uppercase(),
                dni = dni,
                direccion = direccion,
                sexo = sexo,
                celular = celular,
                telefono = telefono
            )
            
            clienteDao.insertCliente(cliente)
            
            // Sincronizar con Firebase
            syncClienteToFirebase(cliente)
            
            return ClienteResult.Success
            
        } catch (e: Exception) {
            return ClienteResult.Error("Error al guardar cliente: ${e.message}")
        }
    }
    
    suspend fun actualizarCliente(
        clienteId: String,
        nombres: String,
        apellidos: String,
        dni: String,
        direccion: String,
        sexo: String,
        celular: String,
        telefono: String? = null
    ): ClienteResult {
        try {
            val clienteExistente = clienteDao.getClienteByClienteId(clienteId)
                ?: return ClienteResult.Error("Cliente no encontrado")
            
            // Validar que el DNI no exista en otro cliente
            if (clienteDao.existeClienteConDniExcluyendo(dni, clienteExistente.id) > 0) {
                return ClienteResult.Error("Ya existe otro cliente con este DNI")
            }
            
            // Actualizar cliente con nombres en mayúsculas
            val clienteActualizado = clienteExistente.copy(
                nombres = nombres.uppercase(),
                apellidos = apellidos.uppercase(),
                dni = dni,
                direccion = direccion,
                sexo = sexo,
                celular = celular,
                telefono = telefono
            )
            
            clienteDao.updateCliente(clienteActualizado)
            
            // Sincronizar con Firebase
            syncClienteToFirebase(clienteActualizado)
            
            return ClienteResult.Success
            
        } catch (e: Exception) {
            return ClienteResult.Error("Error al actualizar cliente: ${e.message}")
        }
    }
    
    suspend fun eliminarCliente(clienteId: String): ClienteResult {
        try {
            val cliente = clienteDao.getClienteByClienteId(clienteId)
                ?: return ClienteResult.Error("Cliente no encontrado")
            
            // Verificar si tiene deudas pendientes
            if (cliente.totalDeuda > 0) {
                return ClienteResult.Error("No se puede eliminar un cliente con deudas pendientes")
            }
            
            clienteDao.deleteClienteByClienteId(clienteId)
            
            // Eliminar de Firebase
            deleteClienteFromFirebase(clienteId)
            
            return ClienteResult.Success
            
        } catch (e: Exception) {
            return ClienteResult.Error("Error al eliminar cliente: ${e.message}")
        }
    }
    
    // Métodos para manejo de compras y deudas
    suspend fun actualizarTotalComprado(clienteId: Long, monto: Double) {
        clienteDao.actualizarTotalComprado(clienteId, monto)
    }
    
    suspend fun actualizarDeuda(clienteId: Long, monto: Double) {
        clienteDao.actualizarDeuda(clienteId, monto)
    }
    
    suspend fun reducirDeuda(clienteId: Long, monto: Double) {
        clienteDao.reducirDeuda(clienteId, monto)
    }
    
    // Métodos de sincronización con Firebase
    suspend fun syncClientesFromFirebase(): Result<Unit> {
        return try {
            Log.d("ClienteRepository", "Iniciando sincronización de clientes desde Firebase")
            
            // Primero limpiar todos los datos locales
            Log.d("ClienteRepository", "Limpiando datos locales de clientes...")
            clienteDao.deleteAllClientes()
            
            val snapshot = clientesCollection.get().await()
            val clientesFirebase = snapshot.documents.mapNotNull { doc ->
                try {
                    doc.toObject(Cliente::class.java)?.copy(id = doc.id)
                } catch (e: Exception) {
                    Log.e("ClienteRepository", "Error al convertir documento ${doc.id}: ${e.message}")
                    null
                }
            }
            
            Log.d("ClienteRepository", "Obtenidos ${clientesFirebase.size} clientes de Firebase")
            
            // Insertar datos frescos de Firebase
            clientesFirebase.forEach { cliente ->
                try {
                    val clienteEntity = cliente.toEntity()
                    clienteDao.insertOrUpdateCliente(clienteEntity)
                } catch (e: Exception) {
                    Log.e("ClienteRepository", "Error al insertar cliente ${cliente.clienteId}: ${e.message}")
                }
            }
            
            Log.d("ClienteRepository", "Sincronización de clientes completada")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ClienteRepository", "Error en sincronización de clientes: ${e.message}")
            Result.failure(e)
        }
    }
    
    suspend fun syncClienteToFirebase(cliente: ClienteEntity): Result<Unit> {
        return try {
            val clienteFirebase = cliente.toCliente()
            
            // Buscar si ya existe en Firebase por clienteId
            val existingQuery = clientesCollection
                .whereEqualTo("clienteId", cliente.clienteId)
                .get()
                .await()
            
            if (existingQuery.documents.isNotEmpty()) {
                // Actualizar documento existente
                val docId = existingQuery.documents.first().id
                clientesCollection.document(docId).set(clienteFirebase).await()
                Log.d("ClienteRepository", "Cliente ${cliente.clienteId} actualizado en Firebase")
            } else {
                // Crear nuevo documento
                clientesCollection.add(clienteFirebase).await()
                Log.d("ClienteRepository", "Cliente ${cliente.clienteId} creado en Firebase")
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ClienteRepository", "Error al sincronizar cliente a Firebase: ${e.message}")
            Result.failure(e)
        }
    }
    
    suspend fun deleteClienteFromFirebase(clienteId: String): Result<Unit> {
        return try {
            val query = clientesCollection
                .whereEqualTo("clienteId", clienteId)
                .get()
                .await()
            
            query.documents.forEach { doc ->
                clientesCollection.document(doc.id).delete().await()
            }
            
            Log.d("ClienteRepository", "Cliente $clienteId eliminado de Firebase")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ClienteRepository", "Error al eliminar cliente de Firebase: ${e.message}")
            Result.failure(e)
        }
    }
    
    suspend fun getNextClienteId(): String {
        return try {
            // Obtener el último ID de Room
            val lastRoomId = clienteDao.getLastClienteId()
            
            // Obtener el último ID de Firebase
            val firebaseSnapshot = clientesCollection
                .orderBy("clienteId", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(1)
                .get()
                .await()
            
            val lastFirebaseId = firebaseSnapshot.documents.firstOrNull()
                ?.toObject(Cliente::class.java)?.clienteId
            
            // Usar el ID más alto entre Room y Firebase
            val ids = listOfNotNull(lastRoomId, lastFirebaseId)
            val maxId = ids.maxByOrNull { id ->
                id.substring(1).toIntOrNull() ?: 0
            }
            
            ClienteIdGenerator.generateNextClienteId(maxId)
        } catch (e: Exception) {
             Log.e("ClienteRepository", "Error al obtener siguiente ID: ${e.message}")
             ClienteIdGenerator.generateNextClienteId(null)
         }
    }
}