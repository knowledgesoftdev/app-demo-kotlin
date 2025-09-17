package com.brayandeveloper.tuyyojoyeria.domain.model

enum class ProductCategory(val displayName: String, val prefix: String) {
    PULSERA("Pulsera", "PU"),
    COLLAR("Collar", "CO"),
    ARETE("Arete", "AR"),
    DUO("Dúo", "DU"),
    TRIO("Trío", "TR");
    
    companion object {
        fun fromPrefix(prefix: String): ProductCategory? {
            return values().find { it.prefix == prefix }
        }
        
        fun fromDisplayName(displayName: String): ProductCategory? {
            return values().find { it.displayName.equals(displayName, ignoreCase = true) }
        }
        
        fun getAllCategories(): List<String> {
            return values().map { it.displayName }
        }
    }
}