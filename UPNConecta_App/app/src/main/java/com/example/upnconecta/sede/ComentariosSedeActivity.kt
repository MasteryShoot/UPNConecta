package com.example.upnconecta.sede

import com.example.upnconecta.ui.theme.SobreAcento
import com.example.upnconecta.data.Catalogo
import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.upnconecta.data.DatosDemo
import com.example.upnconecta.data.Moderacion
import com.example.upnconecta.data.ComunidadRepositorio
import com.example.upnconecta.data.Ajustes
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.example.upnconecta.data.Preferencias
import com.example.upnconecta.ui.componentes.BotonAmarillo
import com.example.upnconecta.ui.componentes.CabeceraSimple
import com.example.upnconecta.ui.componentes.iconoArea
import com.example.upnconecta.ui.theme.Amarillo
import com.example.upnconecta.ui.theme.AmarilloSuave
import com.example.upnconecta.ui.theme.Blanco
import com.example.upnconecta.ui.theme.Fondo
import com.example.upnconecta.ui.theme.GrisClaro
import com.example.upnconecta.ui.theme.GrisTexto
import com.example.upnconecta.ui.theme.Negro
import com.example.upnconecta.ui.theme.Rojo
import com.example.upnconecta.ui.theme.pantallaConecta

class ComentariosSedeActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sedeId = intent.getStringExtra(DetalleAreaActivity.EXTRA_SEDE) ?: Catalogo.sede(null).id
        val areaId = intent.getStringExtra(DetalleAreaActivity.EXTRA_AREA) ?: DatosDemo.areas.first().id

        pantallaConecta {
            PantallaComentariosSede(sedeId, areaId)
        }
    }
}

@Composable
fun PantallaComentariosSede(sedeId: String, areaInicial: String) {
    val context = LocalContext.current
    val preferencias = remember { Preferencias(context) }
    val sede = Catalogo.sede(sedeId)

    var areaSeleccionada by remember { mutableStateOf(areaInicial) }
    var comentario by remember { mutableStateOf("") }
    val ajustes = remember { Ajustes(context, preferencias.usuarioActual()?.correo ?: "") }
    var anonimo by remember { mutableStateOf(ajustes.anonimoPorDefecto) }
    var error by remember { mutableStateOf<String?>(null) }
    var enviando by remember { mutableStateOf(false) }
    val alcance = rememberCoroutineScope()

    val yaComento = preferencias.yaComentoArea(sedeId, areaSeleccionada)

    fun publicar() {
        // Primero el filtro en el teléfono (respuesta inmediata); la API vuelve a validar
        error = if (yaComento) {
            "Ya publicaste una opinión sobre esta área en el semestre"
        } else {
            Moderacion.validarComentario(comentario, obligatorio = true)
        }
        if (error != null || enviando) return
        enviando = true
        alcance.launch {
            // RN07: si es anónimo se oculta el nombre, pero la cuenta queda registrada
            ComunidadRepositorio().publicarSugerencia(sedeId, areaSeleccionada, comentario, anonimo).fold(
                onSuccess = {
                    preferencias.marcarSugerencia(sedeId, areaSeleccionada)
                    Toast.makeText(context, "Comentario publicado correctamente", Toast.LENGTH_SHORT).show()
                    (context as? Activity)?.finish()
                },
                onFailure = {
                    error = it.message
                    if (it.message?.startsWith("Ya publicaste") == true) preferencias.marcarSugerencia(sedeId, areaSeleccionada)
                    enviando = false
                }
            )
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Fondo)
            .imePadding()
    ) {
        CabeceraSimple("Comentarios y sugerencias", "${sede.titulo}")

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("¿Sobre qué área quieres opinar?", fontWeight = FontWeight.Bold)
            // Chips de áreas (2 por fila)
            DatosDemo.areas.chunked(2).forEach { fila ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    fila.forEach { area ->
                        FilterChip(
                            selected = areaSeleccionada == area.id,
                            onClick = { areaSeleccionada = area.id; error = null },
                            label = { Text(area.nombre, fontSize = 13.sp) },
                            leadingIcon = { Icon(iconoArea(area.id), null, modifier = Modifier.size(18.dp)) },
                            shape = RoundedCornerShape(20.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Blanco,
                                selectedContainerColor = Amarillo,
                                selectedLabelColor = SobreAcento,
                                selectedLeadingIconColor = SobreAcento
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true, selected = areaSeleccionada == area.id,
                                borderColor = GrisClaro, selectedBorderColor = Amarillo
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (yaComento) {
                Text(
                    "✅ Ya publicaste una opinión sobre esta área este semestre.",
                    fontSize = 13.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(AmarilloSuave)
                        .padding(12.dp)
                )
            }

            Text("TU OPINIÓN O PROPUESTA DE MEJORA", style = MaterialTheme.typography.labelSmall)
            OutlinedTextField(
                value = comentario,
                // HU2.05: el texto se corta en el carácter 500
                onValueChange = { comentario = it.take(Moderacion.MAX_CARACTERES); error = null },
                placeholder = { Text("Ej. Sería útil tener más tachos de reciclaje cerca de la cafetería...") },
                minLines = 5,
                enabled = !yaComento,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            ContadorCaracteres(comentario.length)

            Row(Modifier.clickable { anonimo = !anonimo }, verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = anonimo, onCheckedChange = { anonimo = it },
                    colors = CheckboxDefaults.colors(checkedColor = Amarillo, checkmarkColor = SobreAcento)
                )
                Column {
                    Text("Mantener mi comentario anónimo", fontSize = 14.sp)
                    Text("Tu nombre no será visible para la comunidad", fontSize = 11.sp, color = GrisTexto)
                }
            }

            Text(
                "📌 Recuerda: un filtro bloquea insultos y datos personales. Las opiniones con 3 reportes se ocultan y la cuenta que acumula 3 opiniones ocultas se suspende.",
                fontSize = 12.sp, color = GrisTexto
            )
        }

        Column(
            Modifier
                .fillMaxWidth()
                .background(Blanco)
                .navigationBarsPadding()
                .padding(16.dp)
        ) {
            if (error != null) {
                Text(error!!, color = Rojo, fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp))
            }
            BotonAmarillo(if (enviando) "Enviando..." else "Enviar comentario", onClick = { publicar() }, habilitado = !yaComento && !enviando)
        }
    }
}
