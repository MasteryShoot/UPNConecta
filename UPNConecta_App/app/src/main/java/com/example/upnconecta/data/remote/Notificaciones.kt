package com.example.upnconecta.data.remote

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.example.upnconecta.BuildConfig
import com.example.upnconecta.R
import com.example.upnconecta.inicio.SplashActivity
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Firebase Cloud Messaging (T3).
 *
 * Usamos temas (topics) en vez de guardar el token de cada teléfono: la app se suscribe a
 * "todos", al de su universidad (univ_upc) y al de su sede (sede_upc_monterrico).
 * Así, desde la consola de Firebase se puede avisar de un sorteo solo a una sede.
 */
object Notificaciones {

    const val CANAL = "novedades"
    private const val PREFS = "upn_conecta_avisos"
    private const val TAG = "Notificaciones"

    /** false si la app se compiló sin google-services.json: todo lo demás sigue funcionando. */
    val disponible: Boolean
        get() = BuildConfig.FIREBASE_APP_ID.isNotBlank()

    fun iniciar(context: Context) {
        crearCanal(context)
        if (!disponible || FirebaseApp.getApps(context).isNotEmpty()) return
        val opciones = FirebaseOptions.Builder()
            .setApplicationId(BuildConfig.FIREBASE_APP_ID)
            .setApiKey(BuildConfig.FIREBASE_API_KEY)
            .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
            .setGcmSenderId(BuildConfig.FIREBASE_SENDER_ID)
            .build()
        FirebaseApp.initializeApp(context, opciones)
    }

    /** Android 13 en adelante pide permiso para mostrar notificaciones. */
    fun tienePermiso(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * Deja al teléfono suscrito solo a los temas que corresponden. Se llama al entrar al Home,
     * al cambiar de sede y al activar o desactivar los avisos en el Perfil.
     */
    fun actualizarTemas(context: Context, universidad: String, sede: String, activas: Boolean) {
        if (!disponible) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val anteriores = prefs.getStringSet("temas", emptySet()) ?: emptySet()
        val nuevos = if (activas) setOf("todos", tema("univ", universidad), tema("sede", sede)) else emptySet()

        val mensajeria = FirebaseMessaging.getInstance()
        (anteriores - nuevos).forEach { mensajeria.unsubscribeFromTopic(it) }
        (nuevos - anteriores).forEach { t ->
            mensajeria.subscribeToTopic(t).addOnFailureListener { Log.w(TAG, "No se pudo suscribir a $t") }
        }
        prefs.edit { putStringSet("temas", nuevos) }
    }

    // Los temas solo aceptan letras, números y - _ . ~ %
    private fun tema(prefijo: String, valor: String) =
        prefijo + "_" + valor.lowercase().replace(Regex("[^a-z0-9_.~-]"), "_")

    private fun crearCanal(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val canal = NotificationChannel(CANAL, "Sorteos y novedades", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Avisos de sorteos y novedades de tu sede"
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
    }

    fun mostrar(context: Context, titulo: String, texto: String) {
        if (!tienePermiso(context)) return
        val abrir = PendingIntent.getActivity(
            context, 0,
            Intent(context, SplashActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE
        )
        val aviso = NotificationCompat.Builder(context, CANAL)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setContentIntent(abrir)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(System.currentTimeMillis().toInt(), aviso)
        } catch (e: SecurityException) {
            // El usuario quitó el permiso justo ahora: no se muestra nada
        }
    }
}

/**
 * Recibe los avisos de Firebase. Con la app cerrada, Android muestra la notificación solo;
 * este servicio se encarga de mostrarla cuando la app está abierta.
 */
class AvisosService : FirebaseMessagingService() {

    override fun onMessageReceived(mensaje: RemoteMessage) {
        val titulo = mensaje.notification?.title ?: mensaje.data["titulo"] ?: "Campus Conecta"
        val texto = mensaje.notification?.body ?: mensaje.data["texto"] ?: return
        Notificaciones.mostrar(this, titulo, texto)
    }

    // Con temas no hace falta enviar el token al backend
    override fun onNewToken(token: String) = Unit
}
