package com.brayandeveloper.tuyyojoyeria

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.material3.SnackbarDuration
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.rememberNavController
import com.brayandeveloper.tuyyojoyeria.navigation.AppNavigation
import com.brayandeveloper.tuyyojoyeria.presentation.components.BottomNavigationBar
import com.brayandeveloper.tuyyojoyeria.presentation.components.DrawerContent
import com.brayandeveloper.tuyyojoyeria.presentation.viewmodel.AuthViewModel
import com.brayandeveloper.tuyyojoyeria.presentation.viewmodel.SyncViewModel
import com.brayandeveloper.tuyyojoyeria.presentation.viewmodel.ConfiguracionViewModel
import com.brayandeveloper.tuyyojoyeria.ui.theme.TuYYoJoyeriaTheme
import kotlinx.coroutines.launch
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        try {
            enableEdgeToEdge()
            setContent {
                TuYYoJoyeriaTheme {
                    TuYYoJoyeriaApp()
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "Error en onCreate: ${e.message}", e)
            // En caso de error, mostrar una pantalla básica
            setContent {
                TuYYoJoyeriaTheme {
                    androidx.compose.material3.Surface {
                        androidx.compose.material3.Text(
                            text = "Error al cargar la aplicación. Por favor, reinicie.",
                            modifier = androidx.compose.ui.Modifier.padding(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppContent(
    navController: androidx.navigation.NavHostController,
    authViewModel: AuthViewModel,
    configuracionViewModel: ConfiguracionViewModel = hiltViewModel()
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val authState by authViewModel.uiState.collectAsState()
    val syncViewModel: SyncViewModel = hiltViewModel()
    val configuracionState by configuracionViewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val syncState by syncViewModel.uiState.collectAsState()
    
    // Mostrar Snackbar cuando la sincronización termine exitosamente
     LaunchedEffect(syncState.showSuccessMessage) {
         if (syncState.showSuccessMessage) {
             snackbarHostState.showSnackbar(
                 message = "Sincronización completada exitosamente",
                 duration = SnackbarDuration.Short
             )
             syncViewModel.clearSuccessMessage()
         }
     }
    
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                DrawerContent(
                    navController = navController,
                    onCloseDrawer = {
                        scope.launch {
                            drawerState.close()
                        }
                    },
                    onLogout = {
                        authViewModel.signOut()
                        scope.launch {
                            drawerState.close()
                        }
                    },
                    onSync = {
                        syncViewModel.sincronizarTodo()
                        scope.launch {
                            drawerState.close()
                        }
                    },
                    userEmail = authState.user?.email
                )
            }
        }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState)
            },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = configuracionState.nombreEmpresa,
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                scope.launch {
                                    drawerState.open()
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Menu,
                                contentDescription = "Abrir menú"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            },
            bottomBar = {
                BottomNavigationBar(navController = navController)
            }
        ) { innerPadding ->
            AppNavigation(
                navController = navController,
                startDestination = "dashboard",
                modifier = Modifier.padding(innerPadding),
                authViewModel = authViewModel
            )
        }
    }
}

@Composable
fun TuYYoJoyeriaApp(
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val authState by authViewModel.uiState.collectAsState()
    
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        when {
            authState.isLoading -> {
                // Mostrar pantalla de carga mientras se verifica la autenticación
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(48.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Cargando...",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
            !authState.isAuthenticated -> {
                // Usuario no autenticado - mostrar solo login
                AppNavigation(
                    navController = navController,
                    startDestination = "login",
                    authViewModel = authViewModel
                )
            }
            authState.needsInitialSetup -> {
                // Usuario autenticado pero necesita configuración inicial
                LaunchedEffect(Unit) {
                    navController.navigate("configuracion") {
                        popUpTo("login") { inclusive = true }
                    }
                }
                MainAppContent(
                    navController = navController,
                    authViewModel = authViewModel
                )
            }
            else -> {
                // Usuario autenticado con configuración completa
                MainAppContent(
                    navController = navController,
                    authViewModel = authViewModel
                )
            }
        }
    }
}