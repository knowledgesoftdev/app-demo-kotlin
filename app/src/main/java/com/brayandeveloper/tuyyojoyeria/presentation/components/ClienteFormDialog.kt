package com.brayandeveloper.tuyyojoyeria.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.brayandeveloper.tuyyojoyeria.presentation.viewmodel.ClienteFormState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClienteFormDialog(
    titulo: String,
    formState: ClienteFormState,
    onFormChange: (
        nombres: String,
        apellidos: String,
        dni: String,
        direccion: String,
        sexo: String,
        celular: String,
        telefono: String
    ) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isLoading: Boolean = false
) {
    Dialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !isLoading,
            dismissOnClickOutside = !isLoading
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Título
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                // Nombres
                OutlinedTextField(
                    value = formState.nombres,
                    onValueChange = { 
                        onFormChange(
                            it, formState.apellidos, formState.dni, formState.direccion,
                            formState.sexo, formState.celular, formState.telefono
                        )
                    },
                    label = { Text("Nombres *") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = formState.errores.containsKey("nombres"),
                    supportingText = {
                        formState.errores["nombres"]?.let {
                            Text(
                                text = it,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words
                    ),
                    enabled = !isLoading
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Apellidos
                OutlinedTextField(
                    value = formState.apellidos,
                    onValueChange = { 
                        onFormChange(
                            formState.nombres, it, formState.dni, formState.direccion,
                            formState.sexo, formState.celular, formState.telefono
                        )
                    },
                    label = { Text("Apellidos *") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = formState.errores.containsKey("apellidos"),
                    supportingText = {
                        formState.errores["apellidos"]?.let {
                            Text(
                                text = it,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words
                    ),
                    enabled = !isLoading
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // DNI
                OutlinedTextField(
                    value = formState.dni,
                    onValueChange = { newValue ->
                        // Solo permitir números y máximo 8 dígitos
                        if (newValue.all { it.isDigit() } && newValue.length <= 8) {
                            onFormChange(
                                formState.nombres, formState.apellidos, newValue, formState.direccion,
                                formState.sexo, formState.celular, formState.telefono
                            )
                        }
                    },
                    label = { Text("DNI *") },
                    placeholder = { Text("12345678") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = formState.errores.containsKey("dni"),
                    supportingText = {
                        formState.errores["dni"]?.let {
                            Text(
                                text = it,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    enabled = !isLoading
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Sexo
                Column {
                    Text(
                        text = "Sexo *",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (formState.errores.containsKey("sexo")) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        listOf("Masculino", "Femenino").forEach { opcion ->
                            Row(
                                modifier = Modifier
                                    .selectable(
                                        selected = formState.sexo == opcion,
                                        onClick = {
                                            if (!isLoading) {
                                                onFormChange(
                                                    formState.nombres, formState.apellidos, formState.dni,
                                                    formState.direccion, opcion, formState.celular, formState.telefono
                                                )
                                            }
                                        }
                                    ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = formState.sexo == opcion,
                                    onClick = null,
                                    enabled = !isLoading
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = opcion,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                    
                    formState.errores["sexo"]?.let {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Dirección
                OutlinedTextField(
                    value = formState.direccion,
                    onValueChange = { 
                        onFormChange(
                            formState.nombres, formState.apellidos, formState.dni, it,
                            formState.sexo, formState.celular, formState.telefono
                        )
                    },
                    label = { Text("Dirección *") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2,
                    isError = formState.errores.containsKey("direccion"),
                    supportingText = {
                        formState.errores["direccion"]?.let {
                            Text(
                                text = it,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words
                    ),
                    enabled = !isLoading
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Celular
                OutlinedTextField(
                    value = formState.celular,
                    onValueChange = { newValue ->
                        // Solo permitir números y máximo 9 dígitos
                        if (newValue.all { it.isDigit() } && newValue.length <= 9) {
                            onFormChange(
                                formState.nombres, formState.apellidos, formState.dni, formState.direccion,
                                formState.sexo, newValue, formState.telefono
                            )
                        }
                    },
                    label = { Text("Celular *") },
                    placeholder = { Text("987654321") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = formState.errores.containsKey("celular"),
                    supportingText = {
                        formState.errores["celular"]?.let {
                            Text(
                                text = it,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone
                    ),
                    enabled = !isLoading
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Teléfono (opcional)
                OutlinedTextField(
                    value = formState.telefono,
                    onValueChange = { 
                        onFormChange(
                            formState.nombres, formState.apellidos, formState.dni, formState.direccion,
                            formState.sexo, formState.celular, it
                        )
                    },
                    label = { Text("Teléfono (opcional)") },
                    placeholder = { Text("01234567") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone
                    ),
                    enabled = !isLoading
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                // Botones
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isLoading
                    ) {
                        Text("Cancelar")
                    }
                    
                    Spacer(modifier = Modifier.width(8.dp))
                    
                    Button(
                        onClick = onConfirm,
                        enabled = !isLoading
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(if (titulo.contains("Agregar")) "Guardar" else "Actualizar")
                    }
                }
            }
        }
    }
}