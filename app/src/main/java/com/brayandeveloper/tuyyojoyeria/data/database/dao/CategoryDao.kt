package com.brayandeveloper.tuyyojoyeria.data.database.dao

import androidx.room.*
import com.brayandeveloper.tuyyojoyeria.data.database.entity.CategoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    
    @Query("SELECT * FROM categories WHERE isActive = 1 ORDER BY categoryId ASC")
    fun getAllActiveCategories(): Flow<List<CategoryEntity>>
    
    @Query("SELECT * FROM categories WHERE isActive = 1 ORDER BY name ASC")
    suspend fun getAllActiveCategoriesSync(): List<CategoryEntity>
    
    @Query("SELECT * FROM categories ORDER BY name ASC")
    suspend fun getAllCategoriesSync(): List<CategoryEntity>
    
    @Query("SELECT * FROM categories WHERE categoryId = :categoryId AND isActive = 1 LIMIT 1")
    suspend fun getCategoryById(categoryId: String): CategoryEntity?
    
    @Query("SELECT * FROM categories WHERE (name LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' OR categoryId LIKE '%' || :query || '%') AND isActive = 1 ORDER BY categoryId ASC")
    suspend fun searchCategories(query: String): List<CategoryEntity>
    
    @Query("SELECT * FROM categories WHERE LOWER(name) = LOWER(:name) AND isActive = 1 LIMIT 1")
    suspend fun getCategoryByExactName(name: String): CategoryEntity?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryEntity>)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateCategory(category: CategoryEntity)
    
    @Update
    suspend fun updateCategory(category: CategoryEntity)
    
    @Query("UPDATE categories SET name = :name, description = :description, isActive = :isActive, lastSyncedAt = :lastSyncedAt WHERE categoryId = :categoryId")
    suspend fun updateCategoryById(categoryId: String, name: String, description: String, isActive: Boolean, lastSyncedAt: Long)
    
    @Query("UPDATE categories SET isActive = 0 WHERE categoryId = :categoryId")
    suspend fun softDeleteCategory(categoryId: String)
    
    @Query("DELETE FROM categories WHERE categoryId = :categoryId")
    suspend fun hardDeleteCategory(categoryId: String)
    
    @Query("DELETE FROM categories")
    suspend fun deleteAllCategories()
    
    @Query("SELECT COUNT(*) FROM categories WHERE isActive = 1")
    suspend fun getActiveCategoriesCount(): Int
    
    @Query("SELECT COUNT(*) FROM categories")
    suspend fun getCategoryCount(): Int
    
    @Query("SELECT categoryId FROM categories ORDER BY categoryId DESC LIMIT 1")
    suspend fun getLastCategoryId(): String?
    
    @Query("SELECT * FROM categories WHERE lastSyncedAt < :timestamp")
    suspend fun getCategoriesNeedingSync(timestamp: Long): List<CategoryEntity>
}