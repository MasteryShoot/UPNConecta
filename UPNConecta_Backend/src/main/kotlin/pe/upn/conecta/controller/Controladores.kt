package pe.upn.conecta.controller

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestAttribute
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import pe.upn.conecta.config.AutenticacionInterceptor.Companion.USUARIO
import pe.upn.conecta.dto.CriterioResponse
import pe.upn.conecta.dto.DocenteResponse
import pe.upn.conecta.dto.DominioResponse
import pe.upn.conecta.dto.LoginRequest
import pe.upn.conecta.dto.MicrosoftLoginRequest
import pe.upn.conecta.dto.RegistroRequest
import pe.upn.conecta.dto.SedeUsuarioRequest
import pe.upn.conecta.dto.UniversidadResponse
import pe.upn.conecta.dto.UsuarioResponse
import pe.upn.conecta.dto.MensajeResponse
import pe.upn.conecta.dto.OpinionResponse
import pe.upn.conecta.dto.ResenaRequest
import pe.upn.conecta.dto.ResenaResponse
import pe.upn.conecta.dto.SedeResponse
import pe.upn.conecta.repository.CriterioRepository
import pe.upn.conecta.repository.DocenteRepository
import pe.upn.conecta.repository.DominioPermitidoRepository
import pe.upn.conecta.repository.SedeRepository
import pe.upn.conecta.repository.UniversidadRepository
import pe.upn.conecta.service.AuthService
import pe.upn.conecta.service.ResenaService
import pe.upn.conecta.service.ComunidadService
import pe.upn.conecta.service.PrivacidadService
import pe.upn.conecta.dto.ComparacionSedeResponse
import pe.upn.conecta.dto.EvaluacionDocenteRequest
import pe.upn.conecta.dto.EvaluacionDocenteResponse
import pe.upn.conecta.dto.MisDatosResponse
import pe.upn.conecta.dto.PublicacionResponse
import pe.upn.conecta.dto.RectificarRequest
import pe.upn.conecta.dto.ReporteRequest
import pe.upn.conecta.dto.ResumenAreaResponse
import pe.upn.conecta.dto.SorteosResponse
import pe.upn.conecta.dto.SugerenciaRequest

/** Datos maestros que la app necesita para armar el formulario. */
@RestController
@RequestMapping("/api")
class CatalogoController(
    private val sedeRepository: SedeRepository,
    private val criterioRepository: CriterioRepository,
    private val universidadRepository: UniversidadRepository,
    private val dominioRepository: DominioPermitidoRepository,
    private val docenteRepository: DocenteRepository
) {

    @GetMapping("/universidades")
    @Operation(summary = "Universidades registradas y si ya se puede ingresar con su correo")
    fun universidades(): List<UniversidadResponse> {
        val habilitadas = dominioRepository.findAll().filter { it.activo }.map { it.idUniversidad }.toSet()
        return universidadRepository.findAll().map {
            UniversidadResponse(
                it.idUniversidad!!, it.nombre, it.siglas, it.dominioCorreo,
                it.colorAcento, it.idUniversidad in habilitadas
            )
        }
    }

    // Sin el parámetro se devuelven todas (así funcionaba en la T2)
    @GetMapping("/sedes")
    @Operation(summary = "Sedes con su ubicación; ?universidad=UPC filtra por universidad")
    fun sedes(@RequestParam(required = false) universidad: String?): List<SedeResponse> {
        val universidades = universidadRepository.findAll().associateBy { it.idUniversidad }
        val sedes = if (universidad.isNullOrBlank()) {
            sedeRepository.findAll().sortedBy { it.idSede }
        } else {
            val elegida = universidadRepository.findBySiglasIgnoreCase(universidad.trim()) ?: return emptyList()
            sedeRepository.findByIdUniversidadOrderByIdSede(elegida.idUniversidad!!)
        }
        return sedes.map {
            SedeResponse(
                it.idSede!!, it.codigo, it.nombre, it.direccion,
                universidades[it.idUniversidad]?.siglas ?: "", it.ciudad, it.latitud, it.longitud
            )
        }
    }

    @GetMapping("/docentes")
    @Operation(summary = "Docentes de una sede (?sede=) o de toda una universidad (?universidad=)")
    fun docentes(
        @RequestParam(required = false) sede: String?,
        @RequestParam(required = false) universidad: String?
    ): List<DocenteResponse> {
        val docentes = when {
            !sede.isNullOrBlank() -> docenteRepository.findBySedeCodigoOrderByNombre(sede)
            !universidad.isNullOrBlank() -> {
                val elegida = universidadRepository.findBySiglasIgnoreCase(universidad.trim()) ?: return emptyList()
                val sedes = sedeRepository.findByIdUniversidadOrderByIdSede(elegida.idUniversidad!!).map { it.codigo }
                docenteRepository.findBySedeCodigoInOrderByNombre(sedes)
            }
            else -> docenteRepository.findAll().sortedBy { it.nombre }
        }
        return docentes.map { DocenteResponse(it.codigo, it.nombre, it.curso, it.facultad, it.sedeCodigo) }
    }

    @GetMapping("/criterios")
    fun criterios(@RequestParam area: String): List<CriterioResponse> =
        criterioRepository.findByAreaOrderByOrden(area)
            .map { CriterioResponse(it.idCriterio!!, it.area, it.nombre) }
}

/** CRUD de reseñas de áreas (HU2.03). El autor siempre sale del token, nunca de lo que envía la app. */
@RestController
@RequestMapping("/api/resenas")
class ResenaController(private val resenaService: ResenaService) {

    // CREATE
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = "sesion")
    fun registrar(
        @Valid @RequestBody request: ResenaRequest,
        @Parameter(hidden = true) @RequestAttribute(USUARIO) usuario: String
    ): ResenaResponse = resenaService.registrar(request, usuario)

    // READ: evaluación del usuario en una sede y área del ciclo actual
    @GetMapping("/mia")
    @SecurityRequirement(name = "sesion")
    fun mia(
        @RequestParam sede: String,
        @RequestParam area: String,
        @Parameter(hidden = true) @RequestAttribute(USUARIO) usuario: String
    ): ResenaResponse = resenaService.buscarMia(usuario, sede, area)

    // READ: opiniones públicas de una sede y área (no pide sesión)
    @GetMapping
    fun listar(@RequestParam sede: String, @RequestParam area: String): List<OpinionResponse> =
        resenaService.listarPorArea(sede, area)

    // HU4.01: índice, criterios y alumnos frente a docentes (público)
    @GetMapping("/resumen")
    @Operation(summary = "Resultados del área en el ciclo actual")
    fun resumen(@RequestParam sede: String, @RequestParam area: String): ResumenAreaResponse =
        resenaService.resumen(sede, area)

    // HU4.02: ranking de sedes de una universidad (público)
    @GetMapping("/comparar")
    @Operation(summary = "Compara las sedes de una universidad en un área")
    fun comparar(@RequestParam universidad: String, @RequestParam area: String): List<ComparacionSedeResponse> =
        resenaService.comparar(universidad, area)

    // UPDATE
    @PutMapping("/{idResena}")
    @SecurityRequirement(name = "sesion")
    fun actualizar(
        @PathVariable idResena: Int,
        @Valid @RequestBody request: ResenaRequest,
        @Parameter(hidden = true) @RequestAttribute(USUARIO) usuario: String
    ): ResenaResponse = resenaService.actualizar(idResena, request, usuario)

    // DELETE
    @DeleteMapping("/{idResena}")
    @SecurityRequirement(name = "sesion")
    fun eliminar(
        @PathVariable idResena: Int,
        @Parameter(hidden = true) @RequestAttribute(USUARIO) usuario: String
    ): MensajeResponse {
        resenaService.eliminar(idResena, usuario)
        return MensajeResponse("Evaluación eliminada correctamente")
    }
}

/** Ingreso a la app: validación por dominio, Microsoft 365 y, como alternativa, contraseña. */
@RestController
@RequestMapping("/api")
class AuthController(private val authService: AuthService) {

    @GetMapping("/auth/dominio")
    @Operation(summary = "Valida si un correo pertenece a un dominio institucional habilitado")
    fun dominio(@RequestParam correo: String): DominioResponse =
        authService.validarDominio(correo)

    @PostMapping("/auth/microsoft")
    @Operation(summary = "Ingreso principal: crea la cuenta la primera vez, sin formulario de registro")
    fun microsoft(@Valid @RequestBody request: MicrosoftLoginRequest): UsuarioResponse =
        authService.loginMicrosoft(request.accessToken)

    @PostMapping("/auth/login")
    @Operation(summary = "Alternativa: ingreso con contraseña")
    fun login(@Valid @RequestBody request: LoginRequest): UsuarioResponse =
        authService.login(request)

    @PostMapping("/auth/registro")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Alternativa: crear una cuenta con contraseña")
    fun registro(@Valid @RequestBody request: RegistroRequest): UsuarioResponse =
        authService.registrar(request)

    @PutMapping("/usuarios/me/sede")
    @SecurityRequirement(name = "sesion")
    fun cambiarSede(
        @Valid @RequestBody request: SedeUsuarioRequest,
        @Parameter(hidden = true) @RequestAttribute(USUARIO) usuario: String
    ): UsuarioResponse = authService.cambiarSede(usuario, request.sedeCodigo)

    @PutMapping("/usuarios/me/terminos")
    @SecurityRequirement(name = "sesion")
    @Operation(summary = "Registra que la persona aceptó los Términos y Condiciones")
    fun aceptarTerminos(
        @Parameter(hidden = true) @RequestAttribute(USUARIO) usuario: String
    ): UsuarioResponse = authService.aceptarTerminos(usuario)
}

/** Evaluación de docentes, sugerencias, reportes y sorteos (Examen Final). */
@RestController
@RequestMapping("/api")
class ComunidadController(private val comunidad: ComunidadService) {

    @PostMapping("/docentes/{codigo}/evaluaciones")
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = "sesion")
    @Operation(summary = "HU3.02: evaluar a un docente (una vez por ciclo)")
    fun evaluarDocente(
        @PathVariable codigo: String,
        @Valid @RequestBody request: EvaluacionDocenteRequest,
        @Parameter(hidden = true) @RequestAttribute(USUARIO) usuario: String
    ): EvaluacionDocenteResponse = comunidad.evaluarDocente(codigo, request, usuario)

    @GetMapping("/docentes/{codigo}/evaluaciones/mia")
    @SecurityRequirement(name = "sesion")
    fun miEvaluacionDocente(
        @PathVariable codigo: String,
        @Parameter(hidden = true) @RequestAttribute(USUARIO) usuario: String
    ): EvaluacionDocenteResponse = comunidad.miEvaluacionDocente(codigo, usuario)

    @GetMapping("/docentes/{codigo}/evaluaciones")
    @Operation(summary = "Reseñas públicas de un docente")
    fun resenasDocente(@PathVariable codigo: String): List<PublicacionResponse> =
        comunidad.resenasDocente(codigo)

    @PostMapping("/sugerencias")
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = "sesion")
    @Operation(summary = "HU3.03: comentario o sugerencia sobre un área (pasa por el filtro de contenido)")
    fun publicarSugerencia(
        @Valid @RequestBody request: SugerenciaRequest,
        @Parameter(hidden = true) @RequestAttribute(USUARIO) usuario: String
    ): PublicacionResponse = comunidad.publicarSugerencia(request, usuario)

    @GetMapping("/sugerencias")
    fun sugerencias(
        @RequestParam sede: String,
        @RequestParam area: String,
        @Parameter(hidden = true) @RequestAttribute(name = USUARIO, required = false) usuario: String?
    ): List<PublicacionResponse> = comunidad.sugerencias(sede, area, usuario)

    @PostMapping("/reportes")
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = "sesion")
    @Operation(summary = "HU7.01: reportar una publicación ofensiva o falsa (3 reportes la ocultan)")
    fun reportar(
        @Valid @RequestBody request: ReporteRequest,
        @Parameter(hidden = true) @RequestAttribute(USUARIO) usuario: String
    ): MensajeResponse = MensajeResponse(comunidad.reportar(request, usuario))

    @GetMapping("/sorteos")
    @SecurityRequirement(name = "sesion")
    fun sorteos(@Parameter(hidden = true) @RequestAttribute(USUARIO) usuario: String): SorteosResponse =
        comunidad.sorteos(usuario)

    @PostMapping("/sorteos/{idSorteo}/inscripcion")
    @SecurityRequirement(name = "sesion")
    @Operation(summary = "HU6.01: inscribirse en un sorteo")
    fun inscribir(
        @PathVariable idSorteo: String,
        @Parameter(hidden = true) @RequestAttribute(USUARIO) usuario: String
    ): MensajeResponse = MensajeResponse(comunidad.inscribir(idSorteo, usuario))
}

/** Derechos ARCO (Ley N.° 29733): acceso, rectificación y cancelación de los datos personales. */
@RestController
@RequestMapping("/api/usuarios/me")
class PrivacidadController(private val privacidad: PrivacidadService) {

    @GetMapping("/datos")
    @SecurityRequirement(name = "sesion")
    @Operation(summary = "ARCO - Acceso: todo lo que la app guarda de la persona")
    fun misDatos(@Parameter(hidden = true) @RequestAttribute(USUARIO) usuario: String): MisDatosResponse =
        privacidad.misDatos(usuario)

    @PutMapping
    @SecurityRequirement(name = "sesion")
    @Operation(summary = "ARCO - Rectificación: corregir el nombre")
    fun rectificar(
        @Valid @RequestBody request: RectificarRequest,
        @Parameter(hidden = true) @RequestAttribute(USUARIO) usuario: String
    ): UsuarioResponse = privacidad.rectificar(usuario, request.nombreCompleto)

    @DeleteMapping
    @SecurityRequirement(name = "sesion")
    @Operation(summary = "ARCO - Cancelación: eliminar la cuenta y lo que publicó")
    fun eliminar(@Parameter(hidden = true) @RequestAttribute(USUARIO) usuario: String): MensajeResponse {
        privacidad.eliminarCuenta(usuario)
        return MensajeResponse("Tu cuenta y tus datos fueron eliminados")
    }
}
