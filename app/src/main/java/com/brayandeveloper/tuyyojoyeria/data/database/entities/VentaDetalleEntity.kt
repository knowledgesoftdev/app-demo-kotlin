package com.brayandeveloper.tuyyojoyeria.data.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "venta_detalles",
    foreignKeys = [
        ForeignKey(
            entity = VentaEntity::class,
            parentColumns = ["id"],
            childColumns = ["ventaId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ProductoEntity::class,
            parentColumns = ["id"],
            childColumns = ["productoId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["ventaId"]), Index(value = ["productoId"]), Index(value = ["detalleId"], unique = true)]
)
data class VentaDetalleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val detalleId: String? = null, // ID único de Firebase (VD0001, VD0002, etc.)
    val ventaId: Long,
    val ventaFirebaseId: String? = null, // ID de la venta en Firebase
    val productoId: Long, // ID numérico para relación en Room
    val productFirebaseId: String? = null, // Código del producto en Firebase (PR0001)
    val codigoProducto: String, // Para mantener referencia aunque se elimine el producto
    val nombreProducto: String,
    val cantidad: Int,
    val precioUnitario: Double,
    val subtotal: Double,
    val fechaCreacion: Long = System.currentTimeMillis(),
    val fechaActualizacion: Long = System.currentTimeMillis()
)