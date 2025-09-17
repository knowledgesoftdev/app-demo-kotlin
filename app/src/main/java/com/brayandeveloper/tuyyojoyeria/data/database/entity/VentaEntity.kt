package com.brayandeveloper.tuyyojoyeria.data.database.entity

import com.brayandeveloper.tuyyojoyeria.data.model.Venta
import com.brayandeveloper.tuyyojoyeria.data.model.VentaDetalle
import com.brayandeveloper.tuyyojoyeria.data.database.entities.VentaEntity
import com.brayandeveloper.tuyyojoyeria.data.database.entities.VentaDetalleEntity
import java.util.Date

// Funciones de extensión para convertir entre Venta (Firebase) y VentaEntity (Room)

fun Venta.toEntity(): VentaEntity {
    return VentaEntity(
        id = 0, // Room auto-genera el ID local
        ventaId = this.ventaId,
        clienteId = null, // Se debe mapear por separado usando clienteId de Firebase
        clienteFirebaseId = this.clienteId,
        numeroVenta = this.ventaId, // Usar ventaId como número de venta
        totalVenta = this.total,
        descuento = this.descuento,
        subtotal = this.subtotal,
        montoPagado = if (this.estado == "COMPLETADA") this.total - this.saldoPendiente else 0.0,
        saldoPendiente = this.saldoPendiente,
        estado = this.estado,
        metodoPago = this.metodoPago,
        observaciones = this.observaciones,
        fechaVenta = this.createdAt?.time ?: System.currentTimeMillis(),
        fechaVencimiento = null, // Se puede calcular según la lógica de negocio
        fechaCreacion = this.createdAt?.time ?: System.currentTimeMillis(),
        fechaActualizacion = this.updatedAt?.time ?: System.currentTimeMillis()
    )
}

fun VentaEntity.toVenta(): Venta {
    return Venta(
        id = "", // Firebase asignará el ID del documento
        ventaId = this.ventaId ?: "",
        clienteId = this.clienteFirebaseId,
        total = this.totalVenta,
        descuento = this.descuento,
        subtotal = this.subtotal,
        metodoPago = this.metodoPago,
        estado = this.estado,
        saldoPendiente = this.saldoPendiente,
        observaciones = this.observaciones,
        isActive = true,
        createdAt = Date(this.fechaCreacion),
        updatedAt = Date(this.fechaActualizacion)
    )
}

// Funciones de extensión para convertir entre VentaDetalle (Firebase) y VentaDetalleEntity (Room)

fun VentaDetalle.toEntity(): VentaDetalleEntity {
    return VentaDetalleEntity(
        id = 0, // Room auto-genera el ID local
        detalleId = this.detalleId,
        ventaId = 0, // Se debe mapear por separado usando ventaId de Firebase
        ventaFirebaseId = this.ventaId,
        productoId = this.productoId,
        productFirebaseId = this.productFirebaseId, // Código del producto (PR0001)
        codigoProducto = this.productoCodigo,
        nombreProducto = this.productoNombre,
        cantidad = this.cantidad,
        precioUnitario = this.precioUnitario,
        subtotal = this.subtotal,
        fechaCreacion = this.createdAt?.time ?: System.currentTimeMillis(),
        fechaActualizacion = this.updatedAt?.time ?: System.currentTimeMillis()
    )
}

fun VentaDetalleEntity.toVentaDetalle(): VentaDetalle {
    return VentaDetalle(
        id = "", // Firebase asignará el ID del documento
        detalleId = this.detalleId ?: "",
        ventaId = this.ventaFirebaseId ?: "",
        productoId = this.productoId,
        productFirebaseId = this.productFirebaseId, // Código del producto (PR0001)
        productoCodigo = this.codigoProducto,
        productoNombre = this.nombreProducto,
        cantidad = this.cantidad,
        precioUnitario = this.precioUnitario,
        subtotal = this.subtotal,
        isActive = true,
        createdAt = Date(this.fechaCreacion),
        updatedAt = Date(this.fechaActualizacion)
    )
}