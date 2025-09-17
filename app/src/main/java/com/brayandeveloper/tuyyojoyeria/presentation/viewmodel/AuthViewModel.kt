package com.brayandeveloper.tuyyojoyeria.presentation.viewmodel

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brayandeveloper.tuyyojoyeria.auth.GoogleSignInManager
import com.brayandeveloper.tuyyojoyeria.domain.repository.EmpresaRepository
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

data class AuthUiState(
    val isLoading: Boolean = true,
    val isAuthenticated: Boolean = false,
    val errorMessage: String? = null,
    val user: com.google.firebase.auth.FirebaseUser? = null,
    val needsInitialSetup: Boolean = false,
    val isFirstTimeUser: Boolean = false
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val googleSignInManager: GoogleSignInManager,
    private val empresaRepository: EmpresaRepository
) : ViewModel() {
    
    private val auth = FirebaseAuth.getInstance()
    
    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()
    
    init {
        // Set up auth state listener
        setupAuthStateListener()
    }
    
    private fun setupAuthStateListener() {
        auth.addAuthStateListener { firebaseAuth ->
            val currentUser = firebaseAuth.currentUser
            if (currentUser != null) {
                // Usuario autenticado, verificar si necesita configuración inicial
                viewModelScope.launch {
                    val needsSetup = try {
                        val empresa = empresaRepository.getEmpresa()
                        empresa == null || empresa.nombre.isBlank() || empresa.direccion.isBlank() || 
                        empresa.telefono.isBlank() || empresa.email.isBlank()
                    } catch (e: Exception) {
                        // En caso de error, asumir que necesita configuración
                        true
                    }
                    
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isAuthenticated = true,
                        user = currentUser,
                        needsInitialSetup = needsSetup
                    )
                }
            } else {
                // Usuario no autenticado
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isAuthenticated = false,
                    user = null,
                    needsInitialSetup = false
                )
            }
        }
    }
    
    private fun checkAuthState() {
        val currentUser = auth.currentUser
        _uiState.value = _uiState.value.copy(
            isAuthenticated = currentUser != null,
            user = currentUser
        )
    }
    
    fun getSignInIntent(context: Context): Intent {
        return googleSignInManager.getSignInIntent()
    }
    
    fun startSignIn() {
        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
    }
    
    fun handleSignInResult(data: Intent?) {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
                
                val task = GoogleSignIn.getSignedInAccountFromIntent(data)
                val account = task.getResult(ApiException::class.java)
                val credential = GoogleAuthProvider.getCredential(account.idToken, null)
                val result = auth.signInWithCredential(credential).await()
                
                // Verificar si es un usuario nuevo
                val isNewUser = result.additionalUserInfo?.isNewUser == true
                
                // Verificar si necesita configuración inicial
                val needsSetup = if (isNewUser) {
                    // Usuario completamente nuevo
                    true
                } else {
                    // Usuario existente, verificar si tiene datos de empresa
                    val empresaExiste = empresaRepository.existeEmpresa()
                    val empresa = empresaRepository.getEmpresa()
                    !empresaExiste || empresa?.let { 
                        it.nombre.isBlank() || it.direccion.isBlank() || it.telefono.isBlank() || it.email.isBlank()
                    } ?: true
                }
                
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isAuthenticated = true,
                    user = result.user,
                    errorMessage = null,
                    isFirstTimeUser = isNewUser,
                    needsInitialSetup = needsSetup
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isAuthenticated = false,
                    errorMessage = "Error al iniciar sesión: ${e.message}"
                )
            }
        }
    }
    
    fun signOut() {
        viewModelScope.launch {
            try {
                auth.signOut()
                _uiState.value = _uiState.value.copy(
                    isAuthenticated = false,
                    user = null,
                    errorMessage = null
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    errorMessage = "Error al cerrar sesión: ${e.message}"
                )
            }
        }
    }
    
    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
    
    fun markInitialSetupCompleted() {
        _uiState.value = _uiState.value.copy(
            needsInitialSetup = false,
            isFirstTimeUser = false
        )
    }
}