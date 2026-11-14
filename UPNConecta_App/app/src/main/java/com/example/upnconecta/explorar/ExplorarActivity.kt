package com.example.upnconecta.explorar

import com.example.upnconecta.data.Catalogo
import android.app.Activity
import android.provider.Settings
import androidx.compose.ui.graphics.toArgb
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.example.upnconecta.data.DatosDemo
import com.example.upnconecta.data.Sede
import com.example.upnconecta.data.sinTildes
import com.example.upnconecta.ui.componentes.BarraNavegacion
import com.example.upnconecta.ui.componentes.ConectaActivity
import com.example.upnconecta.ui.componentes.Etiqueta
import com.example.upnconecta.ui.componentes.ImagenSede
import com.example.upnconecta.ui.componentes.Pestana
import com.example.upnconecta.ui.componentes.TarjetaBlanca
import com.example.upnconecta.ui.theme.Amarillo
import com.example.upnconecta.ui.theme.AmarilloSuave
import com.example.upnconecta.ui.theme.Blanco
import com.example.upnconecta.ui.theme.Fondo
import com.example.upnconecta.ui.theme.GrisClaro
import com.example.upnconecta.ui.theme.GrisTexto
import com.example.upnconecta.ui.theme.Negro
import com.example.upnconecta.ui.theme.pantallaConecta
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.launch

class ExplorarActivity : ConectaActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pantallaConecta {
            PantallaExplorar()
        }
    }
}

/**
 * Ciudades donde la universidad del usuario tiene sedes, con el punto medio de sus campus.
 * Antes era una lista fija con las ciudades de la UPN; ahora sale de las sedes de la API.
 */
private fun ciudadesDe(sedes: List<Sede>): List<Triple<String, LatLng, Float>> =
    sedes.groupBy { it.ciudad }.map { (ciudad, lista) ->
        val centro = LatLng(lista.map { it.latitud }.average(), lista.map { it.longitud }.average())
        Triple(ciudad, centro, if (lista.size > 2) 11f else 13f)
    }

/** Tono del marcador para que tenga el color de la universidad. */
private fun tonoMarcador(): Float {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(Amarillo.toArgb(), hsv)
    return hsv[0]
}

/** Estado del permiso de ubicación, para mostrar el mensaje correcto. */
private enum class PermisoUbicacion { CONCEDIDO, APROXIMADO, SIN_PEDIR, NEGADO_SIEMPRE }

private fun estadoPermiso(context: Context, yaSePidio: Boolean): PermisoUbicacion {
    val fino = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val aproximado = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val actividad = context as? Activity
    return when {
        fino -> PermisoUbicacion.CONCEDIDO
        aproximado -> PermisoUbicacion.APROXIMADO
        // Si ya se pidió y Android no deja volver a preguntar, solo queda ir a Ajustes
        yaSePidio && actividad != null &&
            !actividad.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION) -> PermisoUbicacion.NEGADO_SIEMPRE
        else -> PermisoUbicacion.SIN_PEDIR
    }
}

private fun abrirAjustesDeLaApp(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
    )
}

/** Revisa si en el Manifest se configuró la API key de Google Maps. */
private fun tieneApiKeyMaps(context: Context): Boolean = try {
    val info = context.packageManager.getApplicationInfo(context.packageName, PackageManager.GET_META_DATA)
    !info.metaData?.getString("com.google.android.geo.API_KEY").isNullOrBlank()
} catch (e: Exception) {
    false
}

private fun tienePermisoUbicacion(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

/** Última ubicación conocida del teléfono (sin librerías extra). */
@SuppressLint("MissingPermission")
private fun ultimaUbicacion(context: Context): Location? {
    if (!tienePermisoUbicacion(context)) return null
    val gestor = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    return listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        .mapNotNull { proveedor -> runCatching { gestor.getLastKnownLocation(proveedor) }.getOrNull() }
        .maxByOrNull { it.time }
}

/** Pide una ubicación actual cuando no hay una guardada (por ejemplo, la primera vez). */
@SuppressLint("MissingPermission")
private fun pedirUbicacionActual(context: Context, alRecibir: (Location) -> Unit) {
    if (!tienePermisoUbicacion(context)) return
    val gestor = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val proveedor = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        .firstOrNull { gestor.isProviderEnabled(it) } ?: return
    LocationManagerCompat.getCurrentLocation(
        gestor, proveedor, null as android.os.CancellationSignal?, ContextCompat.getMainExecutor(context),
        androidx.core.util.Consumer<Location?> { ubicacion -> if (ubicacion != null) alRecibir(ubicacion) }
    )
}

private fun distanciaKm(desde: Location, sede: Sede): Float {
    val resultado = FloatArray(1)
    Location.distanceBetween(desde.latitude, desde.longitude, sede.latitud, sede.longitud, resultado)
    return resultado[0] / 1000f
}

/** Abre la app de Google Maps con la ruta hacia la sede (no necesita API key). */
private fun abrirComoLlegar(context: Context, sede: Sede) {
    val uri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${sede.latitud},${sede.longitud}")
    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
}

@Composable
fun PantallaExplorar() {
    val context = LocalContext.current
    val alcance = rememberCoroutineScope()
    val hayApiKey = remember { tieneApiKeyMaps(context) }

    var permiso by remember { mutableStateOf(tienePermisoUbicacion(context)) }
    var yaSePidio by remember { mutableStateOf(false) }
    var estado by remember { mutableStateOf(estadoPermiso(context, false)) }
    var miUbicacion by remember { mutableStateOf(ultimaUbicacion(context)) }
    var busqueda by remember { mutableStateOf("") }
    val ciudades = ciudadesDe(Catalogo.sedes)
    val tono = tonoMarcador()

    // Se piden los dos permisos: Android deja que la persona elija ubicación precisa o aproximada
    val pedirPermiso = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { resultado ->
        yaSePidio = true
        permiso = resultado.values.any { it }
        estado = estadoPermiso(context, true)
        if (permiso) {
            miUbicacion = ultimaUbicacion(context)
            pedirUbicacionActual(context) { miUbicacion = it }
        }
    }

    fun solicitarUbicacion() {
        if (estado == PermisoUbicacion.NEGADO_SIEMPRE) {
            abrirAjustesDeLaApp(context)
        } else {
            pedirPermiso.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }
    }

    // Si ya había permiso pero no hay ubicación guardada, se pide una al abrir la pantalla
    LaunchedEffect(Unit) {
        if (permiso && miUbicacion == null) pedirUbicacionActual(context) { miUbicacion = it }
    }

    val camara = rememberCameraPositionState {
        val inicio = ciudades.firstOrNull() ?: Triple("Lima", LatLng(-12.06, -77.03), 10.5f)
        position = CameraPosition.fromLatLngZoom(inicio.second, inicio.third)
    }

    fun centrar(destino: LatLng, zoom: Float) {
        alcance.launch { camara.animate(CameraUpdateFactory.newLatLngZoom(destino, zoom), 800) }
    }

    val ubicacion = miUbicacion
    val sedes = Catalogo.sedes
        .filter {
            it.nombre.sinTildes().contains(busqueda.sinTildes()) ||
                it.ciudad.sinTildes().contains(busqueda.sinTildes())
        }
        .let { lista -> if (ubicacion != null) lista.sortedBy { distanciaKm(ubicacion, it) } else lista }

    Scaffold(
        containerColor = Fondo,
        bottomBar = { BarraNavegacion(Pestana.EXPLORAR) }
    ) { espacio ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = espacio.calculateTopPadding() + 8.dp,
                bottom = espacio.calculateBottomPadding() + 16.dp,
                start = 16.dp, end = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Explorar sedes", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Ubica los campus de ${Catalogo.universidad.siglas} y encuentra el más cercano",
                    color = GrisTexto, fontSize = 14.sp
                )
            }

            // Se explica para qué se usa la ubicación antes de pedirla (privacidad)
            if (estado != PermisoUbicacion.CONCEDIDO) {
                item {
                    AvisoUbicacion(estado) { solicitarUbicacion() }
                }
            }

            item {
                OutlinedTextField(
                    value = busqueda,
                    onValueChange = { busqueda = it },
                    placeholder = { Text("Buscar sede o ciudad") },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(26.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Amarillo, unfocusedBorderColor = GrisClaro,
                        focusedContainerColor = Blanco, unfocusedContainerColor = Blanco
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Mapa de Google con un marcador por sede
            item {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                        .clip(RoundedCornerShape(18.dp))
                ) {
                    if (hayApiKey) {
                        GoogleMap(
                            modifier = Modifier.fillMaxSize(),
                            cameraPositionState = camara,
                            properties = MapProperties(isMyLocationEnabled = permiso),
                            uiSettings = MapUiSettings(zoomControlsEnabled = false, myLocationButtonEnabled = permiso)
                        ) {
                            Catalogo.sedes.forEach { sede ->
                                key(sede.id) {
                                    val estado = remember { MarkerState(position = LatLng(sede.latitud, sede.longitud)) }
                                    Marker(
                                        state = estado,
                                        title = sede.titulo,
                                        snippet = sede.direccion,
                                        icon = BitmapDescriptorFactory.defaultMarker(tono)
                                    )
                                }
                            }
                        }
                    } else {
                        MapaSinConfigurar()
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ciudades) { (nombre, centro, zoom) ->
                        AssistChip(
                            onClick = { centrar(centro, zoom) },
                            label = { Text(nombre) },
                            leadingIcon = { Icon(Icons.Filled.Map, null, modifier = Modifier.size(18.dp)) },
                            colors = AssistChipDefaults.assistChipColors(containerColor = Blanco)
                        )
                    }
                    item {
                        AssistChip(
                            onClick = {
                                if (permiso) {
                                    miUbicacion = ultimaUbicacion(context)
                                    miUbicacion?.let { centrar(LatLng(it.latitude, it.longitude), 13f) }
                                    pedirUbicacionActual(context) {
                                        miUbicacion = it
                                        centrar(LatLng(it.latitude, it.longitude), 13f)
                                    }
                                } else {
                                    solicitarUbicacion()
                                }
                            },
                            label = { Text(if (permiso) "Mi ubicación" else "Activar ubicación") },
                            leadingIcon = { Icon(Icons.Filled.MyLocation, null, modifier = Modifier.size(18.dp)) },
                            colors = AssistChipDefaults.assistChipColors(containerColor = AmarilloSuave)
                        )
                    }
                }
            }

            item {
                Text(
                    if (ubicacion != null) "Sedes cercanas a ti" else "Todas las sedes",
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold
                )
            }

            items(sedes) { sede ->
                TarjetaUbicacionSede(
                    sede = sede,
                    distancia = ubicacion?.let { distanciaKm(it, sede) },
                    onVerMapa = { centrar(LatLng(sede.latitud, sede.longitud), 16f) },
                    onComoLlegar = { abrirComoLlegar(context, sede) }
                )
            }
        }
    }
}

/** Explica por qué se pide la ubicación y qué pasa con ella. */
@Composable
private fun AvisoUbicacion(estado: PermisoUbicacion, onActivar: () -> Unit) {
    val (titulo, texto, boton) = when (estado) {
        PermisoUbicacion.APROXIMADO -> Triple(
            "Usando tu ubicación aproximada",
            "Las distancias pueden variar unos cientos de metros. Si quieres más precisión, cámbiala a precisa.",
            "Cambiar a precisa"
        )
        PermisoUbicacion.NEGADO_SIEMPRE -> Triple(
            "La ubicación está desactivada",
            "Rechazaste el permiso. Si quieres ver las sedes más cercanas, actívalo desde los ajustes del teléfono.",
            "Abrir ajustes"
        )
        else -> Triple(
            "¿Qué sede te queda más cerca?",
            "Usamos tu ubicación solo en esta pantalla para ordenar las sedes por distancia. No la guardamos ni la enviamos al servidor.",
            "Activar ubicación"
        )
    }
    TarjetaBlanca(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Text(titulo, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(Modifier.height(4.dp))
            Text(texto, color = GrisTexto, fontSize = 12.sp)
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = onActivar) {
                Icon(Icons.Filled.MyLocation, null, tint = Negro, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(boton, color = Negro, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun MapaSinConfigurar() {
    Column(
        Modifier
            .fillMaxSize()
            .background(AmarilloSuave)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("🗺️", fontSize = 40.sp)
        Text("Mapa pendiente de configurar", fontWeight = FontWeight.Bold)
        Text(
            "Agrega MAPS_API_KEY en local.properties para ver el mapa. " +
                "Mientras tanto, usa \"Cómo llegar\" para abrir Google Maps.",
            color = GrisTexto, fontSize = 12.sp
        )
    }
}

@Composable
private fun TarjetaUbicacionSede(
    sede: Sede,
    distancia: Float?,
    onVerMapa: () -> Unit,
    onComoLlegar: () -> Unit
) {
    TarjetaBlanca(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ImagenSede(
                    sede, Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(sede.titulo, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(sede.direccion, color = GrisTexto, fontSize = 12.sp)
                    Text(sede.ciudad, color = GrisTexto, fontSize = 12.sp)
                }
                if (distancia != null) {
                    Etiqueta(if (distancia < 1f) "%.0f m".format(distancia * 1000) else "%.1f km".format(distancia))
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onVerMapa, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Map, null, tint = Negro, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ver en mapa", color = Negro, fontSize = 13.sp)
                }
                OutlinedButton(onClick = onComoLlegar, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Directions, null, tint = Negro, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Cómo llegar", color = Negro, fontSize = 13.sp)
                }
            }
        }
    }
}
