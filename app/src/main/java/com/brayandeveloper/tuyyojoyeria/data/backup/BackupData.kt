package com.brayandeveloper.tuyyojoyeria.data.backup

import com.brayandeveloper.tuyyojoyeria.data.database.entities.*
import com.brayandeveloper.tuyyojoyeria.data.database.entity.CategoryEntity
import com.brayandeveloper.tuyyojoyeria.data.model.Category
import kotlinx.serialization.Serializable

@Serializable
data class BackupData(
    val version: String = "1.0",
    val timestamp: Long = System.currentTimeMillis(),
    val empresa: EmpresaBackup? = null,
    val categorias: List<CategoriaBackup> = emptyList(),
    val productos: List<ProductoBackup> = emptyList(),
    val clientes: List<ClienteBackup> = emptyList(),
    val ventas: List<VentaBackup> = emptyList(),
    val ventaDetalles: List<VentaDetalleBackup> = emptyList()
)

@Serializable
data class EmpresaBackup(
    val id: String,
    val nombre: String,
    val direccion: String? = null,
    val telefono: String? = null,
    val email: String? = null,
    val ruc: String? = null,
    val logoPath: String? = null,
    val active: Boolean = true,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class CategoriaBackup(
    val id: Int,
    val nombre: String,
    val descripcion: String? = null,
    val activo: Boolean = true
)

@Serializable
data class ProductoBackup(
    val id: Int,
    val nombre: String,
    val descripcion: String? = null,
    val precio: Double,
    val stock: Int,
    val stockMinimo: Int = 0,
    val categoriaId: Int? = null,
    val codigoBarras: String? = null,
    val imagenPath: String? = null,
    val activo: Boolean = true,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class ClienteBackup(
    val id: Int,
    val nombres: String,
    val apellidos: String,
    val dni: String? = null,
    val direccion: String? = null,
    val sexo: String? = null,
    val celular: String? = null,
    val telefono: String? = null,
    val activo: Boolean = true,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class VentaBackup(
    val id: Int,
    val clienteId: Int? = null,
    val total: Double,
    val descuento: Double = 0.0,
    val metodoPago: String,
    val estado: String = "completada",
    val observaciones: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class VentaDetalleBackup(
    val id: Int,
    val ventaId: Int,
    val productoId: Int,
    val cantidad: Int,
    val precioUnitario: Double,
    val subtotal: Double
)

// Funciones de extensión para convertir entidades a backup y viceversa
fun EmpresaEntity.toBackup() = EmpresaBackup(
    id = id.toString(),
    nombre = nombre,
    direccion = direccion,
    telefono = telefono,
    email = email,
    ruc = ruc,
    logoPath = logoPath,
    active = true,
    createdAt = fechaCreacion,
    updatedAt = fechaActualizacion
)

fun EmpresaBackup.toEntity() = EmpresaEntity(
    id = id.toLongOrNull() ?: 1L,
    nombre = nombre,
    direccion = direccion ?: "",
    telefono = telefono ?: "",
    email = email ?: "",
    ruc = ruc,
    logoPath = logoPath,
    fechaCreacion = createdAt,
    fechaActualizacion = updatedAt
)

fun CategoryEntity.toBackup() = CategoriaBackup(
    id = categoryId.toIntOrNull() ?: 0,
    nombre = name,
    descripcion = description,
    activo = isActive
)

fun Category.toBackup() = CategoriaBackup(
    id = id.toIntOrNull() ?: 0,
    nombre = name,
    descripcion = description ?: "",
    activo = isActive
)

fun CategoriaBackup.toEntity() = CategoryEntity(
    id = "", // Se asignará automáticamente
    categoryId = "CA${id.toString().padStart(4, '0')}",
    name = nombre,
    description = descripcion ?: "",
    isActive = activo
)

fun ProductoEntity.toBackup() = ProductoBackup(
    id = id.toInt(),
    nombre = nombre,
    descripcion = null,
    precio = precioVenta,
    stock = cantidadDisponible,
    stockMinimo = 0,
    categoriaId = null,
    codigoBarras = codigo,
    imagenPath = imagenPath,
    activo = true,
    createdAt = fechaCreacion,
    updatedAt = fechaActualizacion
)

fun ProductoBackup.toEntity() = ProductoEntity(
    id = id.toLong(),
    productId = null,
    codigo = codigoBarras ?: "PR${id.toString().padStart(4, '0')}",
    nombre = nombre,
    categoryId = categoriaId?.toString() ?: "1",
    cantidadDisponible = stock,
    precioCompra = precio * 0.7,
    precioVenta = precio,
    imagenPath = imagenPath,
    qrCode = "QR${id.toString().padStart(6, '0')}",
    fechaCreacion = createdAt,
    fechaActualizacion = updatedAt
)

fun ClienteEntity.toBackup() = ClienteBackup(
    id = id.toInt(),
    nombres = nombres,
    apellidos = apellidos,
    dni = dni ?: "",
    direccion = direccion ?: "",
    sexo = sexo ?: "",
    celular = celular ?: "",
    telefono = telefono,
    activo = true,
    createdAt = fechaCreacion,
    updatedAt = fechaCreacion
)

fun ClienteBackup.toEntity() = ClienteEntity(
    id = id.toLong(),
    clienteId = id.toString(),
    nombres = nombres,
    apellidos = apellidos,
    dni = dni ?: "",
    direccion = direccion ?: "",
    sexo = sexo ?: "",
    celular = celular ?: "",
    telefono = telefono ?: "",
    totalComprado = 0.0,
    totalDeuda = 0.0,
    fechaCreacion = createdAt,
    fechaUltimaCompra = null
)

fun VentaEntity.toBackup() = VentaBackup(
    id = id.toInt(),
    clienteId = clienteId?.toInt(),
    total = totalVenta,
    descuento = descuento,
    metodoPago = metodoPago,
    estado = estado,
    observaciones = observaciones ?: "",
    createdAt = fechaCreacion,
    updatedAt = fechaActualizacion
)

fun VentaBackup.toEntity() = VentaEntity(
    id = id.toLong(),
    ventaId = "VE${id.toString().padStart(4, '0')}",
    clienteId = clienteId?.toLong(),
    clienteFirebaseId = null,
    numeroVenta = "VE${id.toString().padStart(4, '0')}",
    totalVenta = total,
    descuento = descuento,
    subtotal = total - descuento,
    montoPagado = if (estado == "completada") total else 0.0,
    saldoPendiente = if (estado == "pendiente") total else 0.0,
    estado = estado,
    metodoPago = metodoPago ?: "efectivo",
    observaciones = observaciones ?: "",
    fechaVenta = createdAt,
    fechaVencimiento = null,
    fechaCreacion = createdAt,
    fechaActualizacion = updatedAt
)

fun VentaDetalleEntity.toBackup() = VentaDetalleBackup(
    id = id.toInt(),
    ventaId = ventaId.toInt(),
    productoId = productoId.toInt(),
    cantidad = cantidad,
    precioUnitario = precioUnitario,
    subtotal = subtotal
)

fun VentaDetalleBackup.toEntity() = VentaDetalleEntity(
    id = id.toLong(),
    ventaId = ventaId.toLong(),
    productoId = productoId.toLong(),
    codigoProducto = "", // Se debe obtener del producto
    nombreProducto = "", // Se debe obtener del producto
    cantidad = cantidad,
    precioUnitario = precioUnitario,
    subtotal = subtotal
)