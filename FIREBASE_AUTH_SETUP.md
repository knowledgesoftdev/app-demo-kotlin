# Configuración de Firebase Authentication

## Pasos para configurar Google Sign-In

### 1. Configurar Firebase Console

1. Ve a [Firebase Console](https://console.firebase.google.com/)
2. Selecciona tu proyecto o crea uno nuevo
3. En el menú lateral, ve a **Authentication** > **Sign-in method**
4. Habilita **Google** como proveedor de autenticación

### 2. Obtener certificados SHA-1

Ejecuta el siguiente comando en la terminal del proyecto:

```bash
# Para debug keystore
keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android

# Para Windows
keytool -list -v -keystore "%USERPROFILE%\.android\debug.keystore" -alias androiddebugkey -storepass android -keypass android
```

Copia el SHA-1 que aparece en la salida.

### 3. Configurar la aplicación en Firebase

1. En Firebase Console, ve a **Configuración del proyecto** (ícono de engranaje)
2. En la pestaña **General**, busca tu aplicación Android
3. Si no existe, agrega una nueva aplicación Android:
   - **Nombre del paquete**: `com.brayandeveloper.tuyyojoyeria`
   - **Alias de la aplicación**: TuYYoJoyeria
4. Agrega el certificado SHA-1 obtenido en el paso anterior

### 4. Descargar google-services.json

1. Descarga el archivo `google-services.json` desde Firebase Console
2. Colócalo en la carpeta `app/` del proyecto (reemplaza el existente)

### 5. Obtener Web Client ID

1. En Firebase Console, ve a **Authentication** > **Sign-in method**
2. Haz clic en **Google** para configurarlo
3. Copia el **Web client ID** que aparece
4. Reemplaza el valor en `GoogleSignInManager.kt`:

```kotlin
val webClientId = "TU_WEB_CLIENT_ID_AQUI"
```

### 6. Verificar dependencias

Asegúrate de que estas dependencias estén en `app/build.gradle.kts`:

```kotlin
// Firebase
implementation(platform(libs.firebase.bom))
implementation(libs.firebase.auth)

// Google Sign-In
implementation(libs.google.signin)
```

Y en `gradle/libs.versions.toml`:

```toml
[versions]
googleSignIn = "21.0.0"

[libraries]
google-signin = { group = "com.google.android.gms", name = "play-services-auth", version.ref = "googleSignIn" }
```

### 7. Configurar plugins

En `app/build.gradle.kts`:

```kotlin
plugins {
    // ... otros plugins
    alias(libs.plugins.google.services)
}
```

En `build.gradle.kts` (nivel proyecto):

```kotlin
plugins {
    // ... otros plugins
    alias(libs.plugins.google.services) apply false
}
```

## Estructura de archivos creados

- `LoginScreen.kt` - Pantalla de inicio de sesión con Google
- `AuthViewModel.kt` - ViewModel para manejar la autenticación
- `GoogleSignInManager.kt` - Clase para manejar Google Sign-In
- `MainActivity.kt` - Actualizado para manejar estados de autenticación
- `Navigation.kt` - Actualizado con ruta de login

## Flujo de autenticación

1. La aplicación verifica si el usuario está autenticado al iniciar
2. Si no está autenticado, muestra la pantalla de login
3. El usuario hace clic en "Iniciar sesión con Google"
4. Se abre el selector de cuenta de Google
5. Después de la autenticación exitosa, se navega al dashboard
6. El estado de autenticación se mantiene entre sesiones

## Notas importantes

- Reemplaza el `webClientId` en `GoogleSignInManager.kt` con tu ID real
- Asegúrate de que el certificado SHA-1 esté registrado en Firebase
- El archivo `google-services.json` debe estar actualizado
- Para producción, agrega también el certificado SHA-1 de tu keystore de release