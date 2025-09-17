package com.brayandeveloper.tuyyojoyeria.data.database.entity

import com.brayandeveloper.tuyyojoyeria.data.model.Product
import com.brayandeveloper.tuyyojoyeria.data.database.entities.ProductoEntity
import java.util.Date

// Funciones de extensión para convertir entre Product (Firebase) y ProductoEntity (Room)

fun Product.toEntity(): ProductoEntity {
    return ProductoEntity(
        id = 0, // Room auto-genera el ID local
        codigo = this.codigo,
        nombre = this.nombre,
        categoryId = this.categoria,
        cantidadDisponible = this.cantidadDisponible,
        precioCompra = this.precioCompra,
        precioVenta = this.precioVenta,
        imagenPath = this.imagenPath,
        qrCode = this.qrCode,
        fechaCreacion = this.createdAt?.time ?: System.currentTimeMillis(),
        fechaActualizacion = this.updatedAt?.time ?: System.currentTimeMillis()
    )
}

fun ProductoEntity.toProduct(): Product {
    return Product(
        id = "", // Firebase asignará el ID del documento
        productId = "", // Se asignará al guardar en Firebase
        codigo = this.codigo,
        nombre = this.nombre,
        categoria = this.categoryId,
        cantidadDisponible = this.cantidadDisponible,
        precioCompra = this.precioCompra,
        precioVenta = this.precioVenta,
        imagenPath = this.imagenPath,
        qrCode = this.qrCode,
        isActive = true,
        createdAt = Date(this.fechaCreacion),
        updatedAt = Date(this.fechaActualizacion)
    )
}