package com.brayandeveloper.tuyyojoyeria.di

import com.brayandeveloper.tuyyojoyeria.ads.InterstitialAdManager
import com.brayandeveloper.tuyyojoyeria.ads.RewardAdManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AdModule {
    
    @Provides
    @Singleton
    fun provideInterstitialAdManager(): InterstitialAdManager {
        return InterstitialAdManager()
    }
    
    @Provides
    @Singleton
    fun provideRewardAdManager(): RewardAdManager {
        return RewardAdManager()
    }
    
    @Provides
    @Singleton
    fun provideAdHelper(
        interstitialAdManager: InterstitialAdManager,
        rewardAdManager: RewardAdManager
    ): com.brayandeveloper.tuyyojoyeria.ads.AdHelper {
        return com.brayandeveloper.tuyyojoyeria.ads.AdHelper(interstitialAdManager, rewardAdManager)
    }
}