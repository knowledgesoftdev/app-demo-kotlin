package com.brayandeveloper.tuyyojoyeria.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class Product(
    @DocumentId
    val id: String = "",
    val productId: String = "", // PU0001, CO0002, AR0003, etc.
    val codigo: String = "", // Código del producto (PU001, CO002, etc.)
    val nombre: String = "",
    val categoria: String = "", // pulsera, collar, arete, duo, trio
    val cantidadDisponible: Int = 0,
    val precioCompra: Double = 0.0,
    val precioVenta: Double = 0.0,
    val imagenPath: String? = null, // Ruta local de la imagen
    val qrCode: String = "", // Código QR único
    @get:PropertyName("isActive")
    @set:PropertyName("isActive")
    var isActive: Boolean = true,
    @ServerTimestamp
    val createdAt: Date? = null,
    @ServerTimestamp
    val updatedAt: Date? = null
) {
    // Constructor sin argumentos requerido por Firestore
    constructor() : this("", "", "", "", "", 0, 0.0, 0.0, null, "", true, null, null)
}

// Clase para generar IDs automáticos de productos
object ProductIdGenerator {
    fun generateNextProductId(lastProductId: String?): String {
        if (lastProductId.isNullOrEmpty()) {
            return "PR0001"
        }
        
        // Extraer el número del último ID (ej: PR0001 -> 0001)
        val numberPart = lastProductId.substring(2)
        val nextNumber = numberPart.toInt() + 1
        
        // Formatear con ceros a la izquierda (4 dígitos)
        return "PR${String.format("%04d", nextNumber)}"
    }
}