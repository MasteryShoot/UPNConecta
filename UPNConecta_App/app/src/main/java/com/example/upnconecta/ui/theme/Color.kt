package com.example.upnconecta.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/**
 * Color de acento de la universidad del usuario (T3). Antes "Amarillo" era una constante;
 * ahora cambia según la universidad (rojo para la UPC, naranja para la Universidad de Lima...)
 * y, como es un estado de Compose, todas las pantallas se repintan solas al cambiarlo.
 */
object Acento {
    var color by mutableStateOf(Color(0xFFFFD100))
        private set

    fun cambiar(argb: Long) {
        color = Color(argb)
    }
}

// Se mantiene el nombre "Amarillo" para no tocar cada pantalla del prototipo
val Amarillo: Color get() = Acento.color

/** Texto que va encima del acento: negro sobre colores claros y blanco sobre los oscuros. */
val SobreAcento: Color
    get() = if (contraste(Acento.color, Color(0xFF16161A)) >= contraste(Acento.color, Color.White)) {
        Color(0xFF16161A)
    } else {
        Color.White
    }

private fun contraste(a: Color, b: Color): Float {
    val (claro, oscuro) = listOf(a.luminance(), b.luminance()).sortedDescending()
    return (claro + 0.05f) / (oscuro + 0.05f)
}

// Paleta de Campus Conecta (tomada del prototipo en Figma de la PC 04)
// Fondo suave del acento (antes era un amarillo pálido fijo)
val AmarilloSuave: Color get() = lerp(Color.White, Acento.color, 0.22f)
val Negro = Color(0xFF16161A)
val NegroSuave = Color(0xFF2A2A30)
val Fondo = Color(0xFFF4F5F7)
val Blanco = Color(0xFFFFFFFF)
val GrisTexto = Color(0xFF6B7280)
val GrisClaro = Color(0xFFE5E7EB)

// Colores de estado para los puntajes
val Verde = Color(0xFF16A34A)
val VerdeSuave = Color(0xFFDCFCE7)
val Naranja = Color(0xFFF59E0B)
val NaranjaSuave = Color(0xFFFEF3C7)
val Rojo = Color(0xFFDC2626)
val RojoSuave = Color(0xFFFEE2E2)
val Azul = Color(0xFF2563EB)
