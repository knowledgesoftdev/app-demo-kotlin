package com.brayandeveloper.tuyyojoyeria.domain.repository

import android.util.Log
import com.brayandeveloper.tuyyojoyeria.data.database.dao.VentaDao
import com.brayandeveloper.tuyyojoyeria.data.database.dao.VentaDetalleDao
import com.brayandeveloper.tuyyojoyeria.data.database.dao.ProductoDao
import com.brayandeveloper.tuyyojoyeria.data.database.dao.ClienteDao
import com.brayandeveloper.tuyyojoyeria.data.database.entities.VentaEntity
import com.brayandeveloper.tuyyojoyeria.data.database.entities.VentaDetalleEntity
import com.brayandeveloper.tuyyojoyeria.data.database.entities.ProductoEntity
import com.brayandeveloper.tuyyojoyeria.data.database.entities.ClienteEntity
import com.brayandeveloper.tuyyojoyeria.data.database.entity.toEntity
import com.brayandeveloper.tuyyojoyeria.data.database.entity.toVenta
import com.brayandeveloper.tuyyojoyeria.data.database.entity.toVentaDetalle
import com.brayandeveloper.tuyyojoyeria.data.model.Venta
import com.brayandeveloper.tuyyojoyeria.data.model.VentaDetalle
import com.brayandeveloper.tuyyojoyeria.data.model.VentaIdGenerator
import com.brayandeveloper.tuyyojoyeria.data.model.VentaDetalleIdGenerator
import com.brayandeveloper.tuyyojoyeria.domain.model.VentaCompleta
import com.brayandeveloper.tuyyojoyeria.domain.model.ProductoVenta
import com.brayandeveloper.tuyyojoyeria.domain.service.QRCodeService
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VentaRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val ventaDao: VentaDao,
    private val ventaDetalleDao: VentaDetalleDao,
    private val productoDao: ProductoDao,
    private val clienteDao: ClienteDao,
    private val qrCodeService: QRCodeService
) {
    
    private val ventasCollection = firestore.collection("ventas")
    private val ventaDetallesCollection = firestore.collection("venta_detalles")
    
    // Obtener todas las ventas
    fun getAllVentas(): Flow<List<VentaEntity>> = ventaDao.getAllVentas()
    
    fun observarVentas(): Flow<List<VentaEntity>> {
        return getAllVentas()
    }
    
    // Obtener ventas por período
    fun getVentasByPeriodo(fechaInicio: Date, fechaFin: Date): Flow<List<VentaEntity>> =
        ventaDao.getVentasByPeriodo(fechaInicio.time, fechaFin.time)
    
    // Obtener venta completa por ID
    suspend fun getVentaCompleta(ventaId: Long): VentaCompleta? {
        try {
            Log.d("VentaRepository", "Obteniendo venta completa para ID: $ventaId")
            
            val venta = ventaDao.getVentaById(ventaId)
            if (venta == null) {
                Log.e("VentaRepository", "Venta no encontrada con ID: $ventaId")
                return null
            }
            
            Log.d("VentaRepository", "Venta encontrada: ${venta.numeroVenta}")
            
            val detalles: List<VentaDetalleEntity> = ventaDetalleDao.getDetallesByVentaId(ventaId).first()
            Log.d("VentaRepository", "Detalles encontrados: ${detalles.size}")
            
            val cliente = if (venta.clienteId != null) {
                clienteDao.getClienteById(venta.clienteId!!)
            } else null
            
            val productosVenta: List<ProductoVenta> = detalles.mapNotNull { detalle: VentaDetalleEntity ->
                Log.d("VentaRepository", "Procesando detalle - ProductoId: ${detalle.productoId}, Cantidad: ${detalle.cantidad}")
                
                val producto = productoDao.getProductoById(detalle.productoId)
                if (producto != null) {
                    Log.d("VentaRepository", "Producto encontrado: ${producto.nombre}")
                    ProductoVenta(
                        producto = producto,
                        cantidad = detalle.cantidad,
                        precioUnitario = detalle.precioUnitario,
                        subtotal = detalle.subtotal
                    )
                } else {
                    Log.e("VentaRepository", "Producto no encontrado con ID: ${detalle.productoId}")
                    // Crear un producto temporal con la información del detalle
                    val productoTemporal = ProductoEntity(
                        id = detalle.productoId,
                        codigo = detalle.codigoProducto,
                        nombre = detalle.nombreProducto,
                        categoryId = "UNKNOWN",
                        cantidadDisponible = 0,
                        precioCompra = 0.0,
                        precioVenta = detalle.precioUnitario,
                        imagenPath = null,
                        qrCode = "TEMP_${detalle.productoId}"
                    )
                    ProductoVenta(
                        producto = productoTemporal,
                        cantidad = detalle.cantidad,
                        precioUnitario = detalle.precioUnitario,
                        subtotal = detalle.subtotal
                    )
                }
            }
            
            Log.d("VentaRepository", "Productos procesados: ${productosVenta.size}")
            
            return VentaCompleta(
                venta = venta,
                cliente = cliente,
                productos = productosVenta
            )
        } catch (e: Exception) {
            Log.e("VentaRepository", "Error al obtener venta completa: ${e.message}", e)
            return null
        }
    }
    
    // Buscar productos para venta
    suspend fun buscarProductosParaVenta(query: String): List<ProductoEntity> {
        return try {
            when {
                // Si es un código QR
                qrCodeService.isValidTuYYoJoyeriaQR(query) -> {
                    val codigoProducto = qrCodeService.extractProductCodeFromQR(query)
                    val producto = productoDao.getProductoByCodigo(codigoProducto ?: "")
                    if (producto != null && producto.cantidadDisponible > 0) listOf(producto) else emptyList()
                }
                // Si es un código de producto
                query.matches(Regex("^(PU|CO|AR|DU|TR)\\d{4}$")) -> {
                    val producto = productoDao.getProductoByCodigo(query)
                    if (producto != null && producto.cantidadDisponible > 0) listOf(producto) else emptyList()
                }
                // Búsqueda por nombre
                else -> {
                    // Usar firstOrNull() para evitar crashes si el Flow está vacío
                    productoDao.searchProductosDisponibles("%$query%").first()
                }
            }
        } catch (e: Exception) {
            Log.e("VentaRepository", "Error al buscar productos: ${e.message}", e)
            emptyList()
        }
    }
    
    // Crear nueva venta
    suspend fun crearVenta(
        clienteId: String? = null,
        productos: List<ProductoVenta>,
        esCredito: Boolean = false,
        descuento: Double = 0.0,
        observaciones: String = ""
    ): Result<Long> {
        return try {
            Log.d("VentaRepository", "Creando venta con clienteId: $clienteId")
            Log.d("VentaRepository", "Es crédito: $esCredito")
            Log.d("VentaRepository", "Productos: ${productos.size}")
            
            // Validar stock disponible
            for (productoVenta in productos) {
                val producto = productoDao.getProductoById(productoVenta.producto.id)
                if (producto == null || producto.cantidadDisponible < productoVenta.cantidad) {
                    Log.e("VentaRepository", "Stock insuficiente para ${productoVenta.producto.nombre}")
                    return Result.failure(
                        Exception("Stock insuficiente para ${productoVenta.producto.nombre}")
                    )
                }
            }
            
            // Calcular totales
            val subtotal = productos.sumOf { it.subtotal }
            val total = subtotal - descuento
            
            // Generar ID único para Firebase
            val ultimoVentaId = ventaDao.getUltimoVentaId()
            val ventaFirebaseId = VentaIdGenerator.generateNextVentaId(ultimoVentaId)
            
            // Obtener el cliente seleccionado por clienteId (String)
            val cliente = if (clienteId != null) {
                clienteDao.getClienteByClienteId(clienteId)
            } else null
            
            val clienteFirebaseId = cliente?.clienteId // Este es el código como CL0001
            val clienteNumericoId = cliente?.id // ID numérico para la base de datos
            
            Log.d("VentaRepository", "Cliente seleccionado - clienteId: $clienteId, ID numérico: $clienteNumericoId, clienteFirebaseId: $clienteFirebaseId")
            
            // Crear la venta
            val venta = VentaEntity(
                ventaId = ventaFirebaseId,
                clienteId = clienteNumericoId,
                clienteFirebaseId = clienteFirebaseId,
                numeroVenta = "V${System.currentTimeMillis()}",
                totalVenta = total,
                subtotal = subtotal,
                montoPagado = if (esCredito) 0.0 else total,
                saldoPendiente = if (esCredito) total else 0.0,
                estado = if (esCredito) "PENDIENTE" else "COMPLETADA",
                fechaVenta = System.currentTimeMillis(),
                fechaVencimiento = if (esCredito) System.currentTimeMillis() + (30L * 24 * 60 * 60 * 1000) else null,
                metodoPago = if (esCredito) "CREDITO" else "EFECTIVO",
                observaciones = observaciones ?: ""
            )
            
            val ventaId = ventaDao.insertVenta(venta)
            Log.d("VentaRepository", "Venta insertada con ID: $ventaId")
            
            // Crear los detalles de venta
            productos.forEach { productoVenta ->
                val ultimoDetalleId = ventaDetalleDao.getUltimoDetalleId()
                val detalleFirebaseId = VentaDetalleIdGenerator.generateNextDetalleId(ultimoDetalleId)
                
                Log.d("VentaRepository", "Creando detalle - Producto ID numérico: ${productoVenta.producto.id}, productId: ${productoVenta.producto.productId}")
                Log.d("VentaRepository", "productFirebaseId que se guardará: ${productoVenta.producto.productId}")
                Log.d("VentaRepository", "detalleId generado: $detalleFirebaseId")
                
                val detalle = VentaDetalleEntity(
                    detalleId = detalleFirebaseId,
                    ventaId = ventaId,
                    ventaFirebaseId = ventaFirebaseId,
                    productoId = productoVenta.producto.id, // ID numérico para relación en Room
                    productFirebaseId = productoVenta.producto.productId, // Código PR0001 para Firebase
                    codigoProducto = productoVenta.producto.codigo,
                    nombreProducto = productoVenta.producto.nombre,
                    cantidad = productoVenta.cantidad,
                    precioUnitario = productoVenta.precioUnitario,
                    subtotal = productoVenta.subtotal
                )
                ventaDetalleDao.insertDetalle(detalle)
                
                // Descontar del inventario
                val productoActual = productoDao.getProductoById(productoVenta.producto.id)!!
                val nuevoStock = productoActual.cantidadDisponible - productoVenta.cantidad
                productoDao.updateProducto(
                    productoActual.copy(
                        cantidadDisponible = nuevoStock,
                        fechaActualizacion = System.currentTimeMillis()
                    )
                )
            }
            
            // Actualizar totales del cliente si es venta a crédito
            if (esCredito && clienteNumericoId != null) {
                val clienteParaActualizar = clienteDao.getClienteById(clienteNumericoId)!!
                Log.d("VentaRepository", "Actualizando deuda del cliente: ${clienteParaActualizar.nombres} ${clienteParaActualizar.apellidos}")
                clienteDao.updateCliente(
                    clienteParaActualizar.copy(
                        totalDeuda = clienteParaActualizar.totalDeuda + total,
                        fechaUltimaCompra = System.currentTimeMillis()
                    )
                )
            }
            
            // Sincronizar automáticamente con Firebase
            try {
                val ventaCreada = ventaDao.getVentaById(ventaId)!!
                syncVentaToFirebase(ventaCreada)
                
                // Sincronizar detalles
                val detalles = ventaDetalleDao.getDetallesByVentaId(ventaId).first()
                detalles.forEach { detalle ->
                    syncVentaDetalleToFirebase(detalle)
                }
                
                Log.d("VentaRepository", "Venta $ventaFirebaseId sincronizada automáticamente con Firebase")
            } catch (e: Exception) {
                Log.w("VentaRepository", "Error al sincronizar venta con Firebase: ${e.message}")
                // No fallar la venta por problemas de sincronización
            }
            
            Log.d("VentaRepository", "Venta creada exitosamente con ID: $ventaId")
            Result.success(ventaId)
            
        } catch (e: Exception) {
            Log.e("VentaRepository", "Error al crear venta: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    // Cancelar venta (devolver stock)
    suspend fun cancelarVenta(ventaId: Long): Result<Unit> {
        return try {
            val venta = ventaDao.getVentaById(ventaId)
                ?: return Result.failure(Exception("Venta no encontrada"))
            
            val detalles = ventaDetalleDao.getDetallesByVentaId(ventaId).first()
            
            // Devolver stock
            detalles.forEach { detalle ->
                val producto = productoDao.getProductoById(detalle.productoId)!!
                val nuevoStock = producto.cantidadDisponible + detalle.cantidad
                productoDao.updateProducto(
                    producto.copy(
                        cantidadDisponible = nuevoStock,
                        fechaActualizacion = System.currentTimeMillis()
                    )
                )
            }
            
            // Actualizar totales del cliente si era venta a crédito
            if (venta.estado == "PENDIENTE" && venta.clienteId != null) {
                val cliente = clienteDao.getClienteById(venta.clienteId!!)!!
                clienteDao.updateCliente(
                    cliente.copy(
                        totalDeuda = cliente.totalDeuda - venta.saldoPendiente
                    )
                )
            }
            
            // Eliminar detalles y venta
            ventaDetalleDao.deleteDetallesPorVenta(ventaId)
            ventaDao.deleteVenta(venta)
            
            Result.success(Unit)
            
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Obtener estadísticas de ventas
    suspend fun getEstadisticasVentas(fechaInicio: Date, fechaFin: Date): VentasEstadisticas {
        val totalVentas = ventaDao.getTotalVentasPeriodo(fechaInicio.time, fechaFin.time) ?: 0.0
        val cantidadVentas = ventaDao.getCantidadVentasByPeriodo(fechaInicio.time, fechaFin.time)
        val ventasCredito = ventaDao.getTotalVentasCreditoByPeriodo(fechaInicio.time, fechaFin.time) ?: 0.0
        val ventasContado = totalVentas - ventasCredito
        
        return VentasEstadisticas(
            totalVentas = totalVentas,
            cantidadVentas = cantidadVentas,
            ventasContado = ventasContado,
            ventasCredito = ventasCredito,
            promedioVenta = if (cantidadVentas > 0) totalVentas / cantidadVentas else 0.0
        )
    }
    
    // Obtener productos más vendidos
    suspend fun getProductosMasVendidos(limite: Int = 10): List<ProductoVentaEstadistica> {
        val stats = ventaDetalleDao.getProductosMasVendidosHistorico(limite)
        return stats.map { stat ->
            ProductoVentaEstadistica(
                productoId = 0L, // No disponible en ProductoVendidoStats
                nombre = stat.nombreProducto,
                codigo = stat.codigoProducto,
                cantidadVendida = stat.totalVendido,
                totalVentas = stat.totalIngresos
            )
        }
    }
    
    // Obtener ventas recientes
    suspend fun obtenerVentasRecientes(limite: Int = 20): List<VentaEntity> {
        return ventaDao.getVentasRecientes(limite)
    }
    
    suspend fun getVentasPorTipo(metodoPago: String): List<VentaEntity> {
        return ventaDao.getVentasPorTipo(metodoPago)
    }
    
    // ==================== MÉTODOS DE SINCRONIZACIÓN FIREBASE ====================
    
    /**
     * Sincroniza ventas desde Firebase a Room (cache local)
     * Usa sincronización incremental para preservar IDs locales existentes
     */
    suspend fun syncVentasFromFirebase() {
        try {
            Log.d("VentaRepository", "Iniciando sincronización incremental de ventas desde Firebase...")
            
            val snapshot = ventasCollection
                .whereEqualTo("isActive", true)
                .get()
                .await()
            
            val ventas = snapshot.documents.mapNotNull { doc ->
                doc.toObject(Venta::class.java)?.copy(id = doc.id)
            }
            
            Log.d("VentaRepository", "Ventas obtenidas de Firebase: ${ventas.size}")
            
            // Sincronización incremental: actualizar o insertar según sea necesario
            ventas.forEach { venta ->
                // Verificar si la venta ya existe localmente
                val ventaExistente = ventaDao.getVentaByVentaId(venta.ventaId)
                
                if (ventaExistente != null) {
                    // Actualizar venta existente preservando el ID local
                    val entityActualizada = venta.toEntity().copy(
                        id = ventaExistente.id // Preservar ID local existente
                    )
                    ventaDao.insertOrUpdateVenta(entityActualizada)
                    Log.d("VentaRepository", "Venta actualizada en Room: ${venta.ventaId} (ID local: ${ventaExistente.id})")
                } else {
                    // Insertar nueva venta
                    val entity = venta.toEntity()
                    val nuevoId = ventaDao.insertOrUpdateVenta(entity)
                    Log.d("VentaRepository", "Nueva venta insertada en Room: ${venta.ventaId} (ID local: $nuevoId)")
                }
            }
            
            Log.d("VentaRepository", "Sincronización incremental de ventas completada: ${ventas.size} ventas")
            
        } catch (e: Exception) {
            Log.e("VentaRepository", "Error en sincronización de ventas desde Firebase", e)
        }
    }
    
    /**
     * Sincroniza detalles de ventas desde Firebase a Room
     * Usa sincronización incremental para preservar IDs locales existentes
     */
    suspend fun syncVentaDetallesFromFirebase() {
        try {
            Log.d("VentaRepository", "Iniciando sincronización incremental de detalles desde Firebase...")
            
            val snapshot = ventaDetallesCollection
                .whereEqualTo("isActive", true)
                .get()
                .await()
            
            val detalles = snapshot.documents.mapNotNull { doc ->
                doc.toObject(VentaDetalle::class.java)?.copy(id = doc.id)
            }
            
            Log.d("VentaRepository", "Detalles obtenidos de Firebase: ${detalles.size}")
            
            // Sincronización incremental de detalles
            var detallesSincronizados = 0
            var detallesOmitidos = 0
            
            detalles.forEach { detalle ->
                // Buscar el ventaId numérico correspondiente al ventaFirebaseId
                val ventaLocal = ventaDao.getVentaByVentaId(detalle.ventaId)
                if (ventaLocal != null) {
                    // Buscar el producto local por su código Firebase
                    val productoLocal = if (detalle.productFirebaseId != null) {
                        productoDao.getProductoByProductId(detalle.productFirebaseId!!)
                    } else {
                        productoDao.getProductoByCodigo(detalle.productoCodigo)
                    }
                    
                    val productoIdLocal = productoLocal?.id ?: detalle.productoId
                    
                    // Verificar si el detalle ya existe
                    val detalleExistente = ventaDetalleDao.getDetalleByDetalleId(detalle.detalleId)
                    
                    val entity = detalle.toEntity().copy(
                        id = detalleExistente?.id ?: 0, // Preservar ID local si existe
                        ventaId = ventaLocal.id,
                        productoId = productoIdLocal
                    )
                    
                    ventaDetalleDao.insertOrUpdateDetalle(entity)
                    detallesSincronizados++
                    
                    if (detalleExistente != null) {
                        Log.d("VentaRepository", "Detalle actualizado en Room: ${detalle.detalleId} (ID local: ${detalleExistente.id})")
                    } else {
                        Log.d("VentaRepository", "Nuevo detalle insertado: ${detalle.detalleId} para venta ID ${ventaLocal.id}")
                    }
                } else {
                    detallesOmitidos++
                    Log.w("VentaRepository", "Detalle omitido - No se encontró venta local para ventaFirebaseId: ${detalle.ventaId}")
                }
            }
            
            Log.d("VentaRepository", "Sincronización incremental de detalles completada: $detallesSincronizados sincronizados, $detallesOmitidos omitidos")
            
        } catch (e: Exception) {
            Log.e("VentaRepository", "Error en sincronización de detalles desde Firebase", e)
        }
    }
    
    /**
     * Sincroniza una venta específica a Firebase
     */
    suspend fun syncVentaToFirebase(venta: VentaEntity): Result<Unit> {
        return try {
            val ventaFirebase = venta.toVenta()
            
            // Buscar si ya existe en Firebase por ventaId
            val existingQuery = ventasCollection
                .whereEqualTo("ventaId", venta.ventaId)
                .get()
                .await()
            
            if (existingQuery.documents.isNotEmpty()) {
                // Actualizar documento existente
                val docId = existingQuery.documents.first().id
                ventasCollection.document(docId).set(ventaFirebase).await()
                Log.d("VentaRepository", "Venta ${venta.ventaId} actualizada en Firebase")
            } else {
                // Crear nuevo documento
                ventasCollection.add(ventaFirebase).await()
                Log.d("VentaRepository", "Venta ${venta.ventaId} creada en Firebase")
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("VentaRepository", "Error al sincronizar venta a Firebase: ${e.message}")
            Result.failure(e)
        }
    }
    
    /**
     * Sincroniza un detalle de venta específico a Firebase
     */
    suspend fun syncVentaDetalleToFirebase(detalle: VentaDetalleEntity): Result<Unit> {
        return try {
            val detalleFirebase = detalle.toVentaDetalle()
            
            // Buscar si ya existe en Firebase por detalleId
            val existingQuery = ventaDetallesCollection
                .whereEqualTo("detalleId", detalle.detalleId)
                .get()
                .await()
            
            if (existingQuery.documents.isNotEmpty()) {
                // Actualizar documento existente
                val docId = existingQuery.documents.first().id
                ventaDetallesCollection.document(docId).set(detalleFirebase).await()
                Log.d("VentaRepository", "Detalle ${detalle.detalleId} actualizado en Firebase")
            } else {
                // Crear nuevo documento
                ventaDetallesCollection.add(detalleFirebase).await()
                Log.d("VentaRepository", "Detalle ${detalle.detalleId} creado en Firebase")
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("VentaRepository", "Error al sincronizar detalle a Firebase: ${e.message}")
            Result.failure(e)
        }
    }
    
    /**
     * Obtiene el último ID de venta desde Firebase
     */
    private suspend fun getLastVentaIdFromFirebase(): String? {
        return try {
            val snapshot = ventasCollection
                .orderBy("ventaId", Query.Direction.DESCENDING)
                .limit(1)
                .get()
                .await()
            
            snapshot.documents.firstOrNull()?.getString("ventaId")
        } catch (e: Exception) {
            Log.e("VentaRepository", "Error al obtener último ID de venta de Firebase", e)
            null
        }
    }
    
    /**
     * Obtiene el último ID de detalle desde Firebase
     */
    private suspend fun getLastDetalleIdFromFirebase(): String? {
        return try {
            val snapshot = ventaDetallesCollection
                .orderBy("detalleId", Query.Direction.DESCENDING)
                .limit(1)
                .get()
                .await()
            
            snapshot.documents.firstOrNull()?.getString("detalleId")
        } catch (e: Exception) {
            Log.e("VentaRepository", "Error al obtener último ID de detalle de Firebase", e)
            null
        }
    }
}

// Data classes para estadísticas
data class VentasEstadisticas(
    val totalVentas: Double,
    val cantidadVentas: Int,
    val ventasContado: Double,
    val ventasCredito: Double,
    val promedioVenta: Double
)

data class ProductoVentaEstadistica(
    val productoId: Long,
    val nombre: String,
    val codigo: String,
    val cantidadVendida: Int,
    val totalVentas: Double
)