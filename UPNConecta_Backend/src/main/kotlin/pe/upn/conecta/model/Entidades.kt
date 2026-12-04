package pe.upn.conecta.model

import jakarta.persistence.CollectionTable
import jakarta.persistence.Column
import jakarta.persistence.ElementCollection
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.MapKeyColumn
import jakarta.persistence.Table
import java.time.LocalDate
import java.time.LocalDateTime

/*
 * Entidades JPA según el diagrama E-R de la S08.
 * Los nombres de columnas coinciden con V1__crear_tablas.sql.
 */

@Entity
@Table(name = "universidad")
class Universidad(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_universidad")
    var idUniversidad: Int? = null,
    var nombre: String = "",
    var siglas: String = "",
    @Column(name = "dominio_correo")
    var dominioCorreo: String = "",
    // Color con el que la app se pinta para los usuarios de esta universidad
    @Column(name = "color_acento")
    var colorAcento: String = "#FFD100"
)

/** Dominios de correo con los que se puede ingresar (una universidad puede tener varios). */
@Entity
@Table(name = "dominio_permitido")
class DominioPermitido(
    @Id
    var dominio: String = "",
    @Column(name = "id_universidad")
    var idUniversidad: Int = 0,
    // false: la universidad está registrada, pero la app todavía no tiene sus sedes
    var activo: Boolean = false
)

@Entity
@Table(name = "sede")
class Sede(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_sede")
    var idSede: Int? = null,
    @Column(name = "id_universidad")
    var idUniversidad: Int = 0,
    var codigo: String = "",
    var nombre: String = "",
    var direccion: String = "",
    var ciudad: String = "Lima",
    var latitud: Double? = null,
    var longitud: Double? = null
)

/** Docente que los alumnos pueden evaluar. Hoy son datos de ejemplo cargados en la V5. */
@Entity
@Table(name = "docente")
class Docente(
    @Id
    var codigo: String = "",
    var nombre: String = "",
    var curso: String = "",
    var facultad: String = "",
    @Column(name = "sede_codigo")
    var sedeCodigo: String = ""
)

@Entity
@Table(name = "usuario")
class Usuario(
    @Id
    var codigo: String = "",
    @Column(name = "id_universidad")
    var idUniversidad: Int = 0,
    var correo: String = "",
    @Column(name = "nombre_completo")
    var nombreCompleto: String = "",
    var rol: String = "",
    var verificado: Boolean = false,
    // null cuando la cuenta se creó con Microsoft (no tiene contraseña propia)
    @Column(name = "clave_hash")
    var claveHash: String? = null,
    @Column(name = "sede_codigo")
    var sedeCodigo: String? = null,
    // CORREO = registro con contraseña, MICROSOFT = inicio con la cuenta institucional
    var proveedor: String = "CORREO",
    // null mientras la persona no acepte los Términos y Condiciones
    @Column(name = "terminos_aceptados")
    var terminosAceptados: LocalDateTime? = null,
    // true cuando la comunidad le ocultó 3 publicaciones: ya no puede publicar (uso indebido)
    var suspendido: Boolean = false
)

@Entity
@Table(name = "criterio")
class Criterio(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_criterio")
    var idCriterio: Int? = null,
    var area: String = "",
    var nombre: String = "",
    var orden: Int = 0
)

/**
 * Reseña (evaluación) que un usuario hace de un área de una sede.
 * Las calificaciones por criterio se guardan en la tabla CALIFICACION
 * como un mapa idCriterio -> puntaje.
 */
@Entity
@Table(name = "resena")
class Resena(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_resena")
    var idResena: Int? = null,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_usuario")
    var usuario: Usuario? = null,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_sede")
    var sede: Sede? = null,

    var area: String = "",
    var periodo: String = "",
    var experiencia: Int = 0,
    var comentario: String? = null,
    @Column(name = "es_anonima")
    var esAnonima: Boolean = false,
    @Column(name = "sin_reciclaje")
    var sinReciclaje: Boolean = false,
    // true cuando recibió 3 reportes: deja de mostrarse a la comunidad
    var oculta: Boolean = false,
    var fecha: LocalDateTime = LocalDateTime.now(),

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "calificacion", joinColumns = [JoinColumn(name = "id_resena")])
    @MapKeyColumn(name = "id_criterio")
    @Column(name = "puntaje")
    var calificaciones: MutableMap<Int, Int> = mutableMapOf()
)

/** Evaluación de un docente (HU3.02): una por alumno, docente y ciclo. */
@Entity
@Table(name = "evaluacion_docente")
class EvaluacionDocente(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_evaluacion")
    var idEvaluacion: Int? = null,
    @Column(name = "codigo_docente")
    var codigoDocente: String = "",
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_usuario")
    var usuario: Usuario? = null,
    var periodo: String = "",
    var metodologia: Int = 0,
    var puntualidad: Int = 0,
    @Column(name = "dominio_tema")
    var dominioTema: Int = 0,
    var respeto: Int = 0,
    var comentario: String? = null,
    @Column(name = "es_anonima")
    var esAnonima: Boolean = true,
    var oculta: Boolean = false,
    var fecha: LocalDateTime = LocalDateTime.now()
) {
    val promedio: Double
        get() = Math.round((metodologia + puntualidad + dominioTema + respeto) / 4.0 * 10) / 10.0
}

/** Comentario o propuesta de mejora sobre un área de la sede (HU3.03). */
@Entity
@Table(name = "sugerencia")
class Sugerencia(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_sugerencia")
    var idSugerencia: Int? = null,
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_usuario")
    var usuario: Usuario? = null,
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_sede")
    var sede: Sede? = null,
    var area: String = "",
    var periodo: String = "",
    var texto: String = "",
    @Column(name = "es_anonima")
    var esAnonima: Boolean = false,
    var oculta: Boolean = false,
    var fecha: LocalDateTime = LocalDateTime.now()
)

/** Reporte de contenido ofensivo o falso (HU7.01). */
@Entity
@Table(name = "reporte")
class Reporte(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_reporte")
    var idReporte: Int? = null,
    var tipo: String = "",
    @Column(name = "id_contenido")
    var idContenido: Int = 0,
    @Column(name = "id_usuario")
    var idUsuario: String = "",
    var motivo: String = "",
    var fecha: LocalDateTime = LocalDateTime.now()
)

@Entity
@Table(name = "sorteo")
class Sorteo(
    @Id
    @Column(name = "id_sorteo")
    var idSorteo: String = "",
    var titulo: String = "",
    var detalle: String = "",
    @Column(name = "fecha_cierre")
    var fechaCierre: LocalDate = LocalDate.now()
)

@Entity
@Table(name = "inscripcion_sorteo")
class InscripcionSorteo(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_inscripcion")
    var idInscripcion: Int? = null,
    @Column(name = "id_sorteo")
    var idSorteo: String = "",
    @Column(name = "id_usuario")
    var idUsuario: String = "",
    var fecha: LocalDateTime = LocalDateTime.now()
)
