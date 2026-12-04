package com.example.upnconecta.data

/**
 * Sede (campus) de una universidad. [imagen] es el nombre del drawable con su foto;
 * las sedes que todavía no tienen foto muestran un recuadro con el color de su universidad.
 */
data class Sede(
    val id: String,
    val nombre: String,
    val ciudad: String,
    val direccion: String,
    val latitud: Double,
    val longitud: Double,
    val imagen: String,
    val universidad: String = "UPN"
) {
    /** Nombre como se muestra en pantalla: "UPN Los Olivos", "UTP Lima Norte"... */
    val titulo: String
        get() = "$universidad $nombre"
}

/** Universidad del usuario. El color se usa como acento en toda la app. */
data class Universidad(
    val siglas: String,
    val nombre: String,
    val color: Long
) {
    companion object {
        // Mientras nadie inicia sesión la app usa el índigo de Campus Conecta
        val PREDETERMINADA = Universidad("UPN", "Universidad Privada del Norte", 0xFF4F46E5)

        /** "#E30613" -> 0xFFE30613 */
        fun colorDeTexto(hex: String?): Long =
            hex?.removePrefix("#")?.toLongOrNull(16)?.let { 0xFF000000 or it } ?: PREDETERMINADA.color
    }
}

/**
 * Área evaluable de una sede (HU2.02 - HU2.04 y HU5.01).
 * Cada área se califica por criterios con una escala de 1 a 5 estrellas.
 */
data class Area(
    val id: String,
    val nombre: String,
    val categoria: String,
    val descripcion: String,
    val criterios: List<String>
)

/** Docente que puede ser evaluado por los alumnos (Epic 3). */
data class Docente(
    val codigo: String,
    val nombre: String,
    val curso: String,
    val facultad: String,
    val sedeId: String
)

/** Opinión escrita por un usuario sobre un área o un docente. */
data class Opinion(
    val autor: String,
    val rol: String,
    val texto: String,
    val puntaje: Int,
    val etiqueta: String,
    val fecha: String,
    // id y tipo (RESENA, SUGERENCIA o DOCENTE) permiten reportarla (HU7.01)
    val id: Int = 0,
    val tipo: String = "",
    val propia: Boolean = false
)

/**
 * Resultado consolidado de un área de una sede en el ciclo actual (calculado por la API).
 * [promedioAlumnos] o [promedioDocentes] son null si ese grupo todavía no votó.
 */
data class ResumenArea(
    val promedioCriterios: List<Float>,
    val promedioAlumnos: Float?,
    val promedioDocentes: Float?,
    val totalEvaluaciones: Int,
    val alertasReciclaje: Int = 0
) {
    val promedioGeneral: Float
        get() = if (promedioCriterios.isEmpty()) 0f else promedioCriterios.average().toFloat()

    val sinDatos: Boolean
        get() = totalEvaluaciones == 0
}

/** Usuario registrado en el dispositivo. */
data class Usuario(
    val nombre: String,
    val correo: String,
    val sedeId: String
) {
    val rol: String
        get() = Roles.rolDeCorreo(correo) ?: Roles.ALUMNO

    val codigo: String
        get() = correo.substringBefore("@").uppercase()

    val primerNombre: String
        get() = nombre.trim().substringBefore(" ")
}

object Roles {
    const val ALUMNO = "Alumno"
    const val DOCENTE = "Docente"

    // Los alumnos usan su código como correo. Es la misma regla que aplica el backend:
    // UPN N00329320 | UPC u202312345 | UTP U20231234 | Universidad de Lima 20231234
    private val codigosAlumno = listOf(
        Regex("^N\\d{8}$"),
        Regex("^U\\d{6,}$"),
        Regex("^\\d{8}$")
    )

    /**
     * RN02: el rol se deduce del correo. Solo sirve para mostrarlo en pantalla;
     * quien decide si el dominio es institucional es el backend (RN01).
     * Devuelve null si ni siquiera parece un correo.
     */
    fun rolDeCorreo(correo: String): String? {
        val limpio = correo.trim()
        val usuario = limpio.substringBefore("@", "")
        if (usuario.isBlank() || !limpio.substringAfter("@").contains(".")) return null
        return if (codigosAlumno.any { it.matches(usuario.uppercase()) }) ALUMNO else DOCENTE
    }
}
