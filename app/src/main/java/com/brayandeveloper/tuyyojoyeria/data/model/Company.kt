package com.brayandeveloper.tuyyojoyeria.data.model

import java.util.Date

data class Company(
    val id: String = "", // ID del documento en Firebase
    val nombre: String = "",
    val direccion: String = "",
    val telefono: String = "",
    val email: String = "",
    val ruc: String? = null,
    val logoPath: String? = null, // Ruta del logo en Firebase Storage
    val isActive: Boolean = true,
    val createdAt: Date? = null,
    val updatedAt: Date? = null
)