package com.brayandeveloper.tuyyojoyeria.domain.repository

import android.util.Log
import com.brayandeveloper.tuyyojoyeria.data.database.dao.EmpresaDao
import com.brayandeveloper.tuyyojoyeria.data.database.entities.EmpresaEntity
import com.brayandeveloper.tuyyojoyeria.data.database.entity.toCompany
import com.brayandeveloper.tuyyojoyeria.data.database.entity.toEntity
import com.brayandeveloper.tuyyojoyeria.data.model.Company
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EmpresaRepository @Inject constructor(
    private val empresaDao: EmpresaDao,
    private val firestore: FirebaseFirestore
) {
    
    private val companiesCollection = firestore.collection("companies")
    
    /**
     * Obtiene la información de la empresa como Flow
     */
    fun getEmpresaFlow(): Flow<EmpresaEntity?> {
        return empresaDao.getEmpresaFlow()
    }
    
    /**
     * Obtiene la información de la empresa de forma síncrona
     */
    suspend fun getEmpresa(): EmpresaEntity? {
        return empresaDao.getEmpresa()
    }
    
    /**
     * Guarda o actualiza la información de la empresa en Room y Firebase
     */
    suspend fun saveEmpresa(empresa: EmpresaEntity): Result<Unit> {
        return try {
            // Verificar si ya existe una empresa
            val empresaExistente = empresaDao.getEmpresa()
            
            if (empresaExistente != null) {
                // Actualizar empresa existente
                val empresaActualizada = empresa.copy(
                    id = 1, // Asegurar que siempre sea ID 1
                    fechaCreacion = empresaExistente.fechaCreacion, // Mantener fecha de creación original
                    fechaActualizacion = System.currentTimeMillis()
                )
                empresaDao.updateEmpresa(empresaActualizada)
                Log.d("EmpresaRepository", "Empresa actualizada en Room: ${empresa.nombre}")
            } else {
                // Crear nueva empresa
                val nuevaEmpresa = empresa.copy(
                    id = 1,
                    fechaCreacion = System.currentTimeMillis(),
                    fechaActualizacion = System.currentTimeMillis()
                )
                empresaDao.insertEmpresa(nuevaEmpresa)
                Log.d("EmpresaRepository", "Empresa creada en Room: ${empresa.nombre}")
            }
            
            // Sincronizar con Firebase
            syncEmpresaToFirebase(empresa.copy(id = 1))
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("EmpresaRepository", "Error al guardar empresa", e)
            Result.failure(e)
        }
    }
    
    /**
     * Actualiza solo el nombre de la empresa
     */
    suspend fun updateNombre(nombre: String): Result<Unit> {
        return try {
            empresaDao.updateNombre(nombre)
            
            // Sincronizar cambio con Firebase
            val empresa = empresaDao.getEmpresa()
            if (empresa != null) {
                syncEmpresaToFirebase(empresa)
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("EmpresaRepository", "Error al actualizar nombre", e)
            Result.failure(e)
        }
    }
    
    /**
     * Actualiza solo la dirección de la empresa
     */
    suspend fun updateDireccion(direccion: String): Result<Unit> {
        return try {
            empresaDao.updateDireccion(direccion)
            
            // Sincronizar cambio con Firebase
            val empresa = empresaDao.getEmpresa()
            if (empresa != null) {
                syncEmpresaToFirebase(empresa)
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("EmpresaRepository", "Error al actualizar dirección", e)
            Result.failure(e)
        }
    }
    
    /**
     * Actualiza solo el teléfono de la empresa
     */
    suspend fun updateTelefono(telefono: String): Result<Unit> {
        return try {
            empresaDao.updateTelefono(telefono)
            
            // Sincronizar cambio con Firebase
            val empresa = empresaDao.getEmpresa()
            if (empresa != null) {
                syncEmpresaToFirebase(empresa)
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("EmpresaRepository", "Error al actualizar teléfono", e)
            Result.failure(e)
        }
    }
    
    /**
     * Actualiza solo el email de la empresa
     */
    suspend fun updateEmail(email: String): Result<Unit> {
        return try {
            empresaDao.updateEmail(email)
            
            // Sincronizar cambio con Firebase
            val empresa = empresaDao.getEmpresa()
            if (empresa != null) {
                syncEmpresaToFirebase(empresa)
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("EmpresaRepository", "Error al actualizar email", e)
            Result.failure(e)
        }
    }
    
    /**
     * Actualiza solo el RUC de la empresa
     */
    suspend fun updateRuc(ruc: String?): Result<Unit> {
        return try {
            empresaDao.updateRuc(ruc)
            
            // Sincronizar cambio con Firebase
            val empresa = empresaDao.getEmpresa()
            if (empresa != null) {
                syncEmpresaToFirebase(empresa)
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("EmpresaRepository", "Error al actualizar RUC", e)
            Result.failure(e)
        }
    }
    
    /**
     * Sincroniza la información de la empresa desde Firebase a Room
     * Hace merge de los datos, preservando los datos locales existentes
     */
    suspend fun syncFromFirebase(): Result<Unit> {
        return try {
            val empresaDocId = "empresa_principal"
            val docRef = companiesCollection.document(empresaDocId)
            val document = docRef.get().await()
            
            if (document.exists()) {
                val company = document.toObject(Company::class.java)
                if (company != null) {
                    // Obtener datos locales existentes
                    val empresaLocal = empresaDao.getEmpresa()
                    
                    // Verificar si los datos de Firebase están completos
                    val datosFirebaseCompletos = company.nombre.isNotBlank() && 
                                                company.direccion.isNotBlank() && 
                                                company.telefono.isNotBlank() && 
                                                company.email.isNotBlank()
                    
                    if (empresaLocal != null && !datosFirebaseCompletos) {
                        // Solo hacer merge si Firebase no tiene datos completos
                        // Usar datos de Firebase solo si no están vacíos, caso contrario mantener los datos locales
                        val empresaActualizada = empresaLocal.copy(
                            nombre = if (company.nombre.isNotBlank()) company.nombre else empresaLocal.nombre,
                            direccion = if (company.direccion.isNotBlank()) company.direccion else empresaLocal.direccion,
                            telefono = if (company.telefono.isNotBlank()) company.telefono else empresaLocal.telefono,
                            email = if (company.email.isNotBlank()) company.email else empresaLocal.email,
                            ruc = if (!company.ruc.isNullOrBlank()) company.ruc else empresaLocal.ruc
                        )
                        empresaDao.insertEmpresa(empresaActualizada)
                        Log.d("EmpresaRepository", "Empresa sincronizada con merge desde Firebase: ${empresaActualizada.nombre}")
                    } else {
                        // Si no hay datos locales O Firebase tiene datos completos, usar los de Firebase directamente
                        val empresaEntity = company.toEntity()
                        empresaDao.insertEmpresa(empresaEntity)
                        Log.d("EmpresaRepository", "Empresa sincronizada desde Firebase (datos completos): ${company.nombre}")
                    }
                }
            } else {
                Log.d("EmpresaRepository", "No se encontró información de empresa en Firebase")
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("EmpresaRepository", "Error al sincronizar desde Firebase", e)
            Result.failure(e)
        }
    }
    
    /**
     * Sincroniza la información de la empresa a Firebase
     */
    private suspend fun syncEmpresaToFirebase(empresa: EmpresaEntity): Result<Unit> {
        return try {
            val companyFirebase = empresa.toCompany()
            
            // Usar un ID de documento fijo para la empresa
            val empresaDocId = "empresa_principal"
            
            // Verificar si el documento existe
            val docRef = companiesCollection.document(empresaDocId)
            val existingDoc = docRef.get().await()
            
            if (existingDoc.exists()) {
                // Actualizar documento existente
                docRef.set(companyFirebase).await()
                Log.d("EmpresaRepository", "Empresa actualizada en Firebase: ${empresa.nombre}")
            } else {
                // Crear nuevo documento con ID fijo
                docRef.set(companyFirebase).await()
                Log.d("EmpresaRepository", "Empresa creada en Firebase: ${empresa.nombre}")
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("EmpresaRepository", "Error al sincronizar empresa a Firebase: ${e.message}")
            Result.failure(e)
        }
    }
    
    /**
     * Verifica si existe información de empresa
     */
    suspend fun existeEmpresa(): Boolean {
        return empresaDao.existeEmpresa() > 0
    }
    
    /**
     * Crea una empresa por defecto si no existe
     */
    suspend fun crearEmpresaPorDefecto(): Result<Unit> {
        return try {
            if (!existeEmpresa()) {
                val empresaDefecto = EmpresaEntity(
                    id = 1,
                    nombre = "TuYYo Joyería",
                    direccion = "",
                    telefono = "",
                    email = "",
                    ruc = null,
                    logoPath = null
                )
                return saveEmpresa(empresaDefecto)
            } else {
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Log.e("EmpresaRepository", "Error al crear empresa por defecto", e)
            Result.failure(e)
        }
    }
}