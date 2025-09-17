package com.brayandeveloper.tuyyojoyeria.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class Venta(
    @DocumentId
    val id: String = "",
    val ventaId: String = "", // VE0001, VE0002, etc.
    val clienteId: String? = null, // ID del cliente (puede ser null para ventas sin cliente)
    val total: Double = 0.0,
    val descuento: Double = 0.0,
    val subtotal: Double = 0.0,
    val metodoPago: String = "", // EFECTIVO, TARJETA, TRANSFERENCIA, CREDITO
    val estado: String = "", // COMPLETADA, PENDIENTE, CANCELADA
    val saldoPendiente: Double = 0.0,
    val observaciones: String = "",
    @get:PropertyName("isActive")
    @set:PropertyName("isActive")
    var isActive: Boolean = true,
    @ServerTimestamp
    val createdAt: Date? = null,
    @ServerTimestamp
    val updatedAt: Date? = null
) {
    // Constructor sin argumentos requerido por Firestore
    constructor() : this("", "", null, 0.0, 0.0, 0.0, "", "", 0.0, "", true, null, null)
}

data class VentaDetalle(
    @DocumentId
    val id: String = "",
    val detalleId: String = "", // VD0001, VD0002, etc.
    val ventaId: String = "", // ID de la venta padre
    val productoId: Long = 0, // ID local del producto en Room
    val productFirebaseId: String? = null, // Código del producto en Firebase (PR0001)
    val productoCodigo: String = "", // Código del producto para referencia
    val productoNombre: String = "", // Nombre del producto para referencia
    val cantidad: Int = 0,
    val precioUnitario: Double = 0.0,
    val subtotal: Double = 0.0,
    @get:PropertyName("isActive")
    @set:PropertyName("isActive")
    var isActive: Boolean = true,
    @ServerTimestamp
    val createdAt: Date? = null,
    @ServerTimestamp
    val updatedAt: Date? = null
) {
    // Constructor sin argumentos requerido por Firestore
    constructor() : this("", "", "", 0, null, "", "", 0, 0.0, 0.0, true, null, null)
}

// Clase para generar IDs automáticos de ventas
object VentaIdGenerator {
    fun generateNextVentaId(lastVentaId: String?): String {
        if (lastVentaId.isNullOrEmpty()) {
            return "VE0001"
        }
        
        // Extraer el número del último ID (ej: VE0001 -> 0001)
        val numberPart = lastVentaId.substring(2)
        val nextNumber = numberPart.toInt() + 1
        
        // Formatear con ceros a la izquierda (4 dígitos)
        return "VE${String.format("%04d", nextNumber)}"
    }
}

// Clase para generar IDs automáticos de detalles de venta
object VentaDetalleIdGenerator {
    fun generateNextDetalleId(lastDetalleId: String?): String {
        if (lastDetalleId.isNullOrEmpty()) {
            return "VD0001"
        }
        
        // Extraer el número del último ID (ej: VD0001 -> 0001)
        val numberPart = lastDetalleId.substring(2)
        val nextNumber = numberPart.toInt() + 1
        
        // Formatear con ceros a la izquierda (4 dígitos)
        return "VD${String.format("%04d", nextNumber)}"
    }
}