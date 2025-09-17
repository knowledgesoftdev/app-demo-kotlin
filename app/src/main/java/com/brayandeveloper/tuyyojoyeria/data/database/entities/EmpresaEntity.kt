package com.brayandeveloper.tuyyojoyeria.data.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(
    tableName = "empresa"
)
data class EmpresaEntity(
    @PrimaryKey(autoGenerate = false)
    val id: Long = 1, // Solo habrá un registro de empresa
    val nombre: String,
    val direccion: String,
    val telefono: String,
    val email: String,
    val ruc: String? = null,
    val logoPath: String? = null, // Ruta local del logo
    val fechaCreacion: Long = System.currentTimeMillis(),
    val fechaActualizacion: Long = System.currentTimeMillis()
)