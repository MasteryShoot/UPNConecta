package com.example.upnconecta.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.upnconecta.data.Docente
import com.example.upnconecta.data.MiEvaluacion
import com.example.upnconecta.data.Sede

/**
 * Base SQLite local "upn_conecta.db".
 *
 * No guarda la sesión (eso queda en SharedPreferences): guarda el historial de
 * evaluaciones del usuario para mostrarlo en el Perfil aunque no haya internet,
 * las sedes que el usuario consultó hace poco y, desde la T3, una copia de las
 * sedes y docentes de cada universidad que llegaron de la API.
 */
class HistorialDb(context: Context) :
    SQLiteOpenHelper(context, NOMBRE_DB, null, VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $T_HISTORIAL (
                id          INTEGER PRIMARY KEY AUTOINCREMENT,
                correo      TEXT    NOT NULL,
                tipo        TEXT    NOT NULL,      -- AREA o DOCENTE
                referencia  TEXT    NOT NULL,      -- sede|area o código del docente
                titulo      TEXT    NOT NULL,
                subtitulo   TEXT    NOT NULL,
                promedio    REAL    NOT NULL,
                fecha       INTEGER NOT NULL,
                UNIQUE (correo, tipo, referencia)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE $T_VISITAS (
                correo      TEXT    NOT NULL,
                sede        TEXT    NOT NULL,
                fecha       INTEGER NOT NULL,
                PRIMARY KEY (correo, sede)
            )
            """.trimIndent()
        )
        crearCatalogo(db)
    }

    // Versión 2 (T3): solo se agregan las tablas del catálogo, sin borrar el historial
    override fun onUpgrade(db: SQLiteDatabase, anterior: Int, nueva: Int) {
        if (anterior < 2) crearCatalogo(db)
    }

    private fun crearCatalogo(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $T_SEDES (
                codigo      TEXT PRIMARY KEY,
                universidad TEXT NOT NULL,
                nombre      TEXT NOT NULL,
                ciudad      TEXT NOT NULL,
                direccion   TEXT NOT NULL,
                latitud     REAL NOT NULL,
                longitud    REAL NOT NULL,
                orden       INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $T_DOCENTES (
                codigo      TEXT PRIMARY KEY,
                universidad TEXT NOT NULL,
                nombre      TEXT NOT NULL,
                curso       TEXT NOT NULL,
                facultad    TEXT NOT NULL,
                sede        TEXT NOT NULL
            )
            """.trimIndent()
        )
    }

    // ---------------------------------------------------- Catálogo (caché)

    /** Reemplaza las sedes guardadas de una universidad por las que llegaron de la API. */
    fun guardarSedes(universidad: String, sedes: List<Sede>) {
        val base = writableDatabase
        base.beginTransaction()
        try {
            base.delete(T_SEDES, "universidad = ?", arrayOf(universidad))
            sedes.forEachIndexed { i, s ->
                base.insert(T_SEDES, null, ContentValues().apply {
                    put("codigo", s.id)
                    put("universidad", universidad)
                    put("nombre", s.nombre)
                    put("ciudad", s.ciudad)
                    put("direccion", s.direccion)
                    put("latitud", s.latitud)
                    put("longitud", s.longitud)
                    put("orden", i)
                })
            }
            base.setTransactionSuccessful()
        } finally {
            base.endTransaction()
        }
    }

    fun sedesGuardadas(universidad: String): List<Sede> {
        val lista = mutableListOf<Sede>()
        readableDatabase.query(
            T_SEDES, arrayOf("codigo", "nombre", "ciudad", "direccion", "latitud", "longitud"),
            "universidad = ?", arrayOf(universidad), null, null, "orden"
        ).use { c ->
            while (c.moveToNext()) {
                lista += Sede(
                    c.getString(0), c.getString(1), c.getString(2), c.getString(3),
                    c.getDouble(4), c.getDouble(5), "sede_" + c.getString(0), universidad
                )
            }
        }
        return lista
    }

    fun guardarDocentes(universidad: String, docentes: List<Docente>) {
        val base = writableDatabase
        base.beginTransaction()
        try {
            base.delete(T_DOCENTES, "universidad = ?", arrayOf(universidad))
            docentes.forEach { d ->
                base.insert(T_DOCENTES, null, ContentValues().apply {
                    put("codigo", d.codigo)
                    put("universidad", universidad)
                    put("nombre", d.nombre)
                    put("curso", d.curso)
                    put("facultad", d.facultad)
                    put("sede", d.sedeId)
                })
            }
            base.setTransactionSuccessful()
        } finally {
            base.endTransaction()
        }
    }

    fun docentesGuardados(universidad: String): List<Docente> {
        val lista = mutableListOf<Docente>()
        readableDatabase.query(
            T_DOCENTES, arrayOf("codigo", "nombre", "curso", "facultad", "sede"),
            "universidad = ?", arrayOf(universidad), null, null, "nombre"
        ).use { c ->
            while (c.moveToNext()) {
                lista += Docente(c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4))
            }
        }
        return lista
    }

    // ------------------------------------------------------------ Historial

    /** Inserta o reemplaza la evaluación (si se edita, queda una sola fila). */
    fun guardarEvaluacion(correo: String, tipo: String, referencia: String,
                          titulo: String, subtitulo: String, promedio: Float) {
        val valores = ContentValues().apply {
            put("correo", correo)
            put("tipo", tipo)
            put("referencia", referencia)
            put("titulo", titulo)
            put("subtitulo", subtitulo)
            put("promedio", promedio)
            put("fecha", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict(T_HISTORIAL, null, valores, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun eliminarEvaluacion(correo: String, tipo: String, referencia: String) {
        writableDatabase.delete(
            T_HISTORIAL, "correo = ? AND tipo = ? AND referencia = ?",
            arrayOf(correo, tipo, referencia)
        )
    }

    fun historial(correo: String): List<MiEvaluacion> {
        val lista = mutableListOf<MiEvaluacion>()
        readableDatabase.query(
            T_HISTORIAL, arrayOf("titulo", "subtitulo", "promedio", "fecha"),
            "correo = ?", arrayOf(correo), null, null, "fecha DESC"
        ).use { c ->
            while (c.moveToNext()) {
                lista += MiEvaluacion(c.getString(0), c.getString(1), c.getFloat(2), c.getLong(3))
            }
        }
        return lista
    }

    /** Derecho ARCO de cancelación: borra del teléfono el historial y las visitas de la cuenta. */
    fun borrarDatosDe(correo: String) {
        writableDatabase.delete(T_HISTORIAL, "correo = ?", arrayOf(correo))
        writableDatabase.delete(T_VISITAS, "correo = ?", arrayOf(correo))
    }

    // --------------------------------------------------------------- Visitas

    fun registrarVisita(correo: String, sedeId: String) {
        val valores = ContentValues().apply {
            put("correo", correo)
            put("sede", sedeId)
            put("fecha", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict(T_VISITAS, null, valores, SQLiteDatabase.CONFLICT_REPLACE)
    }

    /** Últimas sedes consultadas, de la más reciente a la más antigua. */
    fun sedesRecientes(correo: String, limite: Int = 3): List<String> {
        val lista = mutableListOf<String>()
        readableDatabase.query(
            T_VISITAS, arrayOf("sede"), "correo = ?", arrayOf(correo),
            null, null, "fecha DESC", limite.toString()
        ).use { c -> while (c.moveToNext()) lista += c.getString(0) }
        return lista
    }

    companion object {
        private const val NOMBRE_DB = "upn_conecta.db"
        private const val VERSION = 2
        private const val T_HISTORIAL = "historial_evaluacion"
        private const val T_VISITAS = "sede_visitada"
        private const val T_SEDES = "catalogo_sede"
        private const val T_DOCENTES = "catalogo_docente"
        const val TIPO_AREA = "AREA"
        const val TIPO_DOCENTE = "DOCENTE"
    }
}
