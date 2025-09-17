package com.brayandeveloper.tuyyojoyeria.data.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "abonos",
    foreignKeys = [
        ForeignKey(
            entity = VentaEntity::class,
            parentColumns = ["id"],
            childColumns = ["ventaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["ventaId"])]
)
data class AbonoEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val ventaId: Long,
    val montoAbono: Double,
    val fechaAbono: Long = System.currentTimeMillis(),
    val metodoPago: String, // "EFECTIVO", "TARJETA", "TRANSFERENCIA", etc.
    val notas: String? = null,
    val saldoAnterior: Double,
    val saldoNuevo: Double
)