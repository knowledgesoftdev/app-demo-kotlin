package com.brayandeveloper.tuyyojoyeria.data.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Index
import androidx.room.ForeignKey
import com.brayandeveloper.tuyyojoyeria.data.model.Product
import com.brayandeveloper.tuyyojoyeria.data.database.entity.CategoryEntity

@Entity(
    tableName = "productos",
    indices = [Index(value = ["codigo"], unique = true), Index(value = ["categoryId"]), Index(value = ["productId"], unique = true)],
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["categoryId"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT
        )
    ]
)
data class ProductoEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val productId: String? = null, // ID único de Firebase (PR0001, PR0002, etc.)
    val codigo: String, // PU001, CO002, etc.
    val nombre: String,
    val categoryId: String, // Clave foránea a CategoryEntity
    val cantidadDisponible: Int,
    val precioCompra: Double,
    val precioVenta: Double,
    val imagenPath: String?, // Ruta local de la imagen
    val qrCode: String, // Código QR único
    val fechaCreacion: Long = System.currentTimeMillis(),
    val fechaActualizacion: Long = System.currentTimeMillis()
)

// Funciones de extensión para convertir entre Product (Firebase) y ProductoEntity (Room)
fun Product.toEntity(): ProductoEntity {
    return ProductoEntity(
        id = 0, // Room auto-generará el ID
        productId = this.productId, // ID único de Firebase
        codigo = this.codigo,
        nombre = this.nombre,
        categoryId = this.categoria, // Asumiendo que categoria contiene el categoryId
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
        productId = this.productId ?: "", // Usar el productId almacenado o vacío si es nuevo
        codigo = this.codigo,
        nombre = this.nombre,
        categoria = this.categoryId, // Usar categoryId como categoria en Firebase
        cantidadDisponible = this.cantidadDisponible,
        precioCompra = this.precioCompra,
        precioVenta = this.precioVenta,
        imagenPath = this.imagenPath,
        qrCode = this.qrCode,
        isActive = true,
        createdAt = null, // Firestore lo asignará
        updatedAt = null // Firestore lo asignará
    )
}