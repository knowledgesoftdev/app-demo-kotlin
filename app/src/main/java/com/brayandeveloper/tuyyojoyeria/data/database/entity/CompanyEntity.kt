package com.brayandeveloper.tuyyojoyeria.data.database.entity

import com.brayandeveloper.tuyyojoyeria.data.model.Company
import com.brayandeveloper.tuyyojoyeria.data.database.entities.EmpresaEntity
import java.util.Date

// Funciones de extensión para convertir entre Company (Firebase) y EmpresaEntity (Room)

fun Company.toEntity(): EmpresaEntity {
    return EmpresaEntity(
        id = 1, // Solo hay un registro de empresa
        nombre = this.nombre,
        direccion = this.direccion,
        telefono = this.telefono,
        email = this.email,
        ruc = this.ruc,
        logoPath = this.logoPath,
        fechaCreacion = this.createdAt?.time ?: System.currentTimeMillis(),
        fechaActualizacion = this.updatedAt?.time ?: System.currentTimeMillis()
    )
}

fun EmpresaEntity.toCompany(): Company {
    return Company(
        id = this.id.toString(), // Incluir el ID de la entidad local
        nombre = this.nombre,
        direccion = this.direccion,
        telefono = this.telefono,
        email = this.email,
        ruc = this.ruc,
        logoPath = this.logoPath,
        isActive = true,
        createdAt = Date(this.fechaCreacion),
        updatedAt = Date(this.fechaActualizacion)
    )
}