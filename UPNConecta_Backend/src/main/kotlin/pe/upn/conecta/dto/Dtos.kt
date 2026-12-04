package pe.upn.conecta.dto

import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.Size

/*
 * Datos de entrada y salida de la API (lo que viaja en JSON).
 * Se separan de las entidades para no exponer columnas internas.
 */

// ------------------------------------------------------------- Entrada

data class CalificacionRequest(
    val idCriterio: Int,
    @field:Min(1, message = "El puntaje mínimo es 1")
    @field:Max(5, message = "El puntaje máximo es 5")
    val puntaje: Int
)

/**
 * Se usa tanto para registrar (POST) como para actualizar (PUT) una reseña.
 * El autor no viaja en el cuerpo: se obtiene del token de sesión.
 */
data class ResenaRequest(
    @field:NotBlank(message = "La sede es obligatoria")
    val codigoSede: String,
    @field:NotBlank(message = "El área es obligatoria")
    val area: String,
    @field:Min(1, message = "Indica tu experiencia general")
    @field:Max(5)
    val experiencia: Int,
    @field:Size(max = 500, message = "El comentario no puede superar los 500 caracteres")
    val comentario: String? = null,
    val esAnonima: Boolean = false,
    val sinReciclaje: Boolean = false,
    @field:NotEmpty(message = "Califica todos los criterios")
    @field:Valid
    val calificaciones: List<CalificacionRequest>
)

// --------------------------------------------------------------- Salida

data class SedeResponse(
    val idSede: Int,
    val codigo: String,
    val nombre: String,
    val direccion: String,
    val universidad: String = "",
    val ciudad: String = "Lima",
    val latitud: Double? = null,
    val longitud: Double? = null
)

data class DocenteResponse(
    val codigo: String,
    val nombre: String,
    val curso: String,
    val facultad: String,
    val sedeCodigo: String
)

data class CriterioResponse(
    val idCriterio: Int,
    val area: String,
    val nombre: String
)

data class CalificacionResponse(
    val idCriterio: Int,
    val nombre: String,
    val puntaje: Int
)

/** Reseña completa: solo se devuelve a su propio autor. */
data class ResenaResponse(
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
    val calificaciones: List<CalificacionResponse>
)

/** Opinión pública de un área: sin correo ni código del evaluador. */
data class OpinionResponse(
    val idResena: Int,
    val autor: String,
    val rol: String,
    val comentario: String?,
    val promedio: Double,
    val fecha: String
)

data class MensajeResponse(val mensaje: String)

// ------------------------------------------------------- Cuentas (T2)

data class RegistroRequest(
    @field:NotBlank(message = "El nombre es obligatorio")
    @field:Size(max = 100)
    val nombreCompleto: String,
    @field:NotBlank(message = "El correo es obligatorio")
    val correo: String,
    @field:NotBlank(message = "Elige tu sede")
    val sedeCodigo: String,
    @field:Size(min = 6, max = 60, message = "La contraseña debe tener al menos 6 caracteres")
    val clave: String
)

data class LoginRequest(
    @field:NotBlank(message = "El correo es obligatorio")
    val correo: String,
    @field:NotBlank(message = "La contraseña es obligatoria")
    val clave: String
)

/** Token que la app obtiene de Microsoft; el backend lo valida contra Microsoft Graph. */
data class MicrosoftLoginRequest(
    @field:NotBlank(message = "Falta el token de Microsoft")
    val accessToken: String
)

data class SedeUsuarioRequest(
    @field:NotBlank(message = "Elige tu sede")
    val sedeCodigo: String
)

/** Resultado de validar un correo por su dominio, antes de abrir la página de Microsoft. */
data class DominioResponse(
    val correo: String,
    val dominio: String,
    val universidad: String,
    val rol: String
)

/**
 * Datos de la cuenta que la app guarda al iniciar sesión (nunca incluye la contraseña).
 * El token solo llega al iniciar sesión; el registro no lo entrega porque aún no prueba identidad.
 */
data class UsuarioResponse(
    val codigo: String,
    val correo: String,
    val nombreCompleto: String,
    val rol: String,
    val sedeCodigo: String?,
    val universidad: String,
    val proveedor: String,
    val nombreUniversidad: String = "",
    val colorUniversidad: String = "#FFD100",
    // false: la app debe mostrar los Términos y Condiciones antes de dejarlo entrar
    val terminosAceptados: Boolean = false,
    val token: String? = null,
    val suspendido: Boolean = false
)

data class UniversidadResponse(
    val idUniversidad: Int,
    val nombre: String,
    val siglas: String,
    val dominioCorreo: String,
    val colorAcento: String = "#FFD100",
    // true cuando ya se puede ingresar con su correo
    val habilitada: Boolean = false
)

// ------------------------------------------------ Examen Final: comunidad

/** HU4.01 y HU4.02: resultados reales de un área (ya no son datos de ejemplo). */
data class ResumenAreaResponse(
    val codigoSede: String,
    val area: String,
    val totalEvaluaciones: Int,
    val promedioGeneral: Double,
    val promedioCriterios: List<CalificacionResumen>,
    val promedioAlumnos: Double?,
    val promedioDocentes: Double?,
    val alertasReciclaje: Int
)

data class CalificacionResumen(val idCriterio: Int, val nombre: String, val promedio: Double)

/** HU4.02: posición de cada sede de la universidad en un área. */
data class ComparacionSedeResponse(
    val codigoSede: String,
    val nombre: String,
    val promedio: Double,
    val totalEvaluaciones: Int
)

data class EvaluacionDocenteRequest(
    @field:Min(1, message = "Califica los cuatro criterios") @field:Max(5) val metodologia: Int,
    @field:Min(1, message = "Califica los cuatro criterios") @field:Max(5) val puntualidad: Int,
    @field:Min(1, message = "Califica los cuatro criterios") @field:Max(5) val dominioTema: Int,
    @field:Min(1, message = "Califica los cuatro criterios") @field:Max(5) val respeto: Int,
    @field:Size(max = 500, message = "La reseña no puede superar los 500 caracteres")
    val comentario: String? = null,
    val esAnonima: Boolean = true
)

data class EvaluacionDocenteResponse(
    val idEvaluacion: Int,
    val codigoDocente: String,
    val periodo: String,
    val promedio: Double,
    val esAnonima: Boolean,
    val fecha: String
)

/** Opinión pública de la comunidad (reseña de área, sugerencia o reseña de docente). */
data class PublicacionResponse(
    val id: Int,
    // RESENA, SUGERENCIA o DOCENTE: se usa al reportar
    val tipo: String,
    val autor: String,
    val rol: String,
    val texto: String,
    val promedio: Double,
    val fecha: String,
    val propia: Boolean = false
)

data class SugerenciaRequest(
    @field:NotBlank(message = "La sede es obligatoria") val codigoSede: String,
    @field:NotBlank(message = "El área es obligatoria") val area: String,
    @field:NotBlank(message = "Escribe tu comentario o sugerencia")
    @field:Size(max = 500, message = "El texto no puede superar los 500 caracteres")
    val texto: String,
    val esAnonima: Boolean = false
)

data class ReporteRequest(
    @field:NotBlank val tipo: String,
    val idContenido: Int,
    @field:NotBlank(message = "Elige el motivo del reporte") val motivo: String
)

data class SorteoResponse(
    val idSorteo: String,
    val titulo: String,
    val detalle: String,
    val fechaCierre: String,
    val inscritos: Long,
    val inscrito: Boolean
)

/** Boletos = áreas de su sede que la persona evaluó en el ciclo (RN: no depende de la nota). */
data class SorteosResponse(
    val boletos: Int,
    val totalAreas: Int,
    val sorteos: List<SorteoResponse>
)

/** Derecho ARCO de rectificación. */
data class RectificarRequest(
    @field:NotBlank(message = "El nombre es obligatorio")
    @field:Size(min = 3, max = 100, message = "El nombre debe tener entre 3 y 100 caracteres")
    val nombreCompleto: String
)

/** Derecho ARCO de acceso: todo lo que la API guarda de la persona. */
data class MisDatosResponse(
    val cuenta: UsuarioResponse,
    val terminosAceptadosEl: String?,
    val evaluacionesDeAreas: Int,
    val evaluacionesDeDocentes: Int,
    val sugerencias: Int,
    val reportesEnviados: Int,
    val sorteosInscritos: Int,
    val suspendido: Boolean,
    val detalle: List<String>
)
