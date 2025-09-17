package com.brayandeveloper.tuyyojoyeria.domain.repository

import android.util.Log
import com.brayandeveloper.tuyyojoyeria.data.database.dao.ProductoDao
import com.brayandeveloper.tuyyojoyeria.data.database.entities.ProductoEntity
import com.brayandeveloper.tuyyojoyeria.data.model.Product
import com.brayandeveloper.tuyyojoyeria.data.model.ProductIdGenerator
import com.brayandeveloper.tuyyojoyeria.data.database.entities.toEntity
import com.brayandeveloper.tuyyojoyeria.data.database.entities.toProduct
import com.brayandeveloper.tuyyojoyeria.data.repository.CategoryRepository
import com.brayandeveloper.tuyyojoyeria.domain.model.ProductCategory
import com.brayandeveloper.tuyyojoyeria.domain.service.ProductCodeService
import com.brayandeveloper.tuyyojoyeria.domain.service.QRCodeService
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProductoRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val productoDao: ProductoDao,
    private val productCodeService: ProductCodeService,
    private val qrCodeService: QRCodeService,
    private val categoryRepository: CategoryRepository
) {
    private val productsCollection = firestore.collection("products")
    
    fun getAllProductos(): Flow<List<ProductoEntity>> {
        return productoDao.getAllProductos()
    }
    
    suspend fun getAllProductosSync(): List<ProductoEntity> {
        return productoDao.getAllProductosSync()
    }
    
    // Sincronización desde Firebase a Room (cache local)
    suspend fun syncProductsFromFirebase() {
        try {
            Log.d("ProductoRepository", "Iniciando sincronización desde Firebase...")
            
            // Primero limpiar todos los datos locales
            Log.d("ProductoRepository", "Limpiando datos locales de productos...")
            productoDao.deleteAllProducts()
            
            val snapshot = productsCollection
                .whereEqualTo("isActive", true)
                .get()
                .await()
            
            val products = snapshot.documents.mapNotNull { doc ->
                doc.toObject(Product::class.java)?.copy(id = doc.id)
            }
            
            Log.d("ProductoRepository", "Productos obtenidos de Firebase: ${products.size}")
            
            // Insertar datos frescos de Firebase
            products.forEach { product ->
                val entity = product.toEntity()
                productoDao.insertOrUpdateProduct(entity)
                Log.d("ProductoRepository", "Producto sincronizado en Room: ${product.nombre} (${product.codigo})")
            }
            
            // Verificar estado de Room después de la sincronización
            verifyRoomDatabaseState()
            
            Log.d("ProductoRepository", "Sincronización completada: ${products.size} productos")
            
        } catch (e: Exception) {
            Log.e("ProductoRepository", "Error en sincronización desde Firebase", e)
        }
    }
    
    fun observarProductos(): Flow<List<ProductoEntity>> {
        return getAllProductos()
    }
    
    fun getProductosStockBajo(): Flow<List<ProductoEntity>> {
        return productoDao.getProductosStockBajo()
    }
    
    suspend fun getProductoById(id: Long): ProductoEntity? {
        return productoDao.getProductoById(id)
    }

    suspend fun getProductoByProductId(productId: String): ProductoEntity? {
        return productoDao.getProductoByProductId(productId)
    }

    suspend fun getProductoByCodigo(codigo: String): ProductoEntity? {
        return productoDao.getProductoByCodigo(codigo)
    }
    
    suspend fun getProductoByQR(qrCode: String): ProductoEntity? {
        return productoDao.getProductoByQR(qrCode)
    }
    
    suspend fun buscarProductos(query: String): List<ProductoEntity> {
        // Buscar por nombre
        val porNombre = productoDao.buscarProductosPorNombre(query)
        
        // Buscar por código exacto
        val porCodigo = productoDao.getProductoByCodigo(query)
        
        // Buscar por QR
        val porQR = productoDao.getProductoByQR(query)
        
        // Combinar resultados sin duplicados
        val resultados = mutableSetOf<ProductoEntity>()
        resultados.addAll(porNombre)
        porCodigo?.let { resultados.add(it) }
        porQR?.let { resultados.add(it) }
        
        return resultados.toList()
    }
    
    suspend fun getProductosPorCategoria(categoria: String): List<ProductoEntity> {
        return productoDao.getProductosPorCategoria(categoria)
    }
    
    /**
     * Crea un nuevo producto con código y QR automáticos
     */
    suspend fun crearProducto(
        nombre: String,
        categoryId: String, // Usar categoryId de Firebase directamente
        cantidadDisponible: Int,
        precioCompra: Double,
        precioVenta: Double,
        imagenPath: String? = null,
        codigoPersonalizado: String? = null
    ): Result<ProductoEntity> {
        return try {
            // Verificar si ya existe un producto con el mismo nombre
            val existingProduct = productoDao.getProductoByExactName(nombre)
            if (existingProduct != null) {
                return Result.failure(Exception("Ya existe un producto con el nombre '$nombre'"))
            }
            
            // Asegurar que las categorías estén sincronizadas en Room
            categoryRepository.getAllCategories()
            
            // Mapear categoryId a ProductCategory para generar código
            val categoria = when {
                categoryId.startsWith("CA") -> {
                    // Para categorías de Firebase, obtener el nombre y mapear
                    val category = categoryRepository.getCategoryById(categoryId)
                    when (category?.name?.lowercase()) {
                        "pulsera", "pulseras" -> ProductCategory.PULSERA
                        "collar", "collares" -> ProductCategory.COLLAR
                        "arete", "aretes", "pendiente", "pendientes" -> ProductCategory.ARETE
                        "dúo", "duo", "conjunto de dos", "dos piezas" -> ProductCategory.DUO
                        "trío", "trio", "conjunto de tres", "tres piezas" -> ProductCategory.TRIO
                        else -> ProductCategory.PULSERA // Default
                    }
                }
                else -> ProductCategory.values().find { it.prefix == categoryId } ?: ProductCategory.PULSERA
            }
            
            // Generar código automático o validar el personalizado
            val codigo = productCodeService.generateOrValidateCode(codigoPersonalizado, categoria, categoryId)
            
            // Generar QR único
            val qrCode = qrCodeService.generateProductQRCode(codigo, nombre)
            
            val producto = ProductoEntity(
                codigo = codigo,
                nombre = nombre,
                categoryId = categoryId, // Usar el categoryId de Firebase directamente
                cantidadDisponible = cantidadDisponible,
                precioCompra = precioCompra,
                precioVenta = precioVenta,
                imagenPath = imagenPath,
                qrCode = qrCode
            )
            
            // Generar el siguiente ID de producto para Firebase
            val lastProductId = getLastProductIdFromFirebase()
            val newProductId = ProductIdGenerator.generateNextProductId(lastProductId)
            
            // Convertir a modelo de Firebase
            val productForFirebase = producto.toProduct().copy(
                productId = newProductId,
                createdAt = null, // Firestore lo asignará automáticamente
                updatedAt = null
            )
            
            // Guardar en Firebase
            val documentRef = productsCollection.add(productForFirebase).await()
            Log.d("ProductoRepository", "Producto guardado en Firebase: ${productForFirebase.nombre} (${productForFirebase.codigo})")
            
            // Obtener el producto guardado con timestamps de Firebase
            val savedProduct = documentRef.get().await().toObject(Product::class.java)
            
            // Guardar en Room (cache local)
            if (savedProduct != null) {
                val entity = savedProduct.copy(id = documentRef.id).toEntity()
                val id = productoDao.insertProducto(entity)
                Log.d("ProductoRepository", "Producto guardado en Room: ${savedProduct.nombre} (${savedProduct.codigo})")
                
                // Verificar que se guardó correctamente en Room
                val verifyEntity = productoDao.getProductoByCodigo(savedProduct.codigo)
                Log.d("ProductoRepository", "Verificación Room - Producto existe: ${verifyEntity != null}")
                
                if (id > 0) {
                    Result.success(entity.copy(id = id))
                } else {
                    Result.failure(Exception("Error al insertar el producto en Room"))
                }
            } else {
                Result.failure(Exception("Error al obtener el producto guardado de Firebase"))
            }
        } catch (e: Exception) {
            Log.e("ProductoRepository", "Error al crear producto", e)
            Result.failure(e)
        }
    }
    
    /**
     * Actualiza un producto existente usando productId
     */
    suspend fun actualizarProducto(producto: ProductoEntity): Result<Unit> {
        return try {
            // Verificar si ya existe otro producto con el mismo nombre
            val existingProduct = productoDao.getProductoByExactName(producto.nombre)
            if (existingProduct != null && existingProduct.productId != producto.productId) {
                return Result.failure(Exception("Ya existe un producto con el nombre '${producto.nombre}'"))
            }
            
            val productoActualizado = producto.copy(
                fechaActualizacion = System.currentTimeMillis()
            )
            
            // Actualizar en Firebase usando productId
            val productForFirebase = productoActualizado.toProduct().copy(
                updatedAt = null // Firestore lo asignará automáticamente
            )
            
            // Buscar el documento en Firebase por productId
            val querySnapshot = productsCollection
                .whereEqualTo("productId", producto.productId)
                .get()
                .await()
            
            if (!querySnapshot.isEmpty) {
                val documentId = querySnapshot.documents.first().id
                productsCollection.document(documentId)
                    .set(productForFirebase)
                    .await()
                Log.d("ProductoRepository", "Producto actualizado en Firebase: ${productForFirebase.nombre} (${productForFirebase.productId})")
            }
            
            // Actualizar en Room usando productId
            productoDao.updateProductoByProductId(
                productId = productoActualizado.productId ?: "",
                nombre = productoActualizado.nombre,
                precioCompra = productoActualizado.precioCompra,
                precioVenta = productoActualizado.precioVenta,
                cantidadDisponible = productoActualizado.cantidadDisponible,
                categoryId = productoActualizado.categoryId,
                imagenPath = productoActualizado.imagenPath,
                fechaActualizacion = productoActualizado.fechaActualizacion
            )
            Log.d("ProductoRepository", "Producto actualizado en Room por productId: ${productoActualizado.nombre} (${productoActualizado.productId})")
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ProductoRepository", "Error al actualizar producto", e)
            Result.failure(e)
        }
    }
    
    /**
     * Elimina un producto usando productId
     */
    suspend fun eliminarProducto(producto: ProductoEntity): Result<Unit> {
        return try {
            // Marcar como inactivo en Firebase usando productId
            val querySnapshot = productsCollection
                .whereEqualTo("productId", producto.productId)
                .get()
                .await()
            
            if (!querySnapshot.isEmpty) {
                val documentId = querySnapshot.documents.first().id
                productsCollection.document(documentId)
                    .update("isActive", false)
                    .await()
                Log.d("ProductoRepository", "Producto marcado como inactivo en Firebase: ${producto.nombre} (${producto.productId})")
            }
            
            // Eliminar de Room usando productId
            productoDao.deleteProductoByProductId(producto.productId ?: "")
            Log.d("ProductoRepository", "Producto eliminado de Room por productId: ${producto.nombre} (${producto.productId})")
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ProductoRepository", "Error al eliminar producto", e)
            Result.failure(e)
        }
    }
    
    /**
     * Reduce el stock de un producto (para ventas)
     */
    suspend fun reducirStock(productoId: Long, cantidad: Int): Result<Unit> {
        return try {
            productoDao.reducirStock(productoId, cantidad)
            productoDao.actualizarFechaModificacion(productoId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * Aumenta el stock de un producto (para devoluciones o reposición)
     */
    suspend fun aumentarStock(productoId: Long, cantidad: Int): Result<Unit> {
        return try {
            productoDao.aumentarStock(productoId, cantidad)
            productoDao.actualizarFechaModificacion(productoId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * Actualiza la cantidad de un producto por ID
     */
    suspend fun actualizarCantidadProducto(id: Long, nuevaCantidad: Int): Result<ProductoEntity> {
        return try {
            val productoExistente = productoDao.getProductoById(id)
            if (productoExistente != null) {
                val productoActualizado = productoExistente.copy(
                    cantidadDisponible = nuevaCantidad,
                    fechaActualizacion = System.currentTimeMillis()
                )
                
                // Actualizar en Firebase
                val querySnapshot = productsCollection
                    .whereEqualTo("codigo", productoExistente.codigo)
                    .get()
                    .await()
                
                if (!querySnapshot.isEmpty) {
                    val documentId = querySnapshot.documents.first().id
                    productsCollection.document(documentId)
                        .update("cantidadDisponible", nuevaCantidad)
                        .await()
                    Log.d("ProductoRepository", "Cantidad actualizada en Firebase: ${productoExistente.codigo} - Nueva cantidad: $nuevaCantidad")
                }
                
                // Actualizar en Room
                productoDao.updateProducto(productoActualizado)
                Log.d("ProductoRepository", "Cantidad actualizada en Room: ${productoExistente.codigo} - Nueva cantidad: $nuevaCantidad")
                
                Result.success(productoActualizado)
            } else {
                Result.failure(Exception("Producto no encontrado con ID: $id"))
            }
        } catch (e: Exception) {
            Log.e("ProductoRepository", "Error al actualizar cantidad del producto", e)
            Result.failure(e)
        }
    }
    
    /**
     * Agrega stock a un producto existente (si el código ya existe)
     */
    suspend fun agregarStockProductoExistente(codigo: String, cantidadAdicional: Int): Result<ProductoEntity> {
        return try {
            val productoExistente = productoDao.getProductoByCodigo(codigo)
            if (productoExistente != null) {
                val nuevaCantidad = productoExistente.cantidadDisponible + cantidadAdicional
                val productoActualizado = productoExistente.copy(
                    cantidadDisponible = nuevaCantidad,
                    fechaActualizacion = System.currentTimeMillis()
                )
                
                // Actualizar en Firebase
                val querySnapshot = productsCollection
                    .whereEqualTo("codigo", codigo)
                    .get()
                    .await()
                
                if (!querySnapshot.isEmpty) {
                    val documentId = querySnapshot.documents.first().id
                    productsCollection.document(documentId)
                        .update("cantidadDisponible", nuevaCantidad)
                        .await()
                    Log.d("ProductoRepository", "Stock actualizado en Firebase: $codigo - Nueva cantidad: $nuevaCantidad")
                }
                
                // Actualizar en Room
                productoDao.updateProducto(productoActualizado)
                Log.d("ProductoRepository", "Stock actualizado en Room: $codigo - Nueva cantidad: $nuevaCantidad")
                
                Result.success(productoActualizado)
            } else {
                Result.failure(Exception("Producto no encontrado con código: $codigo"))
            }
        } catch (e: Exception) {
            Log.e("ProductoRepository", "Error al agregar stock", e)
            Result.failure(e)
        }
    }
    
    /**
     * Obtiene el último ID de producto desde Firebase
     */
    private suspend fun getLastProductIdFromFirebase(): String? {
        return try {
            val snapshot = productsCollection
                .orderBy("productId", Query.Direction.DESCENDING)
                .limit(1)
                .get()
                .await()
            
            snapshot.documents.firstOrNull()?.getString("productId")
        } catch (e: Exception) {
            Log.e("ProductoRepository", "Error al obtener último ID de Firebase", e)
            null
        }
    }
    
    /**
     * Verifica el estado de la base de datos Room después de operaciones
     */
    private suspend fun verifyRoomDatabaseState() {
        try {
            val allProducts = productoDao.getAllProductos().first()
            Log.d("ProductoRepository", "Estado Room - Total productos: ${allProducts.size}")
            
            allProducts.forEach { product ->
                Log.d("ProductoRepository", "Room - Producto: ${product.nombre} (${product.codigo}) - Stock: ${product.cantidadDisponible}")
            }
        } catch (e: Exception) {
            Log.e("ProductoRepository", "Error al verificar estado de Room", e)
        }
    }
}