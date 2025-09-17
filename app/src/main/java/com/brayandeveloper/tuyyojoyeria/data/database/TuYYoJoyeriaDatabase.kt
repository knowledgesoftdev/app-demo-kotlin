package com.brayandeveloper.tuyyojoyeria.data.database

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import android.content.Context
import com.brayandeveloper.tuyyojoyeria.data.database.entities.*
import com.brayandeveloper.tuyyojoyeria.data.database.dao.*
import com.brayandeveloper.tuyyojoyeria.data.database.entity.CategoryEntity

@Database(
    entities = [
        ProductoEntity::class,
        ClienteEntity::class,
        VentaEntity::class,
        VentaDetalleEntity::class,
        AbonoEntity::class,
        CategoryEntity::class,
        EmpresaEntity::class
    ],
    version = 9,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class TuYYoJoyeriaDatabase : RoomDatabase() {
    
    abstract fun productoDao(): ProductoDao
    abstract fun clienteDao(): ClienteDao
    abstract fun ventaDao(): VentaDao
    abstract fun ventaDetalleDao(): VentaDetalleDao
    abstract fun abonoDao(): AbonoDao
    abstract fun categoryDao(): CategoryDao
    abstract fun empresaDao(): EmpresaDao
    
    companion object {
        @Volatile
        private var INSTANCE: TuYYoJoyeriaDatabase? = null
        
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Esta migración ya no se usa, pero se mantiene para compatibilidad
            }
        }
        
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Primero crear la tabla categories
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS categories (
                        id TEXT NOT NULL,
                        categoryId TEXT NOT NULL,
                        name TEXT NOT NULL,
                        description TEXT NOT NULL,
                        isActive INTEGER NOT NULL,
                        createdAt INTEGER,
                        updatedAt INTEGER,
                        lastSyncedAt INTEGER NOT NULL,
                        PRIMARY KEY(id)
                    )
                """)
                
                // Crear índice único para categoryId
                database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_categories_categoryId ON categories(categoryId)")
                
                // Insertar categorías por defecto que coincidan con ProductCategory enum
                database.execSQL("""
                    INSERT OR IGNORE INTO categories (id, categoryId, name, description, isActive, lastSyncedAt)
                    VALUES 
                    ('cat_pulseras', 'PU', 'Pulsera', 'Pulseras y brazaletes', 1, ${System.currentTimeMillis()}),
                    ('cat_collares', 'CO', 'Collar', 'Collares y cadenas', 1, ${System.currentTimeMillis()}),
                    ('cat_aretes', 'AR', 'Arete', 'Aretes y pendientes', 1, ${System.currentTimeMillis()}),
                    ('cat_duos', 'DU', 'Dúo', 'Conjuntos de dos piezas', 1, ${System.currentTimeMillis()}),
                    ('cat_trios', 'TR', 'Trío', 'Conjuntos de tres piezas', 1, ${System.currentTimeMillis()})
                """)
                
                // Crear tabla temporal con la nueva estructura
                database.execSQL("""
                    CREATE TABLE productos_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        codigo TEXT NOT NULL,
                        nombre TEXT NOT NULL,
                        categoryId TEXT NOT NULL,
                        cantidadDisponible INTEGER NOT NULL,
                        precioCompra REAL NOT NULL,
                        precioVenta REAL NOT NULL,
                        imagenPath TEXT,
                        qrCode TEXT NOT NULL,
                        fechaCreacion INTEGER NOT NULL,
                        fechaActualizacion INTEGER NOT NULL,
                        FOREIGN KEY(categoryId) REFERENCES categories(categoryId) ON DELETE RESTRICT
                    )
                """)
                
                // Crear índices
                database.execSQL("CREATE UNIQUE INDEX index_productos_new_codigo ON productos_new(codigo)")
                database.execSQL("CREATE INDEX index_productos_new_categoryId ON productos_new(categoryId)")
                
                // Migrar datos existentes (mapear categoria string a categoryId)
                database.execSQL("""
                    INSERT INTO productos_new (id, codigo, nombre, categoryId, cantidadDisponible, precioCompra, precioVenta, imagenPath, qrCode, fechaCreacion, fechaActualizacion)
                    SELECT id, codigo, nombre, 
                           CASE 
                               WHEN categoria LIKE '%pulsera%' OR categoria LIKE '%Pulsera%' THEN 'PU'
                               WHEN categoria LIKE '%collar%' OR categoria LIKE '%Collar%' THEN 'CO'
                               WHEN categoria LIKE '%arete%' OR categoria LIKE '%Arete%' THEN 'AR'
                               WHEN categoria LIKE '%duo%' OR categoria LIKE '%Dúo%' OR categoria LIKE '%Duo%' THEN 'DU'
                               WHEN categoria LIKE '%trio%' OR categoria LIKE '%Trío%' OR categoria LIKE '%Trio%' THEN 'TR'
                               ELSE 'PU'
                           END as categoryId,
                           cantidadDisponible, precioCompra, precioVenta, imagenPath, qrCode, fechaCreacion, fechaActualizacion
                    FROM productos
                """)
                
                // Eliminar tabla antigua y renombrar la nueva
                database.execSQL("DROP TABLE productos")
                database.execSQL("ALTER TABLE productos_new RENAME TO productos")
            }
        }
        
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Agregar el campo productId a la tabla productos
                database.execSQL("ALTER TABLE productos ADD COLUMN productId TEXT")
                
                // Crear índice único para productId
                database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_productos_productId ON productos(productId)")
            }
        }
        
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Los campos ya existen, solo crear índices únicos para los IDs de Firebase
                database.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_ventas_ventaId ON ventas(ventaId)"
                )
                database.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_venta_detalles_detalleId ON venta_detalles(detalleId)"
                )
            }
        }
        
        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Agregar el campo productFirebaseId a la tabla venta_detalles
                database.execSQL("ALTER TABLE venta_detalles ADD COLUMN productFirebaseId TEXT")
            }
        }
        
        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Crear tabla empresa
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS empresa (
                        id INTEGER PRIMARY KEY NOT NULL,
                        nombre TEXT NOT NULL,
                        direccion TEXT NOT NULL,
                        telefono TEXT NOT NULL,
                        email TEXT NOT NULL,
                        ruc TEXT,
                        logoPath TEXT,
                        fechaCreacion INTEGER NOT NULL,
                        fechaActualizacion INTEGER NOT NULL
                    )
                """)
                
                // Insertar datos por defecto
                database.execSQL("""
                    INSERT OR IGNORE INTO empresa (id, nombre, direccion, telefono, email, ruc, logoPath, fechaCreacion, fechaActualizacion)
                    VALUES (1, 'TuYYo Joyería', '', '', '', NULL, NULL, ${System.currentTimeMillis()}, ${System.currentTimeMillis()})
                """)
            }
        }
        
        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Limpiar registros duplicados manteniendo solo el registro con id=1
                database.execSQL("""
                    DELETE FROM empresa WHERE id != 1
                """)
                
                // Si no existe el registro con id=1, crear uno por defecto
                database.execSQL("""
                    INSERT OR IGNORE INTO empresa (id, nombre, direccion, telefono, email, ruc, logoPath, fechaCreacion, fechaActualizacion)
                    VALUES (1, 'TuYYo Joyería', '', '', '', NULL, NULL, ${System.currentTimeMillis()}, ${System.currentTimeMillis()})
                """)
            }
        }
        
        fun getDatabase(context: Context): TuYYoJoyeriaDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    TuYYoJoyeriaDatabase::class.java,
                    "tuyyojoyeria_database"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}