package com.brayandeveloper.tuyyojoyeria.di

import com.brayandeveloper.tuyyojoyeria.data.repository.CategoryRepository
import com.brayandeveloper.tuyyojoyeria.data.database.dao.CategoryDao
import com.brayandeveloper.tuyyojoyeria.data.database.dao.ProductoDao
import com.brayandeveloper.tuyyojoyeria.data.database.dao.VentaDao
import com.brayandeveloper.tuyyojoyeria.data.database.dao.VentaDetalleDao
import com.brayandeveloper.tuyyojoyeria.data.database.dao.ClienteDao
import com.brayandeveloper.tuyyojoyeria.domain.repository.ProductoRepository
import com.brayandeveloper.tuyyojoyeria.domain.repository.VentaRepository
import com.brayandeveloper.tuyyojoyeria.domain.service.ProductCodeService
import com.brayandeveloper.tuyyojoyeria.domain.service.QRCodeService
import com.google.firebase.firestore.FirebaseFirestore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object FirebaseModule {
    
    @Provides
    @Singleton
    fun provideFirebaseFirestore(): FirebaseFirestore {
        return FirebaseFirestore.getInstance()
    }
    
    @Provides
    @Singleton
    fun provideCategoryRepository(
        firestore: FirebaseFirestore,
        categoryDao: CategoryDao
    ): CategoryRepository {
        return CategoryRepository(firestore, categoryDao)
    }
    
    @Provides
    @Singleton
    fun provideProductoRepository(
        firestore: FirebaseFirestore,
        productoDao: ProductoDao,
        productCodeService: ProductCodeService,
        qrCodeService: QRCodeService,
        categoryRepository: CategoryRepository
    ): ProductoRepository {
        return ProductoRepository(firestore, productoDao, productCodeService, qrCodeService, categoryRepository)
    }
    
    @Provides
    @Singleton
    fun provideVentaRepository(
        firestore: FirebaseFirestore,
        ventaDao: VentaDao,
        ventaDetalleDao: VentaDetalleDao,
        productoDao: ProductoDao,
        clienteDao: ClienteDao,
        qrCodeService: QRCodeService
    ): VentaRepository {
        return VentaRepository(firestore, ventaDao, ventaDetalleDao, productoDao, clienteDao, qrCodeService)
    }
}