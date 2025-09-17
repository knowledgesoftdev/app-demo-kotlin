package com.brayandeveloper.tuyyojoyeria.presentation.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brayandeveloper.tuyyojoyeria.data.model.Category
import com.brayandeveloper.tuyyojoyeria.data.repository.CategoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

data class CategoryUiState(
    val categories: List<Category> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val isAddingCategory: Boolean = false,
    val isUpdatingCategory: Boolean = false,
    val isDeletingCategory: Boolean = false,
    val searchQuery: String = "",
    val filteredCategories: List<Category> = emptyList()
)

@HiltViewModel
class CategoryViewModel @Inject constructor(
    private val categoryRepository: CategoryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CategoryUiState())
    val uiState: StateFlow<CategoryUiState> = _uiState.asStateFlow()

    init {
        loadCategories()
    }

    fun loadCategories() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            
            try {
                val categories = categoryRepository.getAllCategories()
                Log.d("CategoryViewModel", "Categorías cargadas: ${categories.size}")
                categories.forEach { category ->
                    Log.d("CategoryViewModel", "Categoría: ${category.name} - ID: ${category.categoryId} - Activa: ${category.isActive}")
                }
                _uiState.value = _uiState.value.copy(
                    categories = categories,
                    filteredCategories = categories,
                    isLoading = false
                )
            } catch (e: Exception) {
                Log.e("CategoryViewModel", "Error cargando categorías", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Error al cargar categorías: ${e.message}"
                )
            }
        }
    }

    private fun capitalizeWords(text: String): String {
        return text.split(" ").joinToString(" ") { word ->
            if (word.isNotEmpty()) {
                word.lowercase(Locale.getDefault()).replaceFirstChar { 
                    if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() 
                }
            } else word
        }
    }

    fun addCategory(name: String, description: String) {
        if (name.isBlank()) {
            _uiState.value = _uiState.value.copy(
                errorMessage = "El nombre de la categoría es obligatorio"
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isAddingCategory = true, errorMessage = null)
            
            val formattedName = capitalizeWords(name.trim())
            val category = Category(
                name = formattedName,
                description = description.trim()
            )
            
            Log.d("CategoryViewModel", "Agregando categoría: ${category.name}")
            val result = categoryRepository.addCategory(category)
            
            if (result.isSuccess) {
                Log.d("CategoryViewModel", "Categoría agregada exitosamente")
                _uiState.value = _uiState.value.copy(
                    isAddingCategory = false,
                    successMessage = "Categoría '${formattedName}' agregada exitosamente"
                )
                loadCategories() // Recargar la lista
            } else {
                Log.e("CategoryViewModel", "Error agregando categoría", result.exceptionOrNull())
                _uiState.value = _uiState.value.copy(
                    isAddingCategory = false,
                    errorMessage = "Error al agregar categoría: ${result.exceptionOrNull()?.message}"
                )
            }
        }
    }

    fun updateCategory(category: Category) {
        if (category.name.isBlank()) {
            _uiState.value = _uiState.value.copy(
                errorMessage = "El nombre de la categoría es obligatorio"
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isUpdatingCategory = true, errorMessage = null)
            
            // Aplicar capitalización al nombre antes de actualizar
            val formattedCategory = category.copy(
                name = capitalizeWords(category.name.trim()),
                description = category.description.trim()
            )
            
            Log.d("CategoryViewModel", "Actualizando categoría: ${formattedCategory.name}")
            val result = categoryRepository.updateCategory(formattedCategory)
            
            if (result.isSuccess) {
                Log.d("CategoryViewModel", "Categoría actualizada exitosamente")
                _uiState.value = _uiState.value.copy(
                    isUpdatingCategory = false,
                    successMessage = "Categoría '${formattedCategory.name}' actualizada exitosamente"
                )
                loadCategories() // Recargar la lista
            } else {
                Log.e("CategoryViewModel", "Error actualizando categoría", result.exceptionOrNull())
                _uiState.value = _uiState.value.copy(
                    isUpdatingCategory = false,
                    errorMessage = "Error al actualizar categoría: ${result.exceptionOrNull()?.message}"
                )
            }
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            Log.d("CategoryViewModel", "Iniciando eliminación de categoría: $categoryId")
            _uiState.value = _uiState.value.copy(isDeletingCategory = true, errorMessage = null)
            
            // Obtener el nombre de la categoría antes de eliminarla
            val categoryName = getCategoryById(categoryId)?.name ?: "Categoría"
            
            val result = categoryRepository.deleteCategory(categoryId)
            
            if (result.isSuccess) {
                Log.d("CategoryViewModel", "Categoría eliminada exitosamente: $categoryId")
                _uiState.value = _uiState.value.copy(
                    isDeletingCategory = false,
                    successMessage = "Categoría '$categoryName' eliminada exitosamente"
                )
                loadCategories() // Recargar la lista
            } else {
                Log.e("CategoryViewModel", "Error eliminando categoría: $categoryId", result.exceptionOrNull())
                _uiState.value = _uiState.value.copy(
                    isDeletingCategory = false,
                    errorMessage = "Error al eliminar categoría: ${result.exceptionOrNull()?.message}"
                )
            }
        }
    }

    fun searchCategories(query: String) {
        Log.d("CategoryViewModel", "Iniciando búsqueda con query: '$query'")
        _uiState.value = _uiState.value.copy(searchQuery = query)
        
        if (query.isBlank()) {
            Log.d("CategoryViewModel", "Query vacío, mostrando todas las categorías: ${_uiState.value.categories.size}")
            _uiState.value = _uiState.value.copy(
                filteredCategories = _uiState.value.categories,
                errorMessage = null
            )
        } else {
            viewModelScope.launch {
                try {
                    Log.d("CategoryViewModel", "Buscando en repository con query: '$query'")
                    _uiState.value = _uiState.value.copy(errorMessage = null)
                    
                    val searchResults = categoryRepository.searchCategories(query)
                    Log.d("CategoryViewModel", "Resultados de búsqueda: ${searchResults.size}")
                    
                    _uiState.value = _uiState.value.copy(
                        filteredCategories = searchResults
                    )
                } catch (e: Exception) {
                    Log.e("CategoryViewModel", "Error en búsqueda del repository, filtrando localmente", e)
                    
                    try {
                        // En caso de error en la búsqueda, filtrar localmente
                        val localFiltered = _uiState.value.categories.filter {
                            it.name.contains(query, ignoreCase = true) ||
                            it.categoryId.contains(query, ignoreCase = true) ||
                            it.description.contains(query, ignoreCase = true)
                        }
                        Log.d("CategoryViewModel", "Filtrado local completado: ${localFiltered.size} resultados")
                        
                        _uiState.value = _uiState.value.copy(
                            filteredCategories = localFiltered,
                            errorMessage = null
                        )
                    } catch (localException: Exception) {
                        Log.e("CategoryViewModel", "Error en filtrado local", localException)
                        _uiState.value = _uiState.value.copy(
                            filteredCategories = emptyList(),
                            errorMessage = "Error en la búsqueda: ${localException.message}"
                        )
                    }
                }
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
    
    fun clearSuccessMessage() {
        _uiState.value = _uiState.value.copy(successMessage = null)
    }
    
    fun clearMessages() {
        _uiState.value = _uiState.value.copy(errorMessage = null, successMessage = null)
    }

    fun getCategoryById(categoryId: String): Category? {
        return _uiState.value.categories.find { it.categoryId == categoryId }
    }
}