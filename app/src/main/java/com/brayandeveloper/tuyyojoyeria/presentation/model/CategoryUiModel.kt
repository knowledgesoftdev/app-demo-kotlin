package com.brayandeveloper.tuyyojoyeria.presentation.model

import com.brayandeveloper.tuyyojoyeria.data.model.Category

/**
 * Modelo UI para categorías que combina las categorías dinámicas de Firebase
 * con las categorías fijas del enum ProductCategory para compatibilidad
 */
data class CategoryUiModel(
    val id: String,
    val categoryId: String, // CA0001, CA0002, etc.
    val name: String,
    val description: String = "",
    val isActive: Boolean = true,
    val isDynamic: Boolean = true // true para categorías de Firebase, false para enum
) {
    companion object {
        /**
         * Convierte una Category de Firebase a CategoryUiModel
         */
        fun fromCategory(category: Category): CategoryUiModel {
            return CategoryUiModel(
                id = category.id,
                categoryId = category.categoryId,
                name = category.name,
                description = category.description,
                isActive = category.isActive,
                isDynamic = true
            )
        }
        
        /**
         * Crea categorías por defecto basadas en el enum ProductCategory
         * para compatibilidad con productos existentes
         */
        fun getDefaultCategories(): List<CategoryUiModel> {
            return listOf(
                CategoryUiModel(
                    id = "default_pulsera",
                    categoryId = "PU",
                    name = "Pulsera",
                    description = "Pulseras y brazaletes",
                    isActive = true,
                    isDynamic = false
                ),
                CategoryUiModel(
                    id = "default_collar",
                    categoryId = "CO",
                    name = "Collar",
                    description = "Collares y cadenas",
                    isActive = true,
                    isDynamic = false
                ),
                CategoryUiModel(
                    id = "default_arete",
                    categoryId = "AR",
                    name = "Arete",
                    description = "Aretes y pendientes",
                    isActive = true,
                    isDynamic = false
                ),
                CategoryUiModel(
                    id = "default_duo",
                    categoryId = "DU",
                    name = "Dúo",
                    description = "Conjuntos de dos piezas",
                    isActive = true,
                    isDynamic = false
                ),
                CategoryUiModel(
                    id = "default_trio",
                    categoryId = "TR",
                    name = "Trío",
                    description = "Conjuntos de tres piezas",
                    isActive = true,
                    isDynamic = false
                )
            )
        }
    }
}