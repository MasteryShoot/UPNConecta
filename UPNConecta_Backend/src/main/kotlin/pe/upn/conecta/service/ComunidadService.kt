package pe.upn.conecta.service

import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import pe.upn.conecta.config.ApiException
import pe.upn.conecta.dto.EvaluacionDocenteRequest
import pe.upn.conecta.dto.EvaluacionDocenteResponse
import pe.upn.conecta.dto.PublicacionResponse
import pe.upn.conecta.dto.ReporteRequest
import pe.upn.conecta.dto.SorteoResponse
import pe.upn.conecta.dto.SorteosResponse
import pe.upn.conecta.dto.SugerenciaRequest
import pe.upn.conecta.model.EvaluacionDocente
import pe.upn.conecta.model.InscripcionSorteo
import pe.upn.conecta.model.Reporte
import pe.upn.conecta.model.Sugerencia
import pe.upn.conecta.model.Usuario
import pe.upn.conecta.repository.CriterioRepository
import pe.upn.conecta.repository.DocenteRepository
import pe.upn.conecta.repository.EvaluacionDocenteRepository
import pe.upn.conecta.repository.InscripcionSorteoRepository
import pe.upn.conecta.repository.ReporteRepository
import pe.upn.conecta.repository.ResenaRepository
import pe.upn.conecta.repository.SedeRepository
import pe.upn.conecta.repository.SorteoRepository
import pe.upn.conecta.repository.SugerenciaRepository
import pe.upn.conecta.repository.UsuarioRepository
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Lo que en la T3 se guardaba solo en el teléfono y ahora vive en la API:
 * evaluación de docentes (HU3.02), sugerencias (HU3.03), reportes (HU7.01) y sorteos (HU6.01).
 */
@Service
class ComunidadService(
    private val usuarioRepository: UsuarioRepository,
    private val docenteRepository: DocenteRepository,
    private val sedeRepository: SedeRepository,
    private val criterioRepository: CriterioRepository,
    private val resenaRepository: ResenaRepository,
    private val evaluacionDocenteRepository: EvaluacionDocenteRepository,
    private val sugerenciaRepository: SugerenciaRepository,
    private val reporteRepository: ReporteRepository,
    private val sorteoRepository: SorteoRepository,
    private val inscripcionRepository: InscripcionSorteoRepository,
    @Value("\${app.periodo-actual}") private val periodoActual: String
) {

    // ------------------------------------------------ Evaluación de docentes

    @Transactional
    fun evaluarDocente(codigoDocente: String, request: EvaluacionDocenteRequest, codigoUsuario: String): EvaluacionDocenteResponse {
        val usuario = usuario(codigoUsuario)
        ReglasUsuario.validarQuePuedePublicar(usuario)
        if (usuario.rol != "ALUMNO") {
            throw ApiException(HttpStatus.FORBIDDEN, "Solo los alumnos pueden evaluar a los docentes")
        }
        val docente = docenteRepository.findById(codigoDocente).orElse(null)
            ?: throw ApiException(HttpStatus.NOT_FOUND, "El docente no existe")
        val sedeDocente = sedeRepository.findByCodigo(docente.sedeCodigo)
        if (sedeDocente == null || sedeDocente.idUniversidad != usuario.idUniversidad) {
            throw ApiException(HttpStatus.FORBIDDEN, "Solo puedes evaluar a docentes de tu universidad")
        }
        // HU3.02 - Escenario: intento de doble calificación
        if (evaluacionDocenteRepository.findByCodigoDocenteAndUsuarioCodigoAndPeriodo(codigoDocente, usuario.codigo, periodoActual) != null) {
            throw ApiException(HttpStatus.CONFLICT, "Ya calificaste a este docente este semestre")
        }
        Moderacion.validarComentario(request.comentario ?: "")?.let { throw ApiException(HttpStatus.BAD_REQUEST, it) }

        val evaluacion = evaluacionDocenteRepository.save(
            EvaluacionDocente(
                codigoDocente = codigoDocente,
                usuario = usuario,
                periodo = periodoActual,
                metodologia = request.metodologia,
                puntualidad = request.puntualidad,
                dominioTema = request.dominioTema,
                respeto = request.respeto,
                comentario = request.comentario?.trim()?.ifBlank { null },
                esAnonima = request.esAnonima,
                fecha = LocalDateTime.now()
            )
        )
        return aResponse(evaluacion)
    }

    @Transactional(readOnly = true)
    fun miEvaluacionDocente(codigoDocente: String, codigoUsuario: String): EvaluacionDocenteResponse =
        evaluacionDocenteRepository.findByCodigoDocenteAndUsuarioCodigoAndPeriodo(codigoDocente, codigoUsuario, periodoActual)
            ?.let { aResponse(it) }
            ?: throw ApiException(HttpStatus.NOT_FOUND, "Aún no evaluaste a este docente en el ciclo actual")

    /** Reseñas públicas del docente: solo las que tienen texto y no fueron ocultadas. */
    @Transactional(readOnly = true)
    fun resenasDocente(codigoDocente: String): List<PublicacionResponse> =
        evaluacionDocenteRepository.findByCodigoDocenteAndPeriodoOrderByFechaDesc(codigoDocente, periodoActual)
            .filter { !it.oculta && !it.comentario.isNullOrBlank() }
            .map {
                PublicacionResponse(
                    id = it.idEvaluacion!!, tipo = TIPO_DOCENTE,
                    autor = autor(it.usuario!!, it.esAnonima), rol = it.usuario!!.rol,
                    texto = it.comentario!!, promedio = it.promedio, fecha = it.fecha.toString()
                )
            }

    // ------------------------------------------------------------ Sugerencias

    @Transactional
    fun publicarSugerencia(request: SugerenciaRequest, codigoUsuario: String): PublicacionResponse {
        val usuario = usuario(codigoUsuario)
        ReglasUsuario.validarQuePuedePublicar(usuario)
        val sede = sedeRepository.findByCodigo(request.codigoSede)
            ?: throw ApiException(HttpStatus.NOT_FOUND, "La sede indicada no existe")
        if (sede.idUniversidad != usuario.idUniversidad) {
            throw ApiException(HttpStatus.FORBIDDEN, "Solo puedes opinar sobre las sedes de tu universidad")
        }
        if (criterioRepository.findByAreaOrderByOrden(request.area).isEmpty()) {
            throw ApiException(HttpStatus.NOT_FOUND, "El área indicada no existe")
        }
        // RN04: una sola opinión por área, sede y ciclo
        if (sugerenciaRepository.findByUsuarioCodigoAndSedeCodigoAndAreaAndPeriodo(usuario.codigo, sede.codigo, request.area, periodoActual) != null) {
            throw ApiException(HttpStatus.CONFLICT, "Ya publicaste una opinión sobre esta área en el semestre")
        }
        Moderacion.validarTexto(request.texto)?.let { throw ApiException(HttpStatus.BAD_REQUEST, it) }

        val sugerencia = sugerenciaRepository.save(
            Sugerencia(
                usuario = usuario, sede = sede, area = request.area, periodo = periodoActual,
                texto = request.texto.trim(), esAnonima = request.esAnonima, fecha = LocalDateTime.now()
            )
        )
        return aPublicacion(sugerencia, codigoUsuario)
    }

    @Transactional(readOnly = true)
    fun sugerencias(codigoSede: String, area: String, codigoUsuario: String?): List<PublicacionResponse> =
        sugerenciaRepository.findBySedeCodigoAndAreaAndPeriodoAndOcultaFalseOrderByFechaDesc(codigoSede, area, periodoActual)
            .map { aPublicacion(it, codigoUsuario) }

    // --------------------------------------------------------------- Reportes

    /**
     * HU7.01: cualquier miembro puede reportar contenido ofensivo o falso. Con 3 reportes
     * de personas distintas el contenido se oculta; si a un autor le ocultan 3 publicaciones,
     * su cuenta queda suspendida para publicar (uso indebido).
     */
    @Transactional
    fun reportar(request: ReporteRequest, codigoUsuario: String): String {
        val tipo = request.tipo.uppercase()
        if (tipo !in listOf(TIPO_RESENA, TIPO_SUGERENCIA, TIPO_DOCENTE)) {
            throw ApiException(HttpStatus.BAD_REQUEST, "Tipo de contenido no válido")
        }
        if (request.motivo !in MOTIVOS) {
            throw ApiException(HttpStatus.BAD_REQUEST, "Elige un motivo válido")
        }
        val autor = autorDelContenido(tipo, request.idContenido)
        if (autor.codigo == codigoUsuario) {
            throw ApiException(HttpStatus.BAD_REQUEST, "No puedes reportar tu propia publicación")
        }
        if (reporteRepository.existsByTipoAndIdContenidoAndIdUsuario(tipo, request.idContenido, codigoUsuario)) {
            throw ApiException(HttpStatus.CONFLICT, "Ya reportaste esta publicación")
        }
        reporteRepository.save(
            Reporte(tipo = tipo, idContenido = request.idContenido, idUsuario = codigoUsuario,
                motivo = request.motivo, fecha = LocalDateTime.now())
        )
        if (reporteRepository.countByTipoAndIdContenido(tipo, request.idContenido) >= REPORTES_PARA_OCULTAR) {
            ocultar(tipo, request.idContenido)
            revisarSuspension(autor)
            return "Gracias. La publicación quedó oculta mientras se revisa."
        }
        return "Gracias por tu reporte. Lo revisaremos."
    }

    // ---------------------------------------------------------------- Sorteos

    @Transactional(readOnly = true)
    fun sorteos(codigoUsuario: String): SorteosResponse {
        val usuario = usuario(codigoUsuario)
        val areas = criterioRepository.findAll().map { it.area }.distinct()
        val hoy = LocalDate.now()
        return SorteosResponse(
            boletos = boletos(usuario),
            totalAreas = areas.size,
            sorteos = sorteoRepository.findAll().sortedBy { it.fechaCierre }.map {
                SorteoResponse(
                    it.idSorteo, it.titulo, it.detalle,
                    if (it.fechaCierre.isBefore(hoy)) "Cerrado" else "Cierra el ${it.fechaCierre.dayOfMonth}/${it.fechaCierre.monthValue}",
                    inscripcionRepository.countByIdSorteo(it.idSorteo),
                    inscripcionRepository.existsByIdSorteoAndIdUsuario(it.idSorteo, usuario.codigo)
                )
            }
        )
    }

    /** HU6.01: para participar hay que haber evaluado al menos un área de la sede en el ciclo. */
    @Transactional
    fun inscribir(idSorteo: String, codigoUsuario: String): String {
        val usuario = usuario(codigoUsuario)
        val sorteo = sorteoRepository.findById(idSorteo).orElse(null)
            ?: throw ApiException(HttpStatus.NOT_FOUND, "El sorteo no existe")
        if (sorteo.fechaCierre.isBefore(LocalDate.now())) {
            throw ApiException(HttpStatus.CONFLICT, "Este sorteo ya cerró")
        }
        if (boletos(usuario) == 0) {
            throw ApiException(HttpStatus.CONFLICT, "Califica al menos un área de tu sede para participar")
        }
        if (inscripcionRepository.existsByIdSorteoAndIdUsuario(idSorteo, usuario.codigo)) {
            throw ApiException(HttpStatus.CONFLICT, "Ya estás participando en este sorteo")
        }
        inscripcionRepository.save(InscripcionSorteo(idSorteo = idSorteo, idUsuario = usuario.codigo, fecha = LocalDateTime.now()))
        return "¡Te inscribiste en ${sorteo.titulo}!"
    }

    // ------------------------------------------------------------- Auxiliares

    private fun boletos(usuario: Usuario): Int =
        resenaRepository.findByUsuarioCodigoAndPeriodo(usuario.codigo, periodoActual)
            .filter { it.sede!!.codigo == usuario.sedeCodigo }
            .map { it.area }.distinct().size

    private fun usuario(codigo: String): Usuario =
        usuarioRepository.findById(codigo).orElse(null)
            ?: throw ApiException(HttpStatus.UNAUTHORIZED, "Tu sesión no es válida. Vuelve a iniciar sesión.")

    private fun autorDelContenido(tipo: String, id: Int): Usuario = when (tipo) {
        TIPO_RESENA -> resenaRepository.findById(id).orElse(null)?.usuario
        TIPO_SUGERENCIA -> sugerenciaRepository.findById(id).orElse(null)?.usuario
        else -> evaluacionDocenteRepository.findById(id).orElse(null)?.usuario
    } ?: throw ApiException(HttpStatus.NOT_FOUND, "La publicación no existe")

    private fun ocultar(tipo: String, id: Int) {
        when (tipo) {
            TIPO_RESENA -> resenaRepository.findById(id).ifPresent { it.oculta = true }
            TIPO_SUGERENCIA -> sugerenciaRepository.findById(id).ifPresent { it.oculta = true }
            else -> evaluacionDocenteRepository.findById(id).ifPresent { it.oculta = true }
        }
    }

    private fun revisarSuspension(autor: Usuario) {
        val ocultas = resenaRepository.countByUsuarioCodigoAndOcultaTrue(autor.codigo) +
            sugerenciaRepository.countByUsuarioCodigoAndOcultaTrue(autor.codigo) +
            evaluacionDocenteRepository.countByUsuarioCodigoAndOcultaTrue(autor.codigo)
        if (ocultas >= ReglasUsuario.OCULTAS_PARA_SUSPENDER) autor.suspendido = true
    }

    private fun aPublicacion(s: Sugerencia, codigoUsuario: String?) = PublicacionResponse(
        id = s.idSugerencia!!, tipo = TIPO_SUGERENCIA,
        autor = autor(s.usuario!!, s.esAnonima), rol = s.usuario!!.rol,
        texto = s.texto, promedio = 0.0, fecha = s.fecha.toString(),
        propia = s.usuario!!.codigo == codigoUsuario
    )

    private fun aResponse(e: EvaluacionDocente) = EvaluacionDocenteResponse(
        e.idEvaluacion!!, e.codigoDocente, e.periodo, e.promedio, e.esAnonima, e.fecha.toString()
    )

    // RN07: si es anónima se oculta el nombre, pero la cuenta queda registrada
    private fun autor(u: Usuario, anonima: Boolean): String {
        if (anonima) return "Anónimo"
        val partes = u.nombreCompleto.trim().split(Regex("\\s+"))
        return if (partes.size < 2) partes.first() else "${partes.first()} ${partes.last().first()}."
    }

    companion object {
        const val TIPO_RESENA = "RESENA"
        const val TIPO_SUGERENCIA = "SUGERENCIA"
        const val TIPO_DOCENTE = "DOCENTE"
        const val REPORTES_PARA_OCULTAR = 3L
        val MOTIVOS = listOf("OFENSIVO", "FALSO", "DATOS_PERSONALES", "SPAM")
    }
}
