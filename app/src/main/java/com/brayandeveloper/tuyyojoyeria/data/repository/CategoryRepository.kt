package com.brayandeveloper.tuyyojoyeria.data.repository

import android.util.Log
import com.brayandeveloper.tuyyojoyeria.data.model.Category
import com.brayandeveloper.tuyyojoyeria.data.model.CategoryIdGenerator
import com.brayandeveloper.tuyyojoyeria.data.database.dao.CategoryDao
import com.brayandeveloper.tuyyojoyeria.data.database.entity.CategoryEntity
import com.brayandeveloper.tuyyojoyeria.data.database.entity.toCategory
import com.brayandeveloper.tuyyojoyeria.data.database.entity.toEntity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CategoryRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val categoryDao: CategoryDao
) {
    private val categoriesCollection = firestore.collection("categories")

    // Obtener categorías como Flow para observar cambios en tiempo real
    fun getAllCategoriesFlow(): Flow<List<Category>> {
        return categoryDao.getAllActiveCategories().map { entities ->
            entities.map { it.toCategory() }
        }
    }
    
    suspend fun getAllCategories(): List<Category> {
        return try {
            // Primero intentar obtener de Room (cache local)
            val localCategories = categoryDao.getAllActiveCategoriesSync()
            
            // Si hay categorías en cache y no han pasado más de 5 minutos, usar cache
            val cacheValidTime = 5 * 60 * 1000L // 5 minutos
            val now = System.currentTimeMillis()
            
            if (localCategories.isNotEmpty() && 
                localCategories.all { (now - it.lastSyncedAt) < cacheValidTime }) {
                Log.d("CategoryRepository", "Usando categorías del cache local: ${localCategories.size}")
                return localCategories.map { it.toCategory() }
            }
            
            // Si no hay cache válido, obtener de Firebase y actualizar cache
            Log.d("CategoryRepository", "Obteniendo categorías de Firebase y actualizando cache...")
            syncCategoriesFromFirebase()
            
            // Verificar estado completo de Room
            verifyRoomDatabaseState()
            
            // Retornar las categorías actualizadas del cache
            categoryDao.getAllActiveCategoriesSync().map { it.toCategory() }
        } catch (e: Exception) {
            Log.e("CategoryRepository", "Error obteniendo categorías", e)
            // En caso de error, intentar obtener del cache local como fallback
            categoryDao.getAllActiveCategoriesSync().map { it.toCategory() }
        }
    }
    
    private suspend fun syncCategoriesFromFirebase() {
        try {
            Log.d("CategoryRepository", "Iniciando sincronización desde Firebase")
            
            // Primero limpiar todos los datos locales
            Log.d("CategoryRepository", "Limpiando datos locales de categorías...")
            categoryDao.deleteAllCategories()
            
            val snapshot = categoriesCollection
                .whereEqualTo("isActive", true)
                .get()
                .await()
            
            Log.d("CategoryRepository", "Documentos obtenidos de Firebase: ${snapshot.documents.size}")
            
            val categories = snapshot.documents.mapNotNull { document ->
                try {
                    document.toObject(Category::class.java)?.also { category ->
                        Log.d("CategoryRepository", "Categoría convertida: ${category.name} (${category.categoryId})")
                    }
                } catch (e: Exception) {
                    Log.e("CategoryRepository", "Error convirtiendo documento: ${document.id}", e)
                    null
                }
            }
            
            // Insertar datos frescos de Firebase
            categories.forEach { category ->
                val entity = category.toEntity()
                categoryDao.insertOrUpdateCategory(entity)
                Log.d("CategoryRepository", "Categoría sincronizada en Room: ${category.name}")
            }
            
            // Verificar contenido de Room después de la sincronización
            val roomCategories = categoryDao.getAllActiveCategoriesSync()
            Log.d("CategoryRepository", "=== VERIFICACIÓN ROOM ===")
            Log.d("CategoryRepository", "Total categorías en Room: ${roomCategories.size}")
            roomCategories.forEach { entity ->
                Log.d("CategoryRepository", "Room - ID: ${entity.categoryId}, Nombre: ${entity.name}, Activa: ${entity.isActive}")
            }
            Log.d("CategoryRepository", "=== FIN VERIFICACIÓN ROOM ===")
            
            Log.d("CategoryRepository", "Sincronización completada: ${categories.size} categorías")
            
        } catch (e: Exception) {
            Log.e("CategoryRepository", "Error en sincronización desde Firebase", e)
        }
    }
    
    private suspend fun verifyRoomDatabaseState() {
        try {
            Log.d("CategoryRepository", "=== ESTADO COMPLETO DE ROOM ===")
            
            // Obtener todas las categorías (activas e inactivas)
            val allCategories = categoryDao.getAllCategoriesSync()
            val activeCategories = categoryDao.getAllActiveCategoriesSync()
            val inactiveCategories = allCategories.filter { !it.isActive }
            
            Log.d("CategoryRepository", "Total categorías en Room: ${allCategories.size}")
            Log.d("CategoryRepository", "Categorías activas: ${activeCategories.size}")
            Log.d("CategoryRepository", "Categorías inactivas: ${inactiveCategories.size}")
            
            Log.d("CategoryRepository", "--- CATEGORÍAS ACTIVAS ---")
            activeCategories.forEach { entity ->
                Log.d("CategoryRepository", "✓ ${entity.categoryId} - ${entity.name} (Creada: ${entity.createdAt})")
            }
            
            if (inactiveCategories.isNotEmpty()) {
                Log.d("CategoryRepository", "--- CATEGORÍAS INACTIVAS ---")
                inactiveCategories.forEach { entity ->
                    Log.d("CategoryRepository", "✗ ${entity.categoryId} - ${entity.name} (Eliminada: ${entity.updatedAt})")
                }
            }
            
            // Obtener conteo total
            val totalCount = categoryDao.getCategoryCount()
            Log.d("CategoryRepository", "Conteo total verificado: $totalCount")
            
            Log.d("CategoryRepository", "=== FIN ESTADO ROOM ===")
            
        } catch (e: Exception) {
            Log.e("CategoryRepository", "Error verificando estado de Room", e)
        }
    }

    suspend fun getCategoryById(categoryId: String): Category? {
        return try {
            val snapshot = categoriesCollection
                .whereEqualTo("categoryId", categoryId)
                .whereEqualTo("isActive", true)
                .get()
                .await()
            
            snapshot.documents.firstOrNull()?.toObject(Category::class.java)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun addCategory(category: Category): Result<String> {
        return try {
            // Verificar si ya existe una categoría con el mismo nombre
            val existingCategory = categoryDao.getCategoryByExactName(category.name)
            if (existingCategory != null) {
                return Result.failure(Exception("Ya existe una categoría con el nombre '${category.name}'"))
            }
            
            // Generar el siguiente ID de categoría (usar Room como fuente)
            val lastCategoryId = categoryDao.getLastCategoryId() ?: getLastCategoryIdFromFirebase()
            val newCategoryId = CategoryIdGenerator.generateNextCategoryId(lastCategoryId)
            
            // Crear la categoría con el nuevo ID
            val categoryWithId = category.copy(
                categoryId = newCategoryId,
                createdAt = null, // Firestore lo asignará automáticamente
                updatedAt = null
            )
            
            // Guardar en Firebase
            val documentRef = categoriesCollection.add(categoryWithId).await()
            
            // Obtener la categoría guardada con timestamps de Firebase
            val savedCategory = documentRef.get().await().toObject(Category::class.java)
            
            // Guardar en Room (cache local)
            if (savedCategory != null) {
                val entity = savedCategory.copy(id = documentRef.id).toEntity()
                categoryDao.insertCategory(entity)
                Log.d("CategoryRepository", "Categoría guardada en Room: ${savedCategory.name} (${savedCategory.categoryId})")
                
                // Verificar que se guardó correctamente en Room
                val verifyEntity = categoryDao.getCategoryById(savedCategory.categoryId)
                if (verifyEntity != null) {
                    Log.d("CategoryRepository", "✓ Verificación Room exitosa - Categoría encontrada: ${verifyEntity.name}")
                } else {
                    Log.e("CategoryRepository", "✗ Error: Categoría NO encontrada en Room después de guardar")
                }
            }
            
            Result.success(documentRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateCategory(category: Category): Result<Unit> {
        return try {
            // Verificar si ya existe otra categoría con el mismo nombre
            val existingCategory = categoryDao.getCategoryByExactName(category.name)
            if (existingCategory != null && existingCategory.categoryId != category.categoryId) {
                return Result.failure(Exception("Ya existe una categoría con el nombre '${category.name}'"))
            }
            
            val snapshot = categoriesCollection
                .whereEqualTo("categoryId", category.categoryId)
                .get()
                .await()
            
            val document = snapshot.documents.firstOrNull()
                ?: return Result.failure(Exception("Categoría no encontrada"))
            
            val updatedCategory = category.copy(
                id = document.id,
                createdAt = category.createdAt, // Mantener fecha de creación
                updatedAt = null // Firestore asignará la nueva fecha
            )
            
            // Actualizar en Firebase
            categoriesCollection.document(document.id)
                .set(updatedCategory)
                .await()
            
            // Obtener la categoría actualizada con timestamps de Firebase
            val savedCategory = categoriesCollection.document(document.id)
                .get().await().toObject(Category::class.java)
            
            // Actualizar en Room (cache local) usando categoryId
            if (savedCategory != null) {
                categoryDao.updateCategoryById(
                    categoryId = savedCategory.categoryId,
                    name = savedCategory.name,
                    description = savedCategory.description,
                    isActive = savedCategory.isActive,
                    lastSyncedAt = System.currentTimeMillis()
                )
                Log.d("CategoryRepository", "Categoría actualizada en Room por categoryId: ${savedCategory.name} (${savedCategory.categoryId})")
                
                // Verificar que se actualizó correctamente en Room
                val verifyEntity = categoryDao.getCategoryById(savedCategory.categoryId)
                if (verifyEntity != null) {
                    Log.d("CategoryRepository", "✓ Verificación Room exitosa - Categoría actualizada: ${verifyEntity.name}")
                } else {
                    Log.e("CategoryRepository", "✗ Error: Categoría NO encontrada en Room después de actualizar")
                }
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(categoryId: String): Result<Unit> {
        return try {
            val snapshot = categoriesCollection
                .whereEqualTo("categoryId", categoryId)
                .get()
                .await()
            
            val document = snapshot.documents.firstOrNull()
                ?: return Result.failure(Exception("Categoría no encontrada"))
            
            // Soft delete: marcar como inactiva en lugar de eliminar
            val updates = mapOf(
                "isActive" to false,
                "updatedAt" to null // Firestore asignará timestamp
            )
            
            // Actualizar en Firebase
            categoriesCollection.document(document.id)
                .update(updates)
                .await()
            
            // Actualizar en Room (soft delete)
            categoryDao.softDeleteCategory(categoryId)
            Log.d("CategoryRepository", "Categoría marcada como inactiva en Room: $categoryId")
            
            // Verificar que se eliminó correctamente en Room
            val verifyEntity = categoryDao.getCategoryById(categoryId)
            if (verifyEntity != null && !verifyEntity.isActive) {
                Log.d("CategoryRepository", "✓ Verificación Room exitosa - Categoría inactiva: ${verifyEntity.name}")
            } else if (verifyEntity == null) {
                Log.e("CategoryRepository", "✗ Error: Categoría NO encontrada en Room después de eliminar")
            } else {
                Log.e("CategoryRepository", "✗ Error: Categoría sigue activa en Room después de eliminar")
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun getLastCategoryIdFromFirebase(): String? {
        return try {
            val snapshot = categoriesCollection
                .orderBy("categoryId", Query.Direction.DESCENDING)
                .limit(1)
                .get()
                .await()
            
            snapshot.documents.firstOrNull()?.toObject(Category::class.java)?.categoryId
        } catch (e: Exception) {
            null
        }
    }

    suspend fun searchCategories(query: String): List<Category> {
        return try {
            Log.d("CategoryRepository", "Buscando categorías con query: '$query'")
            
            // Asegurar que tenemos datos actualizados en cache
            getAllCategories()
            
            // Usar Room para búsqueda más eficiente
            val entities = if (query.isBlank()) {
                categoryDao.getAllActiveCategoriesSync()
            } else {
                categoryDao.searchCategories(query)
            }
            
            Log.d("CategoryRepository", "Categorías encontradas en Room: ${entities.size}")
            
            val categories = entities.map { it.toCategory() }
            
            categories.forEach { category ->
                Log.d("CategoryRepository", "Categoría encontrada: ${category.name} (${category.categoryId})")
            }
            
            categories
        } catch (e: Exception) {
            Log.e("CategoryRepository", "Error en búsqueda de categorías", e)
            emptyList()
        }
    }
    
    suspend fun syncAllCategories(): Result<Unit> {
        return try {
            syncCategoriesFromFirebase()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("CategoryRepository", "Error en sincronización manual de categorías", e)
            Result.failure(e)
        }
    }
}