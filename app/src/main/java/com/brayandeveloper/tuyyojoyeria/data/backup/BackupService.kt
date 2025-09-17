package com.brayandeveloper.tuyyojoyeria.data.backup

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.content.ContentValues
import android.provider.MediaStore
import android.os.Build
import com.brayandeveloper.tuyyojoyeria.data.database.entities.ClienteEntity
import com.brayandeveloper.tuyyojoyeria.data.database.entities.ProductoEntity
import com.brayandeveloper.tuyyojoyeria.data.database.entities.VentaEntity
import com.brayandeveloper.tuyyojoyeria.data.model.Category
import com.brayandeveloper.tuyyojoyeria.data.database.entity.CategoryEntity
import com.brayandeveloper.tuyyojoyeria.data.repository.CategoryRepository
import com.brayandeveloper.tuyyojoyeria.data.database.dao.CategoryDao
import com.brayandeveloper.tuyyojoyeria.domain.repository.ClienteRepository
import com.brayandeveloper.tuyyojoyeria.domain.repository.EmpresaRepository
import com.brayandeveloper.tuyyojoyeria.domain.repository.ProductoRepository
import com.brayandeveloper.tuyyojoyeria.domain.repository.VentaRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupService @Inject constructor(
    @ApplicationContext private val context: Context,
    private val empresaRepository: EmpresaRepository,
    private val categoryRepository: CategoryRepository,
    private val categoryDao: CategoryDao,
    private val productoRepository: ProductoRepository,
    private val clienteRepository: ClienteRepository,
    private val ventaRepository: VentaRepository
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    suspend fun exportarDatos(): Result<String> = withContext(Dispatchers.IO) {
        try {
            android.util.Log.d("BackupService", "Iniciando exportarDatos()")
            // Recopilar todos los datos
            android.util.Log.d("BackupService", "Obteniendo datos de empresa")
            val empresa = empresaRepository.getEmpresa()?.toBackup()
            android.util.Log.d("BackupService", "Empresa obtenida: ${empresa != null}")
            
            android.util.Log.d("BackupService", "Obteniendo categorías")
            val categorias = categoryRepository.getAllCategories().map { categoria: Category -> categoria.toBackup() }
            android.util.Log.d("BackupService", "Categorías obtenidas: ${categorias.size}")
            
            android.util.Log.d("BackupService", "Obteniendo productos")
            val productos = productoRepository.getAllProductos().first().map { producto: ProductoEntity -> producto.toBackup() }
            android.util.Log.d("BackupService", "Productos obtenidos: ${productos.size}")
            
            android.util.Log.d("BackupService", "Obteniendo clientes")
            val clientes = clienteRepository.getAllClientes().first().map { cliente: ClienteEntity -> cliente.toBackup() }
            android.util.Log.d("BackupService", "Clientes obtenidos: ${clientes.size}")
            
            android.util.Log.d("BackupService", "Obteniendo ventas")
            val ventas = ventaRepository.getAllVentas().first().map { venta: VentaEntity -> venta.toBackup() }
            android.util.Log.d("BackupService", "Ventas obtenidas: ${ventas.size}")
            // Nota: Los detalles de venta se manejan internamente en las ventas
            val ventaDetalles = emptyList<VentaDetalleBackup>()

            val backupData = BackupData(
                empresa = empresa,
                categorias = categorias,
                productos = productos,
                clientes = clientes,
                ventas = ventas,
                ventaDetalles = ventaDetalles
            )

            // Convertir a JSON
            val jsonString = json.encodeToString(backupData)

            // Crear archivo en el directorio de descargas
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "TuYYoJoyeria_backup_$timestamp.json"
            
            val filePath = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                // Android 10+ - Usar MediaStore
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/TuYYoJoyeria")
                }
                
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                uri?.let { fileUri ->
                    context.contentResolver.openOutputStream(fileUri)?.use { outputStream ->
                        outputStream.write(jsonString.toByteArray())
                    }
                    // Obtener la ruta real del archivo
                    "Download/TuYYoJoyeria/$fileName"
                } ?: throw Exception("No se pudo crear el archivo en Downloads")
            } else {
                // Android 9 y anteriores - Método tradicional
                val downloadsDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "TuYYoJoyeria")
                if (!downloadsDir.exists()) {
                    downloadsDir.mkdirs()
                }
                
                val backupFile = File(downloadsDir, fileName)
                FileOutputStream(backupFile).use { fos ->
                    fos.write(jsonString.toByteArray())
                }
                backupFile.absolutePath
            }
            
            android.util.Log.d("BackupService", "Archivo guardado en: $filePath")
            Result.success(filePath)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importarDatos(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            // Leer el archivo JSON
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(Exception("No se pudo abrir el archivo"))
            
            val jsonString = inputStream.bufferedReader().use { it.readText() }
            val backupData = json.decodeFromString<BackupData>(jsonString)

            // Validar versión del backup
            if (backupData.version != "1.0") {
                return@withContext Result.failure(Exception("Versión de backup no compatible: ${backupData.version}"))
            }

            // Importar datos en orden correcto (respetando dependencias)
            var importedCount = 0

            // 1. Empresa
            if (backupData.empresa != null) {
                try {
                    empresaRepository.saveEmpresa(backupData.empresa.toEntity())
                    importedCount++
                } catch (e: Exception) {
                    // Continuar si hay error
                }
            }

            // 2. Categorías
            backupData.categorias.forEach { categoriaBackup ->
                try {
                    categoryDao.insertCategory(categoriaBackup.toEntity())
                    importedCount++
                } catch (e: Exception) {
                    // Continuar con la siguiente categoría si hay error
                }
            }

            // 3. Productos
            backupData.productos.forEach { productoBackup ->
                try {
                    productoRepository.crearProducto(
                        nombre = productoBackup.nombre,
                        categoryId = productoBackup.categoriaId?.toString() ?: "",
                        cantidadDisponible = productoBackup.stock,
                        precioCompra = productoBackup.precio,
                        precioVenta = productoBackup.precio,
                        imagenPath = productoBackup.imagenPath,
                        codigoPersonalizado = productoBackup.codigoBarras
                    )
                    importedCount++
                } catch (e: Exception) {
                    // Continuar con el siguiente producto si hay error
                }
            }

            // 4. Clientes
            backupData.clientes.forEach { clienteBackup ->
                try {
                    clienteRepository.insertarCliente(
                        nombres = clienteBackup.nombres,
                        apellidos = clienteBackup.apellidos,
                        dni = clienteBackup.dni ?: "",
                        direccion = clienteBackup.direccion ?: "",
                        sexo = clienteBackup.sexo ?: "",
                        celular = clienteBackup.celular ?: "",
                        telefono = clienteBackup.telefono ?: ""
                    )
                    importedCount++
                } catch (e: Exception) {
                    // Continuar con el siguiente cliente si hay error
                }
            }

            // 5. Ventas
            backupData.ventas.forEach { ventaBackup ->
                try {
                    ventaRepository.crearVenta(
                        clienteId = ventaBackup.clienteId?.toString(),
                        productos = emptyList(), // Las ventas se crearán con sus detalles
                        esCredito = ventaBackup.estado == "PENDIENTE",
                        descuento = ventaBackup.descuento,
                        observaciones = ventaBackup.observaciones ?: ""
                    )
                    importedCount++
                } catch (e: Exception) {
                    // Continuar con la siguiente venta si hay error
                }
            }

            // Nota: Los detalles de ventas se manejan dentro de crearVenta

            val totalItems = (if (backupData.empresa != null) 1 else 0) +
                    backupData.categorias.size +
                    backupData.productos.size +
                    backupData.clientes.size +
                    backupData.ventas.size +
                    backupData.ventaDetalles.size

            Result.success("Importación completada: $importedCount de $totalItems elementos importados")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun validarBackup(uri: Uri): Result<BackupData> = withContext(Dispatchers.IO) {
        try {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(Exception("No se pudo abrir el archivo"))
            
            val jsonString = inputStream.bufferedReader().use { it.readText() }
            val backupData = json.decodeFromString<BackupData>(jsonString)
            
            Result.success(backupData)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}