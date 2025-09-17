package com.brayandeveloper.tuyyojoyeria.utils

import java.util.Locale

object TextUtils {
    
    /**
     * Capitaliza la primera letra de cada palabra en un texto
     * Ejemplo: "collar de oro" -> "Collar De Oro"
     */
    fun capitalizeWords(text: String): String {
        return text.split(" ").joinToString(" ") { word ->
            if (word.isNotEmpty()) {
                word.lowercase(Locale.getDefault()).replaceFirstChar { 
                    if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() 
                }
            } else word
        }
    }
    
    /**
     * Capitaliza solo la primera letra del texto completo
     * Ejemplo: "collar de oro" -> "Collar de oro"
     */
    fun capitalizeFirst(text: String): String {
        return if (text.isNotEmpty()) {
            text.lowercase(Locale.getDefault()).replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
            }
        } else text
    }
    
    /**
     * Formatea texto para nombres de productos
     * Aplica capitalización y limpia espacios extra
     */
    fun formatProductName(name: String): String {
        return capitalizeWords(name.trim().replace(Regex("\\s+"), " "))
    }
}