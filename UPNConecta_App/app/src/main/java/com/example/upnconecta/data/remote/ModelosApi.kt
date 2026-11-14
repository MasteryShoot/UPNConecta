package com.example.upnconecta.data.remote

/*
 * Modelos que viajan en JSON entre la app y el backend (Spring Boot).
 * Gson los convierte automáticamente; los nombres deben coincidir con la API.
 */

data class CriterioApi(
    val idCriterio: Int,
    val area: String,
    val nombre: String
)

data class CalificacionApi(
    val idCriterio: Int,
    val puntaje: Int,
    val nombre: String? = null
)

/** Cuerpo del POST y del PUT de /resenas. El autor lo saca el backend del token. */
data class ResenaRequest(
    val codigoSede: String,
    val area: String,
    val experiencia: Int,
    val comentario: String?,
    val esAnonima: Boolean,
    val sinReciclaje: Boolean,
    val calificaciones: List<CalificacionApi>
)

/** Respuesta con la evaluación completa del usuario. */
data class ResenaApi(
    val idResena: Int,
    val codigoUsuario: String,
    val codigoSede: String,
    val area: String,
    val periodo: String,
    val experiencia: Int,
    val comentario: String?,
    val esAnonima: Boolean,
    val sinReciclaje: Boolean,
    val fecha: String,
    val promedio: Double,
    val calificaciones: List<CalificacionApi>
)

/** Opinión pública de un área (sin datos personales del evaluador). */
data class OpinionApi(
    val idResena: Int,
    val autor: String,
    val rol: String,
    val comentario: String?,
    val promedio: Double,
    val fecha: String
)

data class MensajeApi(val mensaje: String)

// ------------------------------------------------------------ Cuentas (T2)

data class RegistroRequest(
    val nombreCompleto: String,
    val correo: String,
    val sedeCodigo: String,
    val clave: String
)

data class LoginRequest(val correo: String, val clave: String)

data class MicrosoftRequest(val accessToken: String)

/** Cuenta que devuelve el backend al registrarse o iniciar sesión. */
data class UsuarioRespuesta(
    val codigo: String,
    val correo: String,
    val nombreCompleto: String,
    val rol: String,
    val sedeCodigo: String?,
    val universidad: String,
    val proveedor: String,
    val nombreUniversidad: String = "",
    val colorUniversidad: String = "#FFD100",
    // false: hay que mostrar los Términos y Condiciones antes de entrar
    val terminosAceptados: Boolean = false,
    val token: String? = null
)

data class SedeApi(
    val idSede: Int,
    val codigo: String,
    val nombre: String,
    val direccion: String,
    val universidad: String,
    val ciudad: String,
    val latitud: Double?,
    val longitud: Double?
)

data class DocenteApi(
    val codigo: String,
    val nombre: String,
    val curso: String,
    val facultad: String,
    val sedeCodigo: String
)

data class UniversidadApi(
    val idUniversidad: Int,
    val nombre: String,
    val siglas: String,
    val dominioCorreo: String,
    val colorAcento: String,
    val habilitada: Boolean
)

data class DominioApi(
    val correo: String,
    val dominio: String,
    val universidad: String,
    val rol: String
)

data class SedeUsuarioRequest(val sedeCodigo: String)
