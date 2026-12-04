package com.example.upnconecta.usuario

import com.example.upnconecta.ui.theme.SobreAcento
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.upnconecta.data.remote.Notificaciones
import com.example.upnconecta.data.Catalogo
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Switch
import com.example.upnconecta.data.local.HistorialDb
import com.example.upnconecta.data.Ajustes
import android.content.Intent
import android.os.Bundle
import androidx.compose.runtime.key
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.upnconecta.data.DatosDemo
import com.example.upnconecta.data.ComunidadRepositorio
import com.example.upnconecta.data.Moderacion
import com.example.upnconecta.data.remote.MisDatosApi
import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.example.upnconecta.data.MiEvaluacion
import com.example.upnconecta.data.Preferencias
import com.example.upnconecta.data.Roles
import com.example.upnconecta.sede.ElegirSedeActivity
import com.example.upnconecta.ui.componentes.Avatar
import com.example.upnconecta.ui.componentes.BarraNavegacion
import com.example.upnconecta.ui.componentes.ConectaActivity
import com.example.upnconecta.ui.componentes.Etiqueta
import com.example.upnconecta.ui.componentes.EstrellasPuntaje
import com.example.upnconecta.ui.componentes.Pestana
import com.example.upnconecta.ui.componentes.TarjetaBlanca
import com.example.upnconecta.ui.componentes.abrir
import com.example.upnconecta.ui.theme.Amarillo
import com.example.upnconecta.ui.theme.AmarilloSuave
import com.example.upnconecta.ui.theme.Blanco
import com.example.upnconecta.ui.theme.Fondo
import com.example.upnconecta.ui.theme.GrisClaro
import com.example.upnconecta.ui.theme.GrisTexto
import com.example.upnconecta.ui.theme.Negro
import com.example.upnconecta.ui.theme.Rojo
import com.example.upnconecta.ui.theme.pantallaConecta

class PerfilActivity : ConectaActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pantallaConecta(barraOscura = true) {
            // key(): al volver a la pantalla se vuelve a leer SharedPreferences
            key(refresco.intValue) {
                PantallaPerfil(refresco.intValue)
            }
        }
    }
}

private data class Insignia(val emoji: String, val titulo: String, val detalle: String, val obtenida: Boolean)

@Composable
fun PantallaPerfil(refresco: Int) {
    val context = LocalContext.current
    val preferencias = remember { Preferencias(context) }
    val usuario = preferencias.usuarioActual() ?: return
    var menu by remember { mutableStateOf(false) }
    var verTerminos by remember { mutableStateOf(false) }

    val ajustes = remember { Ajustes(context, usuario.correo) }
    var anonimoPorDefecto by remember { mutableStateOf(ajustes.anonimoPorDefecto) }
    var avisoSorteos by remember { mutableStateOf(ajustes.avisoSorteos) }
    var notificaciones by remember {
        mutableStateOf(ajustes.notificaciones && Notificaciones.tienePermiso(context))
    }
    // Si el permiso está negado, el interruptor lleva a los ajustes del teléfono
    val pedirPermisoAvisos = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        notificaciones = concedido
        ajustes.notificaciones = concedido
        Notificaciones.actualizarTemas(context, Catalogo.universidad.siglas, preferencias.sedeActual(), concedido)
    }

    // El historial sale de SQLite, así se ve aunque no haya conexión
    val evaluaciones = remember(refresco) { HistorialDb(context).historial(usuario.correo) }
    val comentarios = preferencias.totalComentariosUsuario()
    val sorteos = preferencias.totalSorteosInscritos()
    val evaluoSostenibilidad = Catalogo.sedes.any { preferencias.yaEvaluoArea(it.id, "sostenibilidad") }

    val insignias = listOf(
        Insignia("🌟", "Primera evaluación", "Tu primer aporte", evaluaciones.isNotEmpty()),
        Insignia("🧐", "Crítico frecuente", "5 o más evaluaciones", evaluaciones.size >= 5),
        Insignia("♻️", "Eco-guardián", "Evaluaste sostenibilidad", evaluoSostenibilidad),
        Insignia("💬", "Voz del campus", "Publicaste una opinión", comentarios > 0)
    )

    // Derechos ARCO
    val alcance = rememberCoroutineScope()
    val comunidad = remember { ComunidadRepositorio() }
    var misDatos by remember { mutableStateOf<MisDatosApi?>(null) }
    var editarNombre by remember { mutableStateOf(false) }
    var confirmarBorrado by remember { mutableStateOf(false) }
    var procesando by remember { mutableStateOf(false) }

    fun avisar(texto: String?) = Toast.makeText(context, texto ?: "No se pudo completar", Toast.LENGTH_LONG).show()

    fun cerrarSesion() {
        preferencias.cerrarSesion()
        context.abrir(LoginActivity::class.java) {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
    }

    Scaffold(
        containerColor = Fondo,
        bottomBar = { BarraNavegacion(Pestana.PERFIL) }
    ) { espacio ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = espacio.calculateBottomPadding() + 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Cabecera negra
            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(Negro)
                        .statusBarsPadding()
                        .padding(20.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Mi Perfil", color = Amarillo, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Box {
                            IconButton(onClick = { menu = true }) {
                                Icon(Icons.Filled.Settings, "Ajustes", tint = Blanco)
                            }
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = Blanco) {
                                DropdownMenuItem(
                                    text = { Text("Cambiar de sede") },
                                    onClick = { menu = false; context.abrir(ElegirSedeActivity::class.java) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Términos y condiciones") },
                                    onClick = { menu = false; verTerminos = true }
                                )
                                DropdownMenuItem(
                                    text = { Text("Cerrar sesión", color = Rojo) },
                                    onClick = { menu = false; cerrarSesion() }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(usuario.nombre, 64.dp, Amarillo)
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(usuario.nombre, color = Blanco, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text(
                                (if (usuario.rol == Roles.ALUMNO) "Código ${usuario.codigo} · " else "") +
                                    "Sede ${Catalogo.sede(usuario.sedeId).nombre}",
                                color = GrisClaro, fontSize = 12.sp
                            )
                            Spacer(Modifier.height(4.dp))
                            Etiqueta(usuario.rol)
                        }
                    }
                }
            }

            // Estadísticas
            item {
                Row(
                    Modifier.padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Estadistica(evaluaciones.size.toString(), "Evaluaciones", Modifier.weight(1f))
                    Estadistica(comentarios.toString(), "Opiniones", Modifier.weight(1f))
                    Estadistica(sorteos.toString(), "Sorteos", Modifier.weight(1f))
                }
            }

            item { Titulo("Insignias obtenidas") }
            item {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    insignias.chunked(2).forEach { fila ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            fila.forEach { TarjetaInsignia(it, Modifier.weight(1f)) }
                        }
                    }
                }
            }

            item { Titulo("Mis calificaciones recientes") }
            if (evaluaciones.isEmpty()) {
                item {
                    Text(
                        "Aún no has calificado. ¡Empieza por un área de tu sede! 🚀",
                        color = GrisTexto, fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
            items(evaluaciones.take(6)) { FilaEvaluacion(it) }

            // Ajustes guardados en SharedPreferences (archivo upn_conecta_ajustes)
            item { Titulo("Ajustes") }
            item {
                TarjetaBlanca(
                    Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                ) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                        FilaAjuste("Publicar como anónimo por defecto", anonimoPorDefecto) {
                            anonimoPorDefecto = it
                            ajustes.anonimoPorDefecto = it
                        }
                        if (Notificaciones.disponible) {
                            FilaAjuste("Recibir notificaciones de sorteos y novedades", notificaciones) { activar ->
                                if (activar && !Notificaciones.tienePermiso(context) &&
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                ) {
                                    pedirPermisoAvisos.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    notificaciones = activar
                                    ajustes.notificaciones = activar
                                    Notificaciones.actualizarTemas(
                                        context, Catalogo.universidad.siglas, preferencias.sedeActual(), activar
                                    )
                                }
                            }
                        }
                        FilaAjuste("Mostrar aviso de sorteos en el inicio", avisoSorteos) {
                            avisoSorteos = it
                            ajustes.avisoSorteos = it
                        }
                        Text(
                            "Ingreso con " + if (ajustes.metodoIngreso == Ajustes.METODO_MICROSOFT)
                                "cuenta Microsoft 365" else "correo y contraseña",
                            color = GrisTexto, fontSize = 11.sp,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }

            // Ley N.° 29733: la persona ejerce sus derechos desde la app, sin trámites
            item { Titulo("Privacidad y mis datos") }
            item {
                TarjetaBlanca(
                    Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Derechos ARCO: acceso, rectificación, cancelación y oposición.",
                            color = GrisTexto, fontSize = 12.sp
                        )
                        TextButton(enabled = !procesando, onClick = {
                            procesando = true
                            alcance.launch {
                                comunidad.misDatos().fold(onSuccess = { misDatos = it }, onFailure = { avisar(it.message) })
                                procesando = false
                            }
                        }) { Text("🔍  Ver mis datos (acceso)", color = Negro, fontWeight = FontWeight.SemiBold) }
                        TextButton(onClick = { editarNombre = true }) {
                            Text("✏️  Corregir mi nombre (rectificación)", color = Negro, fontWeight = FontWeight.SemiBold)
                        }
                        TextButton(onClick = { confirmarBorrado = true }) {
                            Text("🗑️  Eliminar mi cuenta (cancelación)", color = Rojo, fontWeight = FontWeight.SemiBold)
                        }
                        Text(
                            "Oposición: publica como anónimo y apaga las notificaciones en Ajustes.",
                            color = GrisTexto, fontSize = 11.sp
                        )
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { cerrarSesion() },
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, null, tint = Rojo, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Cerrar sesión", color = Rojo, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (verTerminos) {
        DialogoTerminos(onAceptar = { verTerminos = false }, onCerrar = { verTerminos = false })
    }

    misDatos?.let { datos -> DialogoMisDatos(datos) { misDatos = null } }

    if (editarNombre) {
        var nombre by remember { mutableStateOf(usuario.nombre) }
        var error by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { editarNombre = false },
            containerColor = Blanco,
            title = { Text("Corregir mi nombre") },
            text = {
                Column {
                    OutlinedTextField(value = nombre, onValueChange = { nombre = it.take(100); error = null }, singleLine = true)
                    error?.let { Text(it, color = Rojo, fontSize = 12.sp) }
                }
            },
            confirmButton = {
                TextButton(enabled = !procesando, onClick = {
                    error = when {
                        nombre.trim().length < 3 -> "Escribe tu nombre completo"
                        Moderacion.esOfensivo(nombre) -> "El nombre no puede contener lenguaje ofensivo"
                        else -> null
                    }
                    if (error != null) return@TextButton
                    procesando = true
                    alcance.launch {
                        comunidad.rectificarNombre(nombre).fold(
                            onSuccess = { cuenta ->
                                preferencias.guardarCuenta(cuenta.nombreCompleto, cuenta.correo, cuenta.sedeCodigo)
                                editarNombre = false
                                avisar("Nombre actualizado")
                                (context as? ConectaActivity)?.refresco?.let { it.intValue++ }
                            },
                            onFailure = { error = it.message }
                        )
                        procesando = false
                    }
                }) { Text("Guardar", color = Negro, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { editarNombre = false }) { Text("Cancelar", color = GrisTexto) } }
        )
    }

    if (confirmarBorrado) {
        AlertDialog(
            onDismissRequest = { confirmarBorrado = false },
            containerColor = Blanco,
            title = { Text("¿Eliminar tu cuenta?") },
            text = {
                Text(
                    "Se borrarán tu cuenta, tus calificaciones, reseñas, sugerencias e inscripciones, " +
                        "en el servidor y en este teléfono. Esta acción no se puede deshacer.",
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(enabled = !procesando, onClick = {
                    procesando = true
                    alcance.launch {
                        comunidad.eliminarCuenta().fold(
                            onSuccess = { mensaje ->
                                HistorialDb(context).borrarDatosDe(usuario.correo)
                                Ajustes(context, usuario.correo).borrar()
                                preferencias.borrarDatosDe(usuario.correo)
                                avisar(mensaje)
                                context.abrir(LoginActivity::class.java) {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                                }
                            },
                            onFailure = { avisar(it.message); procesando = false }
                        )
                    }
                }) { Text("Sí, eliminar", color = Rojo, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { confirmarBorrado = false }) { Text("Cancelar", color = GrisTexto) } }
        )
    }
}

/** Derecho de acceso: muestra todo lo que la API guarda de la persona. */
@Composable
private fun DialogoMisDatos(datos: MisDatosApi, onCerrar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = Blanco,
        title = { Text("Mis datos en Campus Conecta") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val c = datos.cuenta
                Text("Nombre: ${c.nombreCompleto}", fontSize = 13.sp)
                Text("Correo: ${c.correo}", fontSize = 13.sp)
                Text("Código: ${c.codigo} · Rol: ${c.rol.lowercase()}", fontSize = 13.sp)
                Text("Universidad: ${c.universidad} · Sede: ${c.sedeCodigo?.let { cod -> Catalogo.sedes.firstOrNull { it.id == cod }?.nombre ?: cod } ?: "sin elegir"}", fontSize = 13.sp)
                Text("Ingreso con: ${if (c.proveedor == "MICROSOFT") "Microsoft 365" else "correo y contraseña"}", fontSize = 13.sp)
                Text("Términos aceptados: ${datos.terminosAceptadosEl?.take(16)?.replace("T", " ") ?: "no"}", fontSize = 13.sp)
                if (datos.suspendido) {
                    Text("Cuenta suspendida para publicar por uso indebido.", color = Rojo, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Evaluaciones de áreas: ${datos.evaluacionesDeAreas} · de docentes: ${datos.evaluacionesDeDocentes}\n" +
                        "Sugerencias: ${datos.sugerencias} · Reportes enviados: ${datos.reportesEnviados} · Sorteos: ${datos.sorteosInscritos}",
                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold
                )
                datos.detalle.forEach { Text("• $it", fontSize = 12.sp, color = GrisTexto) }
                Spacer(Modifier.height(6.dp))
                Text("La ubicación no se guarda en el servidor. Tu contraseña está cifrada y no se muestra.", fontSize = 11.sp, color = GrisTexto)
            }
        },
        confirmButton = { TextButton(onClick = onCerrar) { Text("Cerrar", color = Negro, fontWeight = FontWeight.Bold) } }
    )
}

@Composable
private fun Titulo(texto: String) {
    Text(
        texto, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun Estadistica(valor: String, texto: String, modifier: Modifier) {
    TarjetaBlanca(modifier) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(valor, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(texto, color = GrisTexto, fontSize = 11.sp)
        }
    }
}

@Composable
private fun TarjetaInsignia(insignia: Insignia, modifier: Modifier) {
    TarjetaBlanca(modifier) {
        Row(
            Modifier
                .padding(12.dp)
                .alpha(if (insignia.obtenida) 1f else 0.4f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (insignia.obtenida) Amarillo else GrisClaro),
                contentAlignment = Alignment.Center
            ) { Text(insignia.emoji, fontSize = 18.sp) }
            Spacer(Modifier.width(8.dp))
            Column {
                Text(insignia.titulo, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(if (insignia.obtenida) insignia.detalle else "🔒 Bloqueada", color = GrisTexto, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun FilaEvaluacion(evaluacion: MiEvaluacion) {
    TarjetaBlanca(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(evaluacion.titulo, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(evaluacion.subtitulo, color = GrisTexto, fontSize = 12.sp)
                Text(Preferencias.fechaRelativa(evaluacion.fecha), color = GrisTexto, fontSize = 11.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                EstrellasPuntaje(evaluacion.promedio, 14.dp)
                Text(
                    "%.1f".format(evaluacion.promedio), fontWeight = FontWeight.Bold, fontSize = 12.sp,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(AmarilloSuave)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun FilaAjuste(texto: String, activo: Boolean, alCambiar: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(texto, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = activo, onCheckedChange = alCambiar,
            colors = SwitchDefaults.colors(checkedThumbColor = SobreAcento, checkedTrackColor = Amarillo)
        )
    }
}
