package com.brayandeveloper.tuyyojoyeria.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class Category(
    @DocumentId
    val id: String = "",
    val categoryId: String = "", // CA0001, CA0002, etc.
    val name: String = "",
    val description: String = "",
    @get:PropertyName("isActive")
    @set:PropertyName("isActive")
    var isActive: Boolean = true,
    @ServerTimestamp
    val createdAt: Date? = null,
    @ServerTimestamp
    val updatedAt: Date? = null
) {
    // Constructor sin argumentos requerido por Firestore
    constructor() : this("", "", "", "", true, null, null)
}

// Clase para generar IDs automáticos de categorías
object CategoryIdGenerator {
    fun generateNextCategoryId(lastCategoryId: String?): String {
        if (lastCategoryId.isNullOrEmpty()) {
            return "CA0001"
        }
        
        // Extraer el número del último ID (ej: CA0001 -> 0001)
        val numberPart = lastCategoryId.substring(2)
        val nextNumber = numberPart.toInt() + 1
        
        // Formatear con ceros a la izquierda (4 dígitos)
        return "CA${String.format("%04d", nextNumber)}"
    }
}