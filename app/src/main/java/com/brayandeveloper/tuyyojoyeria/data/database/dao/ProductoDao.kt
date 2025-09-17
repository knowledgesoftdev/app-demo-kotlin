package com.brayandeveloper.tuyyojoyeria.data.database.dao

import androidx.room.*
import com.brayandeveloper.tuyyojoyeria.data.database.entities.ProductoEntity
import com.brayandeveloper.tuyyojoyeria.data.database.entity.CategoryEntity
import kotlinx.coroutines.flow.Flow

// Clase de datos para productos con información de categoría
data class ProductoWithCategory(
    @Embedded val producto: ProductoEntity,
    @Relation(
        parentColumn = "categoryId",
        entityColumn = "categoryId"
    )
    val category: CategoryEntity?
)

@Dao
interface ProductoDao {
    
    @Query("SELECT * FROM productos ORDER BY fechaCreacion DESC")
    fun getAllProductos(): Flow<List<ProductoEntity>>
    
    @Transaction
    @Query("SELECT * FROM productos ORDER BY fechaCreacion DESC")
    fun getAllProductosWithCategory(): Flow<List<ProductoWithCategory>>
    
    @Query("SELECT * FROM productos WHERE id = :id")
    suspend fun getProductoById(id: Long): ProductoEntity?
    
    @Query("SELECT * FROM productos WHERE productId = :productId")
    suspend fun getProductoByProductId(productId: String): ProductoEntity?
    
    @Query("SELECT * FROM productos WHERE codigo = :codigo")
    suspend fun getProductoByCodigo(codigo: String): ProductoEntity?
    
    @Query("SELECT * FROM productos WHERE qrCode = :qrCode")
    suspend fun getProductoByQR(qrCode: String): ProductoEntity?
    
    @Query("SELECT * FROM productos WHERE nombre LIKE '%' || :nombre || '%'")
    suspend fun buscarProductosPorNombre(nombre: String): List<ProductoEntity>
    
    @Query("SELECT * FROM productos WHERE LOWER(nombre) = LOWER(:nombre) LIMIT 1")
    suspend fun getProductoByExactName(nombre: String): ProductoEntity?
    
    @Query("SELECT * FROM productos WHERE nombre LIKE :query AND cantidadDisponible > 0 ORDER BY nombre ASC")
    fun searchProductosDisponibles(query: String): Flow<List<ProductoEntity>>
    
    @Query("SELECT * FROM productos WHERE cantidadDisponible <= 3 ORDER BY cantidadDisponible ASC")
    fun getProductosStockBajo(): Flow<List<ProductoEntity>>
    
    @Query("SELECT * FROM productos WHERE categoryId = :categoryId ORDER BY nombre ASC")
    suspend fun getProductosPorCategoria(categoryId: String): List<ProductoEntity>
    
    @Query("SELECT MAX(CAST(SUBSTR(codigo, 3) AS INTEGER)) FROM productos WHERE categoryId = :categoryId")
    suspend fun getUltimoNumeroCategoria(categoryId: String): Int?
    
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertProducto(producto: ProductoEntity): Long
    
    @Update
    suspend fun updateProducto(producto: ProductoEntity)
    
    @Query("UPDATE productos SET nombre = :nombre, precioCompra = :precioCompra, precioVenta = :precioVenta, cantidadDisponible = :cantidadDisponible, categoryId = :categoryId, imagenPath = :imagenPath, fechaActualizacion = :fechaActualizacion WHERE productId = :productId")
    suspend fun updateProductoByProductId(productId: String, nombre: String, precioCompra: Double, precioVenta: Double, cantidadDisponible: Int, categoryId: String, imagenPath: String?, fechaActualizacion: Long)
    
    @Delete
    suspend fun deleteProducto(producto: ProductoEntity)
    
    @Query("DELETE FROM productos WHERE productId = :productId")
    suspend fun deleteProductoByProductId(productId: String)
    
    @Query("UPDATE productos SET cantidadDisponible = cantidadDisponible - :cantidad WHERE id = :id")
    suspend fun reducirStock(id: Long, cantidad: Int)
    
    @Query("UPDATE productos SET cantidadDisponible = cantidadDisponible + :cantidad WHERE id = :id")
    suspend fun aumentarStock(id: Long, cantidad: Int)
    
    @Query("UPDATE productos SET fechaActualizacion = :fecha WHERE id = :id")
    suspend fun actualizarFechaModificacion(id: Long, fecha: Long = System.currentTimeMillis())
    
    // Métodos adicionales para sincronización con Firebase
    @Query("SELECT * FROM productos ORDER BY nombre ASC")
    suspend fun getAllProductosSync(): List<ProductoEntity>
    
    @Query("SELECT * FROM productos WHERE cantidadDisponible > 0 ORDER BY nombre ASC")
    suspend fun getAllActiveProductosSync(): List<ProductoEntity>
    
    @Query("SELECT COUNT(*) FROM productos")
    suspend fun getProductCount(): Int
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateProduct(producto: ProductoEntity): Long
    
    @Query("DELETE FROM productos")
    suspend fun deleteAllProducts()
    
    @Query("SELECT codigo FROM productos ORDER BY codigo DESC LIMIT 1")
    suspend fun getLastProductCode(): String?
}