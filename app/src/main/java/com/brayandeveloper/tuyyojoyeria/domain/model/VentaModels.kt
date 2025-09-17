package com.brayandeveloper.tuyyojoyeria.domain.model

import com.brayandeveloper.tuyyojoyeria.data.database.entities.VentaEntity
import com.brayandeveloper.tuyyojoyeria.data.database.entities.ClienteEntity
import com.brayandeveloper.tuyyojoyeria.data.database.entities.ProductoEntity

/**
 * Modelo que representa una venta completa con todos sus detalles
 */
data class VentaCompleta(
    val venta: VentaEntity,
    val cliente: ClienteEntity?,
    val productos: List<ProductoVenta>
) {
    val esVentaCredito: Boolean get() = venta.estado == "PENDIENTE"
    val tieneSaldoPendiente: Boolean get() = venta.saldoPendiente > 0
    val estaPagada: Boolean get() = venta.saldoPendiente == 0.0
}

/**
 * Modelo que representa un producto en una venta
 */
data class ProductoVenta(
    val producto: ProductoEntity,
    val cantidad: Int,
    val precioUnitario: Double,
    val subtotal: Double
) {
    companion object {
        fun create(producto: ProductoEntity, cantidad: Int): ProductoVenta {
            val subtotal = producto.precioVenta * cantidad
            return ProductoVenta(
                producto = producto,
                cantidad = cantidad,
                precioUnitario = producto.precioVenta,
                subtotal = subtotal
            )
        }
    }
}

/**
 * Modelo para el carrito de compras
 */
data class CarritoVenta(
    val productos: List<ProductoVenta> = emptyList(),
    val clienteId: String? = null,
    val esCredito: Boolean = false,
    val descuento: Double = 0.0,
    val observaciones: String = ""
) {
    val subtotal: Double get() = productos.sumOf { it.subtotal }
    val total: Double get() = subtotal - descuento
    val cantidadProductos: Int get() = productos.sumOf { it.cantidad }
    val estaVacio: Boolean get() = productos.isEmpty()
    
    fun agregarProducto(producto: ProductoEntity, cantidad: Int = 1): CarritoVenta {
        val productoExistente = productos.find { it.producto.id == producto.id }
        
        return if (productoExistente != null) {
            // Si el producto ya existe, actualizar cantidad
            val nuevaCantidad = productoExistente.cantidad + cantidad
            val productosActualizados = productos.map { item ->
                if (item.producto.id == producto.id) {
                    ProductoVenta.create(producto, nuevaCantidad)
                } else {
                    item
                }
            }
            copy(productos = productosActualizados)
        } else {
            // Si es un producto nuevo, agregarlo
            val nuevoProducto = ProductoVenta.create(producto, cantidad)
            copy(productos = productos + nuevoProducto)
        }
    }
    
    fun actualizarCantidad(productoId: Long, nuevaCantidad: Int): CarritoVenta {
        val productosActualizados = if (nuevaCantidad <= 0) {
            productos.filter { it.producto.id != productoId }
        } else {
            productos.map { item ->
                if (item.producto.id == productoId) {
                    ProductoVenta.create(item.producto, nuevaCantidad)
                } else {
                    item
                }
            }
        }
        return copy(productos = productosActualizados)
    }
    
    fun removerProducto(productoId: Long): CarritoVenta {
        return copy(productos = productos.filter { it.producto.id != productoId })
    }
    
    fun limpiar(): CarritoVenta {
        return copy(
            productos = emptyList(),
            clienteId = null,
            esCredito = false,
            descuento = 0.0,
            observaciones = ""
        )
    }
}

/**
 * Estados para el proceso de venta
 */
sealed class VentaEstado {
    object Idle : VentaEstado()
    object BuscandoProductos : VentaEstado()
    object ProcesandoVenta : VentaEstado()
    data class Error(val mensaje: String) : VentaEstado()
    data class VentaCompletada(val ventaId: Long) : VentaEstado()
}

/**
 * Tipos de búsqueda de productos
 */
enum class TipoBusqueda {
    NOMBRE,
    CODIGO,
    QR
}

/**
 * Resultado de búsqueda de productos
 */
data class ResultadoBusqueda(
    val productos: List<ProductoEntity>,
    val tipoBusqueda: TipoBusqueda,
    val query: String
) {
    val hayResultados: Boolean get() = productos.isNotEmpty()
    val esResultadoUnico: Boolean get() = productos.size == 1
}

/**
 * Métodos de pago
 */
enum class MetodoPago(val displayName: String) {
    EFECTIVO("Efectivo"),
    TARJETA("Tarjeta"),
    TRANSFERENCIA("Transferencia"),
    CREDITO("Crédito")
}

/**
 * Información de pago
 */
data class InfoPago(
    val metodoPago: MetodoPago,
    val monto: Double,
    val referencia: String = ""
)

/**
 * Filtros para consulta de ventas
 */
data class FiltrosVenta(
    val fechaInicio: Long? = null,
    val fechaFin: Long? = null,
    val clienteId: Long? = null,
    val soloCredito: Boolean = false,
    val soloContado: Boolean = false,
    val conSaldoPendiente: Boolean = false
)