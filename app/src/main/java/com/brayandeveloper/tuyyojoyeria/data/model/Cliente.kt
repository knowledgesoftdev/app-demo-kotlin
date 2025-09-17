package com.brayandeveloper.tuyyojoyeria.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class Cliente(
    @DocumentId
    val id: String = "",
    val clienteId: String = "", // CL0001, CL0002, etc.
    val nombres: String = "",
    val apellidos: String = "",
    val dni: String = "",
    val direccion: String = "",
    val sexo: String = "", // "M" o "F"
    val celular: String = "",
    val telefono: String? = null,
    val totalComprado: Double = 0.0,
    val totalDeuda: Double = 0.0,
    @get:PropertyName("isActive")
    @set:PropertyName("isActive")
    var isActive: Boolean = true,
    @ServerTimestamp
    val createdAt: Date? = null,
    @ServerTimestamp
    val updatedAt: Date? = null,
    val fechaUltimaCompra: Long? = null
) {
    // Constructor sin argumentos requerido por Firestore
    constructor() : this("", "", "", "", "", "", "", "", null, 0.0, 0.0, true, null, null, null)
}

// Clase para generar IDs automáticos de clientes
object ClienteIdGenerator {
    fun generateNextClienteId(lastClienteId: String?): String {
        if (lastClienteId.isNullOrEmpty()) {
            return "CL0001"
        }
        
        // Extraer el número del último ID (ej: CL0001 -> 0001)
        val numberPart = lastClienteId.substring(2)
        val nextNumber = numberPart.toInt() + 1
        
        // Formatear con ceros a la izquierda (4 dígitos)
        return "CL${String.format("%04d", nextNumber)}"
    }
}