package com.brayandeveloper.tuyyojoyeria.data.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "ventas",
    foreignKeys = [
        ForeignKey(
            entity = ClienteEntity::class,
            parentColumns = ["id"],
            childColumns = ["clienteId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["clienteId"]), Index(value = ["ventaId"], unique = true)]
)
data class VentaEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val ventaId: String? = null, // ID único de Firebase (VE0001, VE0002, etc.)
    val clienteId: Long? = null, // Opcional, puede ser venta sin cliente registrado
    val clienteFirebaseId: String? = null, // ID del cliente en Firebase
    val numeroVenta: String, // Número único de venta
    val totalVenta: Double,
    val descuento: Double = 0.0,
    val subtotal: Double,
    val montoPagado: Double,
    val saldoPendiente: Double,
    val estado: String, // "COMPLETADA", "PENDIENTE", "CANCELADA"
    val metodoPago: String, // "EFECTIVO", "TARJETA", "TRANSFERENCIA", "CREDITO"
    val observaciones: String = "",
    val fechaVenta: Long = System.currentTimeMillis(),
    val fechaVencimiento: Long? = null, // Solo para ventas pendientes
    val fechaCreacion: Long = System.currentTimeMillis(),
    val fechaActualizacion: Long = System.currentTimeMillis()
)