package com.example.manicero.view

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.manicero.viewmodel.AuthViewModel

@Composable
fun PerfilScreen(
    viewModel: AuthViewModel,
    noLeidas: Int,
    alAbrirNotificaciones: () -> Unit,
    alCerrarSesion: () -> Unit
) {
    val usuario by viewModel.usuario.collectAsState()

    var editando by remember { mutableStateOf(false) }
    var confirmandoBorrado by remember { mutableStateOf(false) }
    var mensaje by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.AccountCircle,
            contentDescription = null,
            modifier = Modifier.size(96.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text = usuario?.nombre.orEmpty(),
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            text = "@" + usuario?.alias.orEmpty(),
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.height(24.dp))
        FilaDato(Icons.Default.Email, usuario?.correo.orEmpty())
        FilaDato(Icons.Default.Phone, usuario?.telefono.orEmpty())
        FilaDato(
            Icons.Default.LocationOn,
            usuario?.direccion.orEmpty().ifBlank { "Sin dirección" }
        )
        FilaDato(
            Icons.Default.Person,
            if (usuario?.rol == "ADMIN") "Administrador" else "Cliente"
        )
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedButton(onClick = alAbrirNotificaciones, modifier = Modifier.fillMaxWidth()) {
            Text(if (noLeidas > 0) "Notificaciones ($noLeidas nuevas)" else "Notificaciones")
        }
        OutlinedButton(onClick = { editando = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Editar perfil")
        }
        if (usuario?.rol != "ADMIN") {
            OutlinedButton(
                onClick = { confirmandoBorrado = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Eliminar cuenta")
            }
        }
        mensaje?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        Button(onClick = alCerrarSesion, modifier = Modifier.fillMaxWidth()) {
            Text("Cerrar sesión")
        }
    }

    if (confirmandoBorrado) {
        AlertDialog(
            onDismissRequest = { confirmandoBorrado = false },
            title = { Text("Eliminar cuenta") },
            text = { Text("Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmandoBorrado = false
                    viewModel.eliminarCuenta { ok ->
                        if (ok) alCerrarSesion() else mensaje = "No se pudo eliminar la cuenta"
                    }
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmandoBorrado = false }) { Text("Cancelar") }
            }
        )
    }

    if (editando) {
        var nombre by remember { mutableStateOf(usuario?.nombre.orEmpty()) }
        var correo by remember { mutableStateOf(usuario?.correo.orEmpty()) }
        var telefono by remember { mutableStateOf(usuario?.telefono.orEmpty()) }
        var direccion by remember { mutableStateOf(usuario?.direccion.orEmpty()) }

        AlertDialog(
            onDismissRequest = { editando = false },
            title = { Text("Editar perfil") },
            text = {
                Column {
                    OutlinedTextField(
                        value = nombre,
                        onValueChange = { nombre = it },
                        label = { Text("Nombre") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = correo,
                        onValueChange = { correo = it },
                        label = { Text("Correo") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = telefono,
                        onValueChange = { telefono = it },
                        label = { Text("Teléfono") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = direccion,
                        onValueChange = { direccion = it },
                        label = { Text("Dirección") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.actualizarPerfil(nombre, correo, telefono, direccion) { ok ->
                        if (ok) {
                            editando = false
                            mensaje = null
                        } else {
                            mensaje = "No se pudo guardar los cambios"
                        }
                    }
                }) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { editando = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun FilaDato(icono: ImageVector, texto: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icono, contentDescription = null)
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = texto, style = MaterialTheme.typography.bodyLarge)
    }
}