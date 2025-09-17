package com.brayandeveloper.tuyyojoyeria.domain.service

import com.brayandeveloper.tuyyojoyeria.data.database.dao.ProductoDao
import com.brayandeveloper.tuyyojoyeria.domain.model.ProductCategory
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProductCodeService @Inject constructor(
    private val productoDao: ProductoDao
) {
    
    /**
     * Genera el siguiente código disponible para una categoría específica
     * Ejemplo: Si ya existe PU001, PU002, generará PU003
     */
    suspend fun generateNextCode(category: ProductCategory, categoryId: String): String {
        val lastNumber = productoDao.getUltimoNumeroCategoria(categoryId) ?: 0
        val nextNumber = lastNumber + 1
        return "${category.prefix}${nextNumber.toString().padStart(3, '0')}"
    }
    
    /**
     * Valida si un código tiene el formato correcto
     * Formato esperado: XX000 (donde XX es el prefijo y 000 es un número de 3 dígitos)
     */
    fun isValidCode(code: String): Boolean {
        if (code.length != 5) return false
        
        val prefix = code.substring(0, 2)
        val number = code.substring(2)
        
        // Verificar que el prefijo sea válido
        val category = ProductCategory.fromPrefix(prefix) ?: return false
        
        // Verificar que los últimos 3 caracteres sean números
        return number.all { it.isDigit() } && number.toIntOrNull() != null
    }
    
    /**
     * Extrae la categoría de un código de producto
     */
    fun getCategoryFromCode(code: String): ProductCategory? {
        if (!isValidCode(code)) return null
        val prefix = code.substring(0, 2)
        return ProductCategory.fromPrefix(prefix)
    }
    
    /**
     * Extrae el número de un código de producto
     */
    fun getNumberFromCode(code: String): Int? {
        if (!isValidCode(code)) return null
        val numberStr = code.substring(2)
        return numberStr.toIntOrNull()
    }
    
    /**
     * Verifica si un código ya existe en la base de datos
     */
    suspend fun codeExists(code: String): Boolean {
        return productoDao.getProductoByCodigo(code) != null
    }
    
    /**
     * Genera un código personalizado si el usuario lo proporciona
     * Si no es válido o ya existe, genera uno automático
     */
    suspend fun generateOrValidateCode(customCode: String?, category: ProductCategory, categoryId: String): String {
        // Si no se proporciona código personalizado, generar automático
        if (customCode.isNullOrBlank()) {
            return generateNextCode(category, categoryId)
        }
        
        // Validar formato del código personalizado
        if (!isValidCode(customCode)) {
            return generateNextCode(category, categoryId)
        }
        
        // Verificar que la categoría coincida
        val codeCategory = getCategoryFromCode(customCode)
        if (codeCategory != category) {
            return generateNextCode(category, categoryId)
        }
        
        // Verificar que no exista ya
        if (codeExists(customCode)) {
            return generateNextCode(category, categoryId)
        }
        
        return customCode
    }
}