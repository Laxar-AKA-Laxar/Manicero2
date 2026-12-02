package com.example.manicero.view

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.manicero.viewmodel.ClimaUi
import java.util.Locale

@Composable
fun ClimaTienda(estado: ClimaUi, alReintentar: () -> Unit) {
    AnimatedContent(targetState = estado, label = "clima") { actual ->
        when (actual) {
            is ClimaUi.Ninguno -> Unit
            is ClimaUi.Cargando -> Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Consultando el clima")
            }
            is ClimaUi.Listo -> Text(
                text = "Clima: " + actual.clima.descripcion + ", " +
                        String.format(Locale.forLanguageTag("es-CL"), "%.1f", actual.clima.temperatura) +
                        " °C"
            )
            is ClimaUi.Error -> Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = actual.mensaje, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = alReintentar) { Text("Reintentar") }
            }
        }
    }
}