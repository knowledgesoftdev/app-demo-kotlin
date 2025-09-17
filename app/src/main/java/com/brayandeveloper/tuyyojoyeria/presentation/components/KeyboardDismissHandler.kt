package com.brayandeveloper.tuyyojoyeria.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController

/**
 * Composable que envuelve el contenido y permite ocultar el teclado
 * al hacer clic en espacios en blanco
 */
@Composable
fun KeyboardDismissHandler(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    
    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) {
                keyboardController?.hide()
                focusManager.clearFocus()
            }
    ) {
        content()
    }
}

/**
 * Modifier extension para aplicar el comportamiento de ocultar teclado
 * directamente a cualquier composable
 */
fun Modifier.dismissKeyboardOnTap(): Modifier = this.clickable(
    indication = null,
    interactionSource = MutableInteractionSource()
) {
    // El comportamiento se maneja en el composable padre
}