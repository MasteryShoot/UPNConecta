package pe.upn.conecta.service

import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import pe.upn.conecta.config.ApiException
import pe.upn.conecta.dto.MisDatosResponse
import pe.upn.conecta.dto.UsuarioResponse
import pe.upn.conecta.model.Usuario
import pe.upn.conecta.repository.EvaluacionDocenteRepository
import pe.upn.conecta.repository.InscripcionSorteoRepository
import pe.upn.conecta.repository.ReporteRepository
import pe.upn.conecta.repository.ResenaRepository
import pe.upn.conecta.repository.SugerenciaRepository
import pe.upn.conecta.repository.UniversidadRepository
import pe.upn.conecta.repository.UsuarioRepository

/**
 * Derechos ARCO de la Ley N.° 29733 de Protección de Datos Personales:
 * Acceso (ver mis datos), Rectificación (corregir el nombre), Cancelación (eliminar la cuenta)
 * y Oposición (en la app: publicar como anónimo y apagar las notificaciones).
 */
@Service
class PrivacidadService(
    private val usuarioRepository: UsuarioRepository,
    private val universidadRepository: UniversidadRepository,
    private val resenaRepository: ResenaRepository,
    private val evaluacionDocenteRepository: EvaluacionDocenteRepository,
    private val sugerenciaRepository: SugerenciaRepository,
    private val reporteRepository: ReporteRepository,
    private val inscripcionRepository: InscripcionSorteoRepository,
    private val authService: AuthService
) {

    /** Acceso: todo lo que la API guarda de la persona. */
    @Transactional(readOnly = true)
    fun misDatos(codigo: String): MisDatosResponse {
        val u = usuario(codigo)
        val resenas = resenaRepository.findByUsuarioCodigo(codigo)
        val docentes = evaluacionDocenteRepository.findByUsuarioCodigo(codigo)
        val sugerencias = sugerenciaRepository.findByUsuarioCodigo(codigo)
        val detalle = resenas.map { "Evaluación de ${it.area} en ${it.sede!!.nombre} (${it.periodo})" } +
            docentes.map { "Evaluación del docente ${it.codigoDocente} (${it.periodo})" } +
            sugerencias.map { "Sugerencia sobre ${it.area} en ${it.sede!!.nombre} (${it.periodo})" }
        return MisDatosResponse(
            cuenta = respuesta(u),
            terminosAceptadosEl = u.terminosAceptados?.toString(),
            evaluacionesDeAreas = resenas.size,
            evaluacionesDeDocentes = docentes.size,
            sugerencias = sugerencias.size,
            reportesEnviados = reporteRepository.findByIdUsuario(codigo).size,
            sorteosInscritos = inscripcionRepository.findByIdUsuario(codigo).size,
            suspendido = u.suspendido,
            detalle = detalle
        )
    }

    /** Rectificación: corregir el nombre con el que aparece en sus opiniones públicas. */
    @Transactional
    fun rectificar(codigo: String, nombreCompleto: String): UsuarioResponse {
        val limpio = nombreCompleto.trim().replace(Regex("\\s+"), " ")
        if (Moderacion.esOfensivo(limpio)) {
            throw ApiException(HttpStatus.BAD_REQUEST, "El nombre no puede contener lenguaje ofensivo")
        }
        val u = usuario(codigo)
        u.nombreCompleto = limpio
        return respuesta(u)
    }

    /**
     * Cancelación: elimina la cuenta y todo lo que publicó. Los reportes que la persona
     * envió también se borran; los que recibió su contenido desaparecen con él.
     */
    @Transactional
    fun eliminarCuenta(codigo: String) {
        val u = usuario(codigo)
        inscripcionRepository.deleteAll(inscripcionRepository.findByIdUsuario(codigo))
        reporteRepository.deleteAll(reporteRepository.findByIdUsuario(codigo))
        sugerenciaRepository.deleteAll(sugerenciaRepository.findByUsuarioCodigo(codigo))
        evaluacionDocenteRepository.deleteAll(evaluacionDocenteRepository.findByUsuarioCodigo(codigo))
        resenaRepository.deleteAll(resenaRepository.findByUsuarioCodigo(codigo))
        usuarioRepository.delete(u)
    }

    private fun usuario(codigo: String): Usuario =
        usuarioRepository.findById(codigo).orElse(null)
            ?: throw ApiException(HttpStatus.UNAUTHORIZED, "Tu sesión no es válida. Vuelve a iniciar sesión.")

    private fun respuesta(u: Usuario) =
        authService.aResponse(u, universidadRepository.findById(u.idUniversidad).get())
}
