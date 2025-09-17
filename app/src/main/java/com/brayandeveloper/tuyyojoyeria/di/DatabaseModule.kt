package com.brayandeveloper.tuyyojoyeria.di

import android.content.Context
import androidx.room.Room
import androidx.work.WorkManager
import com.brayandeveloper.tuyyojoyeria.data.database.TuYYoJoyeriaDatabase
import com.brayandeveloper.tuyyojoyeria.data.database.dao.*
import com.brayandeveloper.tuyyojoyeria.data.database.dao.CategoryDao
import com.brayandeveloper.tuyyojoyeria.data.database.dao.EmpresaDao
import com.brayandeveloper.tuyyojoyeria.domain.service.NotificationService
import com.brayandeveloper.tuyyojoyeria.domain.worker.NotificationWorkManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): TuYYoJoyeriaDatabase {
        return TuYYoJoyeriaDatabase.getDatabase(context)
    }
    
    @Provides
    fun provideProductoDao(database: TuYYoJoyeriaDatabase): ProductoDao {
        return database.productoDao()
    }
    
    @Provides
    fun provideClienteDao(database: TuYYoJoyeriaDatabase): ClienteDao {
        return database.clienteDao()
    }
    
    @Provides
    fun provideVentaDao(database: TuYYoJoyeriaDatabase): VentaDao {
        return database.ventaDao()
    }
    
    @Provides
    fun provideVentaDetalleDao(database: TuYYoJoyeriaDatabase): VentaDetalleDao {
        return database.ventaDetalleDao()
    }
    
    @Provides
    fun provideAbonoDao(database: TuYYoJoyeriaDatabase): AbonoDao {
        return database.abonoDao()
    }
    
    @Provides
    fun provideCategoryDao(database: TuYYoJoyeriaDatabase): CategoryDao {
        return database.categoryDao()
    }
    
    @Provides
    fun provideEmpresaDao(database: TuYYoJoyeriaDatabase): EmpresaDao {
        return database.empresaDao()
    }
    
    @Provides
    @Singleton
    fun provideNotificationService(@ApplicationContext context: Context): NotificationService {
        return NotificationService(context)
    }
    
    @Provides
    @Singleton
    fun provideWorkManager(@ApplicationContext context: Context): WorkManager {
        return WorkManager.getInstance(context)
    }
    
    @Provides
    @Singleton
    fun provideNotificationWorkManager(
        workManager: WorkManager
    ): NotificationWorkManager {
        return NotificationWorkManager(workManager)
    }
}