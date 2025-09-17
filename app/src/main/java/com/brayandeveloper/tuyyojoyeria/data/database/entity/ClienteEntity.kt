package com.brayandeveloper.tuyyojoyeria.data.database.entity

import com.brayandeveloper.tuyyojoyeria.data.model.Cliente
import com.brayandeveloper.tuyyojoyeria.data.database.entities.ClienteEntity
import java.util.Date

// Funciones de extensión para convertir entre Cliente (Firebase) y ClienteEntity (Room)

fun Cliente.toEntity(): ClienteEntity {
    return ClienteEntity(
        id = 0, // Room auto-genera el ID local
        clienteId = this.clienteId,
        nombres = this.nombres,
        apellidos = this.apellidos,
        dni = this.dni,
        direccion = this.direccion,
        sexo = this.sexo,
        celular = this.celular,
        telefono = this.telefono,
        totalComprado = this.totalComprado,
        totalDeuda = this.totalDeuda,
        fechaCreacion = this.createdAt?.time ?: System.currentTimeMillis(),
        fechaUltimaCompra = this.fechaUltimaCompra
    )
}

fun ClienteEntity.toCliente(): Cliente {
    return Cliente(
        id = "", // Firebase asignará el ID del documento
        clienteId = this.clienteId,
        nombres = this.nombres,
        apellidos = this.apellidos,
        dni = this.dni,
        direccion = this.direccion,
        sexo = this.sexo,
        celular = this.celular,
        telefono = this.telefono,
        totalComprado = this.totalComprado,
        totalDeuda = this.totalDeuda,
        isActive = true,
        createdAt = Date(this.fechaCreacion),
        updatedAt = Date(System.currentTimeMillis()),
        fechaUltimaCompra = this.fechaUltimaCompra
    )
}