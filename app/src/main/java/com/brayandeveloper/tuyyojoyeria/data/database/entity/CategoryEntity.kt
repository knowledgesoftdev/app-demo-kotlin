package com.brayandeveloper.tuyyojoyeria.data.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.brayandeveloper.tuyyojoyeria.data.model.Category
import java.util.Date

@Entity(
    tableName = "categories",
    indices = [Index(value = ["categoryId"], unique = true)]
)
data class CategoryEntity(
    @PrimaryKey
    val id: String,
    val categoryId: String, // CA0001, CA0002, etc.
    val name: String,
    val description: String,
    val isActive: Boolean = true,
    val createdAt: Long? = null, // Timestamp en milisegundos
    val updatedAt: Long? = null, // Timestamp en milisegundos
    val lastSyncedAt: Long = System.currentTimeMillis() // Para sincronización
)

// Funciones de extensión para convertir entre Category y CategoryEntity
fun Category.toEntity(): CategoryEntity {
    return CategoryEntity(
        id = this.id,
        categoryId = this.categoryId,
        name = this.name,
        description = this.description,
        isActive = this.isActive,
        createdAt = this.createdAt?.time,
        updatedAt = this.updatedAt?.time
    )
}

fun CategoryEntity.toCategory(): Category {
    return Category(
        id = this.id,
        categoryId = this.categoryId,
        name = this.name,
        description = this.description,
        isActive = this.isActive,
        createdAt = this.createdAt?.let { Date(it) },
        updatedAt = this.updatedAt?.let { Date(it) }
    )
}