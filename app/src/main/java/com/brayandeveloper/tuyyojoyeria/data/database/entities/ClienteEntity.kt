package com.brayandeveloper.tuyyojoyeria.data.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Index

@Entity(
    tableName = "clientes",
    indices = [
        Index(value = ["dni"], unique = true),
        Index(value = ["clienteId"], unique = true)
    ]
)
data class ClienteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val clienteId: String, // CL0001, CL0002, etc.
    val nombres: String, // Se guardará en mayúsculas
    val apellidos: String, // Se guardará en mayúsculas
    val dni: String, // Único
    val direccion: String,
    val sexo: String, // "M" o "F"
    val celular: String,
    val telefono: String? = null, // Campo adicional opcional
    val totalComprado: Double = 0.0,
    val totalDeuda: Double = 0.0,
    val fechaCreacion: Long = System.currentTimeMillis(),
    val fechaUltimaCompra: Long? = null
)