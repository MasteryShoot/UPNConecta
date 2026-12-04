package com.example.upnconecta.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Rutas del backend: cuentas (T2) y la HU2.03 "Calificar un área de la sede".
 * Cada operación del CRUD se mapea a un verbo HTTP.
 */
interface ApiService {

    // También sirve para despertar el backend al abrir la app
    @GET("estado")
    suspend fun estado(): Map<String, Any>

    /** RN01: pregunta si el correo pertenece a un dominio institucional habilitado. */
    @GET("auth/dominio")
    suspend fun validarDominio(@Query("correo") correo: String): DominioApi

    @PUT("usuarios/me/sede")
    suspend fun guardarSede(@Body datos: SedeUsuarioRequest): UsuarioRespuesta

    /** Privacidad: guarda que la persona aceptó los Términos y Condiciones. */
    @PUT("usuarios/me/terminos")
    suspend fun aceptarTerminos(): UsuarioRespuesta

    // Catálogo por universidad (T3)
    @GET("universidades")
    suspend fun universidades(): List<UniversidadApi>

    @GET("sedes")
    suspend fun sedes(@Query("universidad") universidad: String): List<SedeApi>

    @GET("docentes")
    suspend fun docentes(@Query("universidad") universidad: String): List<DocenteApi>


    // Cuentas: registro e inicio de sesión
    @POST("auth/registro")
    suspend fun registrar(@Body datos: RegistroRequest): UsuarioRespuesta

    @POST("auth/login")
    suspend fun iniciarSesion(@Body datos: LoginRequest): UsuarioRespuesta

    @POST("auth/microsoft")
    suspend fun iniciarConMicrosoft(@Body datos: MicrosoftRequest): UsuarioRespuesta

    @GET("criterios")
    suspend fun obtenerCriterios(@Query("area") area: String): List<CriterioApi>

    // CREATE
    @POST("resenas")
    suspend fun registrarResena(@Body resena: ResenaRequest): ResenaApi

    // READ: devuelve 404 si el usuario aún no evaluó, por eso se usa Response
    @GET("resenas/mia")
    suspend fun obtenerMiResena(
        @Query("sede") codigoSede: String,
        @Query("area") area: String
    ): Response<ResenaApi>

    @GET("resenas")
    suspend fun obtenerOpiniones(
        @Query("sede") codigoSede: String,
        @Query("area") area: String
    ): List<OpinionApi>

    // UPDATE
    @PUT("resenas/{idResena}")
    suspend fun actualizarResena(
        @Path("idResena") idResena: Int,
        @Body resena: ResenaRequest
    ): ResenaApi

    // DELETE
    @DELETE("resenas/{idResena}")
    suspend fun eliminarResena(@Path("idResena") idResena: Int): MensajeApi

    // ------------------------------------------- Examen Final: comunidad

    @GET("resenas/resumen")
    suspend fun resumenArea(@Query("sede") codigoSede: String, @Query("area") area: String): ResumenAreaApi

    @GET("resenas/comparar")
    suspend fun compararSedes(@Query("universidad") universidad: String, @Query("area") area: String): List<ComparacionSedeApi>

    @POST("docentes/{codigo}/evaluaciones")
    suspend fun evaluarDocente(@Path("codigo") codigo: String, @Body datos: EvaluacionDocenteRequest): EvaluacionDocenteApi

    // 404 si todavía no lo evaluó en el ciclo
    @GET("docentes/{codigo}/evaluaciones/mia")
    suspend fun miEvaluacionDocente(@Path("codigo") codigo: String): Response<EvaluacionDocenteApi>

    @GET("docentes/{codigo}/evaluaciones")
    suspend fun resenasDocente(@Path("codigo") codigo: String): List<PublicacionApi>

    @POST("sugerencias")
    suspend fun publicarSugerencia(@Body datos: SugerenciaRequest): PublicacionApi

    @GET("sugerencias")
    suspend fun sugerencias(@Query("sede") codigoSede: String, @Query("area") area: String): List<PublicacionApi>

    @POST("reportes")
    suspend fun reportar(@Body datos: ReporteRequest): MensajeApi

    @GET("sorteos")
    suspend fun sorteos(): SorteosApi

    @POST("sorteos/{idSorteo}/inscripcion")
    suspend fun inscribirSorteo(@Path("idSorteo") idSorteo: String): MensajeApi

    // Derechos ARCO
    @GET("usuarios/me/datos")
    suspend fun misDatos(): MisDatosApi

    @PUT("usuarios/me")
    suspend fun rectificarNombre(@Body datos: RectificarRequest): UsuarioRespuesta

    @DELETE("usuarios/me")
    suspend fun eliminarCuenta(): MensajeApi
}
