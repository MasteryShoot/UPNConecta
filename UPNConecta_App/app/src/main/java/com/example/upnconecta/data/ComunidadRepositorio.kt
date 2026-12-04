package com.example.upnconecta.data

import com.example.upnconecta.data.remote.ApiService
import com.example.upnconecta.data.remote.ComparacionSedeApi
import com.example.upnconecta.data.remote.EvaluacionDocenteApi
import com.example.upnconecta.data.remote.EvaluacionDocenteRequest
import com.example.upnconecta.data.remote.MisDatosApi
import com.example.upnconecta.data.remote.PublicacionApi
import com.example.upnconecta.data.remote.RectificarRequest
import com.example.upnconecta.data.remote.ReporteRequest
import com.example.upnconecta.data.remote.ResumenAreaApi
import com.example.upnconecta.data.remote.RetrofitClient
import com.example.upnconecta.data.remote.SorteosApi
import com.example.upnconecta.data.remote.SugerenciaRequest
import com.example.upnconecta.data.remote.UsuarioRespuesta
import com.example.upnconecta.data.remote.llamarApi
import retrofit2.HttpException

/**
 * Llamadas del Examen Final: resultados del área, docentes, sugerencias, reportes,
 * sorteos y derechos ARCO. Todo lo que antes quedaba solo en el teléfono ahora va a la API.
 */
class ComunidadRepositorio(private val api: ApiService = RetrofitClient.api) {

    suspend fun resumen(sedeId: String, areaId: String): Result<ResumenAreaApi> =
        llamarApi { api.resumenArea(sedeId, areaId) }

    suspend fun compararSedes(universidad: String, areaId: String): Result<List<ComparacionSedeApi>> =
        llamarApi { api.compararSedes(universidad, areaId) }

    suspend fun evaluarDocente(codigo: String, puntajes: List<Int>, comentario: String, anonimo: Boolean): Result<EvaluacionDocenteApi> =
        llamarApi {
            api.evaluarDocente(
                codigo,
                EvaluacionDocenteRequest(
                    puntajes[0], puntajes[1], puntajes[2], puntajes[3],
                    comentario.trim().ifBlank { null }, anonimo
                )
            )
        }

    /** null si todavía no evaluó al docente en el ciclo. */
    suspend fun miEvaluacionDocente(codigo: String): Result<EvaluacionDocenteApi?> =
        llamarApi {
            val respuesta = api.miEvaluacionDocente(codigo)
            when {
                respuesta.isSuccessful -> respuesta.body()
                respuesta.code() == 404 -> null
                else -> throw HttpException(respuesta)
            }
        }

    suspend fun resenasDocente(codigo: String): Result<List<PublicacionApi>> =
        llamarApi { api.resenasDocente(codigo) }

    suspend fun publicarSugerencia(sedeId: String, areaId: String, texto: String, anonimo: Boolean): Result<PublicacionApi> =
        llamarApi { api.publicarSugerencia(SugerenciaRequest(sedeId, areaId, texto.trim(), anonimo)) }

    suspend fun sugerencias(sedeId: String, areaId: String): Result<List<PublicacionApi>> =
        llamarApi { api.sugerencias(sedeId, areaId) }

    suspend fun reportar(tipo: String, id: Int, motivo: String): Result<String> =
        llamarApi { api.reportar(ReporteRequest(tipo, id, motivo)).mensaje }

    suspend fun sorteos(): Result<SorteosApi> = llamarApi { api.sorteos() }

    suspend fun inscribir(idSorteo: String): Result<String> =
        llamarApi { api.inscribirSorteo(idSorteo).mensaje }

    suspend fun misDatos(): Result<MisDatosApi> = llamarApi { api.misDatos() }

    suspend fun rectificarNombre(nombre: String): Result<UsuarioRespuesta> =
        llamarApi { api.rectificarNombre(RectificarRequest(nombre.trim())) }

    suspend fun eliminarCuenta(): Result<String> = llamarApi { api.eliminarCuenta().mensaje }

    /**
     * Pide a la API los resultados de cada área de la sede y guarda una copia en el teléfono
     * (SharedPreferences) para el Inicio y para consultar sin conexión.
     */
    suspend fun actualizarResumenes(preferencias: Preferencias, sedeId: String, areas: List<String>): Boolean {
        var todoBien = true
        areas.forEach { area ->
            resumen(sedeId, area).fold(
                onSuccess = { preferencias.guardarResumen(sedeId, area, it.aResumen()) },
                onFailure = { todoBien = false }
            )
            // Si la persona ya evaluó el área desde otro teléfono, se refleja aquí (HU2.03)
            if (!preferencias.yaEvaluoArea(sedeId, area)) {
                ResenaRepositorio(api).miResena(sedeId, area).getOrNull()?.let { mia ->
                    preferencias.sincronizarEvaluacionArea(
                        sedeId, area, mia.calificaciones.map { it.puntaje }, mia.experiencia,
                        !mia.comentario.isNullOrBlank()
                    )
                }
            }
        }
        return todoBien
    }

    companion object {
        /** Motivos de reporte que acepta la API (HU7.01). */
        val MOTIVOS = listOf(
            "OFENSIVO" to "Lenguaje ofensivo o insultos",
            "FALSO" to "Información falsa",
            "DATOS_PERSONALES" to "Expone datos personales",
            "SPAM" to "Spam o publicidad"
        )
    }
}

fun ResumenAreaApi.aResumen() = ResumenArea(
    promedioCriterios = promedioCriterios.map { it.promedio.toFloat() },
    promedioAlumnos = promedioAlumnos?.toFloat(),
    promedioDocentes = promedioDocentes?.toFloat(),
    totalEvaluaciones = totalEvaluaciones,
    alertasReciclaje = alertasReciclaje
)

/** Convierte una publicación de la API en la tarjeta de opinión de la app. */
fun PublicacionApi.aOpinion(etiqueta: String) = Opinion(
    autor = autor,
    rol = if (rol == "DOCENTE") Roles.DOCENTE else Roles.ALUMNO,
    texto = texto,
    puntaje = kotlin.math.round(promedio).toInt(),
    etiqueta = etiqueta,
    fecha = fecha.take(10),
    id = id,
    tipo = tipo,
    propia = propia
)
