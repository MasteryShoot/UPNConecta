package com.example.upnconecta.usuario

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.upnconecta.data.Catalogo
import com.example.upnconecta.data.CuentaRepositorio
import com.example.upnconecta.data.Preferencias
import com.example.upnconecta.inicio.HomeActivity
import com.example.upnconecta.sede.ElegirSedeActivity
import com.example.upnconecta.ui.componentes.BotonAmarillo
import com.example.upnconecta.ui.theme.Amarillo
import com.example.upnconecta.ui.theme.Blanco
import com.example.upnconecta.ui.theme.Fondo
import com.example.upnconecta.ui.theme.GrisTexto
import com.example.upnconecta.ui.theme.Rojo
import com.example.upnconecta.ui.theme.SobreAcento
import com.example.upnconecta.ui.theme.pantallaConecta
import kotlinx.coroutines.launch

/**
 * Términos y Condiciones y Política de Privacidad.
 *
 * Como ya no hay formulario de registro, este es el momento en que la persona acepta
 * las reglas: aparece la primera vez que entra y no deja pasar sin aceptar.
 * La aceptación se guarda en el backend (con fecha) y en el teléfono.
 */
class TerminosActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pantallaConecta { PantallaTerminos() }
    }
}

/** Mismo texto en esta pantalla y en el diálogo del Perfil. */
object TextosPrivacidad {
    val reglasDeUso = listOf(
        "Usarás Campus Conecta de forma respetuosa. Tus calificaciones deben basarse en experiencias reales dentro de tu universidad.",
        "No se permite contenido ofensivo, información falsa ni datos personales de terceros. Lo que incumpla estas reglas puede ocultarse o eliminarse.",
        "Puedes opinar de forma anónima: tu nombre no se muestra a nadie, pero la cuenta queda registrada para poder moderar.",
        "No usarás cuentas ajenas ni intentarás manipular los resultados. Si incumples las reglas varias veces, la cuenta puede suspenderse hasta por 7 días."
    )

    val privacidad = listOf(
        "Qué datos usamos: tu nombre, tu correo institucional, tu universidad, tu sede y las calificaciones que envías. Tu contraseña de Microsoft nunca pasa por la app.",
        "Ubicación: solo se usa, si das permiso, para mostrarte en el mapa las sedes más cercanas. No la guardamos ni la enviamos al servidor.",
        "Notificaciones: si las activas, te avisamos de sorteos y novedades de tu sede. Puedes desactivarlas cuando quieras desde el Perfil o desde los ajustes del teléfono.",
        "Dónde se guardan: tus calificaciones viajan cifradas (HTTPS) a nuestro servidor. En el teléfono solo queda tu historial y una copia de las sedes para usar la app sin conexión.",
        "Tus derechos (Ley N.° 29733 de Protección de Datos Personales): puedes pedir ver, corregir o eliminar tus datos escribiendo al equipo del proyecto. No usamos tus datos para publicidad."
    )
}

@Composable
fun PantallaTerminos() {
    val context = LocalContext.current
    val preferencias = remember { Preferencias(context) }
    val alcance = rememberCoroutineScope()
    var acepto by remember { mutableStateOf(false) }
    var enviando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun salir() {
        // Sin aceptar no se puede usar la app: se cierra la sesión y vuelve al Login
        preferencias.cerrarSesion()
        context.startActivity(
            Intent(context, LoginActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        (context as? Activity)?.finish()
    }

    fun aceptar() {
        if (!acepto || enviando) return
        enviando = true
        error = null
        alcance.launch {
            CuentaRepositorio().aceptarTerminos().fold(
                onSuccess = { cuenta ->
                    preferencias.marcarTerminos(cuenta.correo, true)
                    val destino = if (preferencias.tieneSede()) HomeActivity::class.java else ElegirSedeActivity::class.java
                    context.startActivity(
                        Intent(context, destino)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    )
                    (context as? Activity)?.finish()
                },
                onFailure = { error = it.message }
            )
            enviando = false
        }
    }

    BackHandler { salir() }

    Column(
        Modifier
            .fillMaxSize()
            .background(Fondo)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            Text("Antes de empezar", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Bienvenido(a) a Campus Conecta · ${Catalogo.universidad.siglas}",
                color = GrisTexto, fontSize = 14.sp
            )
            Spacer(Modifier.height(20.dp))
            Seccion("Términos y Condiciones", TextosPrivacidad.reglasDeUso)
            Spacer(Modifier.height(12.dp))
            Seccion("Política de Privacidad", TextosPrivacidad.privacidad)
        }

        Column(
            Modifier
                .fillMaxWidth()
                .background(Blanco)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { acepto = !acepto }
            ) {
                Checkbox(
                    checked = acepto,
                    onCheckedChange = { acepto = it },
                    colors = CheckboxDefaults.colors(checkedColor = Amarillo, checkmarkColor = SobreAcento)
                )
                Text("Leí y acepto los Términos y Condiciones y la Política de Privacidad", fontSize = 13.sp)
            }
            error?.let { Text(it, color = Rojo, fontSize = 13.sp) }
            BotonAmarillo(
                if (enviando) "Guardando..." else "Aceptar y continuar",
                onClick = { aceptar() },
                habilitado = acepto && !enviando
            )
            TextButton(onClick = { salir() }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("No acepto, salir", color = GrisTexto)
            }
        }
    }
}

@Composable
private fun Seccion(titulo: String, puntos: List<String>) {
    Text(titulo, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    Spacer(Modifier.height(8.dp))
    puntos.forEachIndexed { i, punto ->
        Text("${i + 1}. $punto", fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp))
    }
}
