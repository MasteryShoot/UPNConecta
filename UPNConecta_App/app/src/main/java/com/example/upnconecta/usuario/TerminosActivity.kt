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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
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

/** Cláusula con título en negrita y su texto. */
data class Clausula(val titulo: String, val texto: String)

/**
 * Mismo texto en esta pantalla y en el diálogo del Perfil.
 * Cubre lo que pide el curso: continuidad del servicio, protección de datos con los
 * derechos ARCO (Ley N.° 29733) y las consecuencias del uso indebido de la aplicación.
 */
object TextosPrivacidad {
    const val VERSION = "Versión 2.0 · diciembre de 2026"

    val reglasDeUso = listOf(
        Clausula(
            "Objeto y aceptación",
            "Campus Conecta permite a estudiantes y docentes de universidades habilitadas calificar las áreas de su sede y a sus docentes. Al aceptar estos términos te comprometes a cumplirlos; si no los aceptas, no podrás usar la aplicación."
        ),
        Clausula(
            "Cuenta institucional",
            "Ingresas con tu correo institucional. La cuenta es personal e intransferible: no puedes prestarla ni usar la de otra persona. Eres responsable de lo que se publique con ella."
        ),
        Clausula(
            "Contenido permitido",
            "Tus calificaciones y comentarios deben basarse en experiencias reales dentro de tu universidad. Un filtro automático bloquea antes de publicar los insultos, groserías y datos personales (DNI, celulares o correos), aunque se escriban con números, símbolos o letras separadas."
        ),
        Clausula(
            "Uso indebido y sanciones",
            "Está prohibido publicar contenido ofensivo, discriminatorio o falso, suplantar a otra persona, manipular resultados o extraer información de la app de forma automática. Cualquier miembro puede reportar una publicación: con 3 reportes de personas distintas se oculta. Si a una cuenta le ocultan 3 publicaciones, queda suspendida para publicar y calificar; en casos graves la cuenta puede eliminarse."
        ),
        Clausula(
            "Continuidad del servicio",
            "Para que el servicio no se interrumpa ni se pierda información: los datos se guardan en un servidor en la nube con conexión cifrada (HTTPS); la estructura de la base de datos está versionada, lo que permite restaurarla en un servidor nuevo; y el teléfono guarda una copia de las sedes y de tu historial para que puedas consultar la app sin conexión. Si un cambio afecta tus datos o estos términos, te avisaremos y te pediremos aceptarlos de nuevo."
        ),
        Clausula(
            "Propiedad del contenido",
            "Tus opiniones siguen siendo tuyas. Al publicarlas autorizas que se muestren a la comunidad de tu universidad dentro de la app. Las marcas y fotos de cada universidad pertenecen a sus titulares."
        )
    )

    val privacidad = listOf(
        Clausula(
            "Datos que tratamos y para qué",
            "Tu nombre, correo institucional, universidad, sede, las calificaciones y comentarios que envías y la fecha en que aceptaste estos términos. Solo se usan para que la app funcione y para moderar. Tu contraseña de Microsoft nunca pasa por la app y no usamos tus datos para publicidad."
        ),
        Clausula(
            "Ubicación y notificaciones",
            "La ubicación solo se usa, si das permiso, para ordenar las sedes por cercanía; no se guarda ni se envía al servidor. Las notificaciones de sorteos y novedades se pueden apagar desde el Perfil."
        ),
        Clausula(
            "Cómo protegemos tus datos",
            "Las contraseñas se guardan cifradas (BCrypt), la sesión usa un token que vence en 7 días y la comunicación viaja cifrada. Las opiniones públicas nunca muestran tu correo ni tu código, y si eliges publicar como anónimo tampoco se muestra tu nombre."
        ),
        Clausula(
            "Tus derechos ARCO (Ley N.° 29733)",
            "Acceso: en Perfil › Mis datos ves todo lo que guardamos de ti. Rectificación: ahí mismo puedes corregir tu nombre. Cancelación: puedes eliminar tu cuenta; se borran tus datos y todo lo que publicaste. Oposición: puedes publicar como anónimo, apagar las notificaciones y negar la ubicación sin dejar de usar la app. Las solicitudes desde la app se atienden al instante."
        ),
        Clausula(
            "Conservación y terceros",
            "Conservamos tus datos mientras tu cuenta esté activa. No los vendemos ni los cedemos. Para funcionar usamos servicios de terceros: Render (servidor), Microsoft (inicio de sesión) y Google (mapas y notificaciones)."
        )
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
            Text(TextosPrivacidad.VERSION, color = GrisTexto, fontSize = 12.sp)
            Spacer(Modifier.height(12.dp))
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
private fun Seccion(titulo: String, clausulas: List<Clausula>) {
    Text(titulo, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    Spacer(Modifier.height(8.dp))
    clausulas.forEachIndexed { i, c -> TextoClausula(i + 1, c) }
}

/** "1. Título. Texto..." con el título en negrita. */
@Composable
fun TextoClausula(numero: Int, clausula: Clausula) {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("$numero. ${clausula.titulo}. ") }
            append(clausula.texto)
        },
        fontSize = 13.sp,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}
