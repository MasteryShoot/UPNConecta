package pe.upn.conecta.repository

import org.springframework.data.jpa.repository.JpaRepository
import pe.upn.conecta.model.Criterio
import pe.upn.conecta.model.EvaluacionDocente
import pe.upn.conecta.model.InscripcionSorteo
import pe.upn.conecta.model.Reporte
import pe.upn.conecta.model.Sorteo
import pe.upn.conecta.model.Sugerencia
import pe.upn.conecta.model.Docente
import pe.upn.conecta.model.DominioPermitido
import pe.upn.conecta.model.Resena
import pe.upn.conecta.model.Sede
import pe.upn.conecta.model.Universidad
import pe.upn.conecta.model.Usuario

// Spring Data JPA genera las consultas parametrizadas a partir del nombre del método

interface UniversidadRepository : JpaRepository<Universidad, Int> {
    fun findBySiglasIgnoreCase(siglas: String): Universidad?
}

interface DominioPermitidoRepository : JpaRepository<DominioPermitido, String>

interface SedeRepository : JpaRepository<Sede, Int> {
    fun findByCodigo(codigo: String): Sede?
    fun findByIdUniversidadOrderByIdSede(idUniversidad: Int): List<Sede>
}

interface DocenteRepository : JpaRepository<Docente, String> {
    fun findBySedeCodigoOrderByNombre(sedeCodigo: String): List<Docente>
    fun findBySedeCodigoInOrderByNombre(sedes: List<String>): List<Docente>
}

interface UsuarioRepository : JpaRepository<Usuario, String> {
    fun findByCorreo(correo: String): Usuario?
}

interface CriterioRepository : JpaRepository<Criterio, Int> {
    fun findByAreaOrderByOrden(area: String): List<Criterio>
}

interface ResenaRepository : JpaRepository<Resena, Int> {
    fun findByUsuarioCodigoAndSedeCodigoAndAreaAndPeriodo(
        codigoUsuario: String, codigoSede: String, area: String, periodo: String
    ): Resena?

    fun findBySedeCodigoAndAreaAndPeriodoOrderByFechaDesc(
        codigoSede: String, area: String, periodo: String
    ): List<Resena>

    fun findBySedeIdUniversidadAndAreaAndPeriodo(idUniversidad: Int, area: String, periodo: String): List<Resena>
    fun findByUsuarioCodigoAndPeriodo(codigoUsuario: String, periodo: String): List<Resena>
    fun findByUsuarioCodigo(codigoUsuario: String): List<Resena>
    fun countByUsuarioCodigoAndOcultaTrue(codigoUsuario: String): Long
}

interface EvaluacionDocenteRepository : JpaRepository<EvaluacionDocente, Int> {
    fun findByCodigoDocenteAndPeriodoOrderByFechaDesc(codigoDocente: String, periodo: String): List<EvaluacionDocente>
    fun findByCodigoDocenteAndUsuarioCodigoAndPeriodo(codigoDocente: String, codigoUsuario: String, periodo: String): EvaluacionDocente?
    fun findByUsuarioCodigo(codigoUsuario: String): List<EvaluacionDocente>
    fun countByUsuarioCodigoAndOcultaTrue(codigoUsuario: String): Long
}

interface SugerenciaRepository : JpaRepository<Sugerencia, Int> {
    fun findBySedeCodigoAndAreaAndPeriodoAndOcultaFalseOrderByFechaDesc(codigoSede: String, area: String, periodo: String): List<Sugerencia>
    fun findByUsuarioCodigoAndSedeCodigoAndAreaAndPeriodo(codigoUsuario: String, codigoSede: String, area: String, periodo: String): Sugerencia?
    fun findByUsuarioCodigo(codigoUsuario: String): List<Sugerencia>
    fun countByUsuarioCodigoAndOcultaTrue(codigoUsuario: String): Long
}

interface ReporteRepository : JpaRepository<Reporte, Int> {
    fun existsByTipoAndIdContenidoAndIdUsuario(tipo: String, idContenido: Int, idUsuario: String): Boolean
    fun countByTipoAndIdContenido(tipo: String, idContenido: Int): Long
    fun findByIdUsuario(idUsuario: String): List<Reporte>
}

interface SorteoRepository : JpaRepository<Sorteo, String>

interface InscripcionSorteoRepository : JpaRepository<InscripcionSorteo, Int> {
    fun countByIdSorteo(idSorteo: String): Long
    fun existsByIdSorteoAndIdUsuario(idSorteo: String, idUsuario: String): Boolean
    fun findByIdUsuario(idUsuario: String): List<InscripcionSorteo>
}
