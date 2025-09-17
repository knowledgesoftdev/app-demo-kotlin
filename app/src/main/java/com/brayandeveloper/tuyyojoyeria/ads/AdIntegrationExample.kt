package com.brayandeveloper.tuyyojoyeria.ads

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.brayandeveloper.tuyyojoyeria.presentation.viewmodel.AuthViewModel
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Entry point para acceder al AdHelper desde Composables
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface AdHelperEntryPoint {
    fun adHelper(): AdHelper
}

/**
 * Composable helper para integrar anuncios fácilmente en la aplicación
 */
@Composable
fun rememberAdHelper(): AdHelper {
    val context = LocalContext.current
    return remember {
        val hiltEntryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            AdHelperEntryPoint::class.java
        )
        hiltEntryPoint.adHelper()
    }
}

/**
 * Ejemplos de uso de anuncios en diferentes puntos de la aplicación
 */
object AdIntegrationExamples {
    
    /**
     * Mostrar anuncio intersticial al salir de una pantalla importante
     * Ejemplo: Al completar una venta, agregar un producto, etc.
     */
    fun showInterstitialOnCompletion(
        activity: Activity,
        adHelper: AdHelper,
        onContinue: () -> Unit
    ) {
        adHelper.showInterstitialOnTransition(activity) {
            onContinue()
        }
    }
    
    /**
     * Mostrar anuncio de recompensa para obtener beneficios
     * Ejemplo: Obtener descuentos, monedas virtuales, funciones premium temporales
     */
    fun showRewardedAdForDiscount(
        activity: Activity,
        adHelper: AdHelper,
        onDiscountEarned: (discount: Int) -> Unit
    ) {
        val discountPercentage = 10 // 10% de descuento
        
        adHelper.showRewardedAd(
            activity = activity,
            onUserEarnedReward = { _, _ ->
                onDiscountEarned(discountPercentage)
            }
        )
    }
    
    /**
     * Mostrar anuncio de recompensa para funciones premium temporales
     * Ejemplo: Acceso temporal a reportes avanzados, exportación de datos, etc.
     */
    fun showRewardedAdForPremiumFeature(
        activity: Activity,
        adHelper: AdHelper,
        onPremiumUnlocked: () -> Unit
    ) {
        adHelper.showRewardedAd(
            activity = activity,
            onUserEarnedReward = { _, _ ->
                onPremiumUnlocked()
            }
        )
    }
    
    /**
     * Estrategia de frecuencia de anuncios intersticiales
     * - Después de completar 3 ventas
     * - Al navegar entre secciones principales
     * - Después de operaciones importantes (sincronización, backup, etc.)
     */
    fun shouldShowInterstitialAd(
        actionCount: Int,
        lastAdTime: Long,
        minIntervalMs: Long = 5 * 60 * 1000 // 5 minutos
    ): Boolean {
        val currentTime = System.currentTimeMillis()
        val timeSinceLastAd = currentTime - lastAdTime
        
        return actionCount % 3 == 0 && timeSinceLastAd >= minIntervalMs
    }
    
    /**
     * Puntos estratégicos recomendados para mostrar anuncios:
     * 
     * INTERSTICIALES:
     * - Al completar una venta
     * - Después de agregar/editar productos
     * - Al finalizar sincronización
     * - Entre cambios de sección principal
     * - Al generar reportes
     * 
     * RECOMPENSADOS:
     * - Para obtener descuentos en ventas
     * - Para acceso temporal a funciones premium
     * - Para obtener más intentos en funciones limitadas
     * - Para desbloquear temas o personalizaciones
     * - Para obtener créditos o monedas virtuales
     */
}

/**
 * Composables de ejemplo para mostrar cómo integrar anuncios en la UI
 */

@Composable
fun AdRewardButton(
    onWatchAd: () -> Unit,
    isAdReady: Boolean = true,
    rewardText: String = "Ver anuncio para obtener 100 monedas",
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onWatchAd,
        enabled = isAdReady,
        modifier = modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.secondary
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isAdReady) rewardText else "Cargando anuncio...",
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun AdDiscountCard(
    onWatchAd: () -> Unit,
    discountPercentage: Int = 10,
    isAdReady: Boolean = true,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "¡Obtén $discountPercentage% de descuento!",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Mira un anuncio corto y obtén descuento en tu próxima compra",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onWatchAd,
                enabled = isAdReady,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isAdReady) "Ver Anuncio" else "Cargando...")
            }
        }
    }
}

@Composable
fun AdStatusIndicator(
    isInterstitialReady: Boolean,
    isRewardedReady: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Text(
                text = "Estado de Anuncios",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(
                            color = if (isInterstitialReady) 
                                MaterialTheme.colorScheme.primary 
                            else 
                                MaterialTheme.colorScheme.error,
                            shape = androidx.compose.foundation.shape.CircleShape
                        )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Intersticial: ${if (isInterstitialReady) "Listo" else "Cargando"}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(
                            color = if (isRewardedReady) 
                                MaterialTheme.colorScheme.primary 
                            else 
                                MaterialTheme.colorScheme.error,
                            shape = androidx.compose.foundation.shape.CircleShape
                        )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Recompensa: ${if (isRewardedReady) "Listo" else "Cargando"}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

// Previews para Android Studio
@Preview(showBackground = true)
@Composable
fun AdRewardButtonPreview() {
    MaterialTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AdRewardButton(
                onWatchAd = { },
                isAdReady = true
            )
            AdRewardButton(
                onWatchAd = { },
                isAdReady = false
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AdDiscountCardPreview() {
    MaterialTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AdDiscountCard(
                onWatchAd = { },
                discountPercentage = 15,
                isAdReady = true
            )
            AdDiscountCard(
                onWatchAd = { },
                discountPercentage = 10,
                isAdReady = false
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AdStatusIndicatorPreview() {
    MaterialTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AdStatusIndicator(
                isInterstitialReady = true,
                isRewardedReady = true
            )
            AdStatusIndicator(
                isInterstitialReady = false,
                isRewardedReady = true
            )
            AdStatusIndicator(
                isInterstitialReady = true,
                isRewardedReady = false
            )
        }
    }
}

@Preview(showBackground = true, name = "Ejemplo Completo de Integración")
@Composable
fun CompleteAdIntegrationPreview() {
    MaterialTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Integración de Anuncios - Ejemplos",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            
            AdStatusIndicator(
                isInterstitialReady = true,
                isRewardedReady = true
            )
            
            AdDiscountCard(
                onWatchAd = { },
                discountPercentage = 20,
                isAdReady = true
            )
            
            AdRewardButton(
                onWatchAd = { },
                rewardText = "Ver anuncio para obtener 50 monedas",
                isAdReady = true
            )
            
            Text(
                text = "Estos componentes pueden integrarse en cualquier pantalla de la aplicación para mostrar anuncios de manera atractiva y no intrusiva.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
    }
}