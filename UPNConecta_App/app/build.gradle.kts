import groovy.json.JsonSlurper
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// La API key de Google Maps se lee de maps.properties (va en el zip entregado, no en GitHub)
// o, si no está, de local.properties. En ambos casos: MAPS_API_KEY=...
val propiedadesLocales = Properties().apply {
    listOf("maps.properties", "local.properties").forEach { nombre ->
        val archivo = rootProject.file(nombre)
        if (archivo.exists()) archivo.inputStream().use { load(it) }
    }
}

// Llave de depuración compartida del grupo: así el APK se firma con la misma huella SHA-1
// en cualquier PC y el mapa (clave restringida a esa huella) se ve también al compilar el zip.
val llaveGrupo = file("firma/debug.keystore")

// Firebase (notificaciones): los datos salen del google-services.json que se descarga
// de la consola de Firebase. Se leen aquí para no depender del plugin de Google Services.
// Si el archivo no está, la app compila igual y simplemente no recibe notificaciones.
val firebase: Map<String, String> = run {
    val archivo = file("google-services.json")
    if (!archivo.exists()) return@run emptyMap()
    @Suppress("UNCHECKED_CAST")
    val json = JsonSlurper().parse(archivo) as Map<String, Any?>
    val proyecto = json["project_info"] as Map<String, Any?>
    val clientes = json["client"] as List<Map<String, Any?>>
    val cliente = clientes.firstOrNull {
        val info = it["client_info"] as Map<String, Any?>
        val android = info["android_client_info"] as Map<String, Any?>
        android["package_name"] == "pe.grupo8.campusconecta"
    } ?: return@run emptyMap()
    val info = cliente["client_info"] as Map<String, Any?>
    val claves = cliente["api_key"] as List<Map<String, Any?>>
    mapOf(
        "APP_ID" to info["mobilesdk_app_id"].toString(),
        "API_KEY" to claves.first()["current_key"].toString(),
        "PROJECT_ID" to proyecto["project_id"].toString(),
        "SENDER_ID" to proyecto["project_number"].toString()
    )
}

android {
    // El paquete del código sigue siendo com.example.upnconecta; lo que cambió en la T3
    // es el identificador de la app instalada (y el nombre que ve el usuario)
    namespace = "com.example.upnconecta"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "pe.grupo8.campusconecta"
        minSdk = 24
        targetSdk = 37
        versionCode = 3
        versionName = "3.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        manifestPlaceholders["MAPS_API_KEY"] =
            propiedadesLocales.getProperty("MAPS_API_KEY", "")

        // URL del backend (Spring Boot). Por defecto usa el servicio publicado en Render;
        // para probar con el backend en la PC se define API_URL=http://10.0.2.2:8080/api/ en local.properties
        val apiUrl = propiedadesLocales.getProperty("API_URL", "https://upnconecta-backend.onrender.com/api/")
        buildConfigField("String", "API_URL", "\"$apiUrl\"")

        listOf("APP_ID", "API_KEY", "PROJECT_ID", "SENDER_ID").forEach { campo ->
            buildConfigField("String", "FIREBASE_$campo", "\"${firebase[campo] ?: ""}\"")
        }
    }

    signingConfigs {
        getByName("debug") {
            if (llaveGrupo.exists()) {
                storeFile = llaveGrupo
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.foundation.layout)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.maps.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    // Consumo del backend con Retrofit (S09)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp.logging.interceptor)
    // Firebase Cloud Messaging: avisos de sorteos y novedades de la sede (T3)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
