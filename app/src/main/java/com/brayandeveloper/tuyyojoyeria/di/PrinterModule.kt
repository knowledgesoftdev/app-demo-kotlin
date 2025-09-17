package com.brayandeveloper.tuyyojoyeria.di

import android.content.Context
import com.brayandeveloper.tuyyojoyeria.data.service.PrinterBluetoothService
import com.brayandeveloper.tuyyojoyeria.data.service.PrinterWiFiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object PrinterModule {
    
    @Provides
    @Singleton
    fun providePrinterBluetoothService(
        @ApplicationContext context: Context
    ): PrinterBluetoothService {
        return PrinterBluetoothService(context)
    }
    
    @Provides
    @Singleton
    fun providePrinterWiFiService(
        @ApplicationContext context: Context
    ): PrinterWiFiService {
        return PrinterWiFiService(context)
    }
}