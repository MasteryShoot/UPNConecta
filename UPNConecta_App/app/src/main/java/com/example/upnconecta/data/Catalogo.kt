package com.example.upnconecta.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.upnconecta.data.local.HistorialDb
import com.example.upnconecta.data.remote.ApiService
import com.example.upnconecta.data.remote.RetrofitClient
import com.example.upnconecta.data.remote.llamarApi
import com.example.upnconecta.ui.theme.Acento

/**
 * Sedes y docentes de la universidad del usuario.
 *
 * Antes estaban fijos en DatosDemo y solo eran de la UPN. Ahora vienen del backend
 * y se guardan en SQLite, así la app sigue mostrando las sedes aunque no haya internet.
 * Orden en que se buscan: memoria -> SQLite -> API (y si nada de eso hay, los datos de la T1).
 *
 * Los valores son estados de Compose: cuando llegan las sedes de la API, las pantallas
 * que las muestran se vuelven a dibujar solas.
 */
object Catalogo {

    var universidad by mutableStateOf(Universidad.PREDETERMINADA)
        private set

    var sedes by mutableStateOf<List<Sede>>(emptyList())
        private set

    var docentes by mutableStateOf<List<Docente>>(emptyList())
        private set

    private var db: HistorialDb? = null
    private var ultimaActualizacion = 0L
    private val api: ApiService get() = RetrofitClient.api

    /** Se llama al abrir la app y cada vez que alguien inicia sesión. Solo lee el teléfono. */
    fun iniciar(context: Context) {
        val base = db ?: HistorialDb(context.applicationContext).also { db = it }
        usar(Preferencias(context).universidadActual(), base)
    }

    /** Cambia a la universidad de la cuenta que acaba de entrar. */
    fun cambiarUniversidad(context: Context, nueva: Universidad) {
        val base = db ?: HistorialDb(context.applicationContext).also { db = it }
        usar(nueva, base)
    }

    private fun usar(nueva: Universidad, base: HistorialDb) {
        if (nueva.siglas != universidad.siglas) ultimaActualizacion = 0L
        universidad = nueva
        Acento.cambiar(nueva.color)
        sedes = base.sedesGuardadas(nueva.siglas).ifEmpty { respaldo(nueva.siglas) }
        docentes = base.docentesGuardados(nueva.siglas).ifEmpty { respaldoDocentes(nueva.siglas) }
    }

    /** Trae de la API las sedes y los docentes de la universidad y actualiza la copia local. */
    suspend fun actualizar(): Result<Unit> {
        val siglas = universidad.siglas
        val nuevasSedes = llamarApi { api.sedes(siglas) }.getOrElse { return Result.failure(it) }
            .map {
                Sede(
                    id = it.codigo,
                    nombre = it.nombre,
                    ciudad = it.ciudad,
                    direccion = it.direccion,
                    latitud = it.latitud ?: 0.0,
                    longitud = it.longitud ?: 0.0,
                    imagen = "sede_" + it.codigo,
                    universidad = it.universidad.ifBlank { siglas }
                )
            }
        val nuevosDocentes = llamarApi { api.docentes(siglas) }.getOrElse { emptyList() }
            .map { Docente(it.codigo, it.nombre, it.curso, it.facultad, it.sedeCodigo) }

        if (nuevasSedes.isNotEmpty()) {
            sedes = nuevasSedes
            db?.guardarSedes(siglas, nuevasSedes)
        }
        if (nuevosDocentes.isNotEmpty()) {
            docentes = nuevosDocentes
            db?.guardarDocentes(siglas, nuevosDocentes)
        }
        ultimaActualizacion = System.currentTimeMillis()
        return Result.success(Unit)
    }

    /** Igual que actualizar(), pero no vuelve a llamar a la API si lo hizo hace menos de 10 minutos. */
    suspend fun actualizarSiHaceFalta() {
        if (System.currentTimeMillis() - ultimaActualizacion > 10 * 60_000L) actualizar()
    }

    /**
     * Sede por su código. Si no se encuentra (por ejemplo, la cuenta todavía no eligió sede)
     * devuelve la primera de la universidad para que ninguna pantalla se quede sin datos.
     */
    fun sede(id: String?): Sede =
        sedes.firstOrNull { it.id == id }
            ?: sedes.firstOrNull()
            ?: Sede(id ?: "", "Sede", "Lima", "", -12.0464, -77.0428, "", universidad.siglas)

    fun docente(codigo: String?): Docente? = docentes.firstOrNull { it.codigo == codigo }

    // Sin internet y sin nada guardado: la UPN todavía tiene sus datos de la T1 dentro de la app
    private fun respaldo(siglas: String): List<Sede> =
        if (siglas == "UPN") DatosDemo.sedes else emptyList()

    private fun respaldoDocentes(siglas: String): List<Docente> =
        if (siglas == "UPN") DatosDemo.docentes else emptyList()
}
