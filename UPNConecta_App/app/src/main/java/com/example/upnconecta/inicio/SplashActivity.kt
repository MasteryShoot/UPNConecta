package com.example.upnconecta.inicio

import androidx.compose.ui.graphics.Brush
import com.example.upnconecta.ui.theme.Indigo
import com.example.upnconecta.ui.theme.IndigoOscuro
import com.example.upnconecta.ui.theme.Blanco
import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.upnconecta.R
import com.example.upnconecta.data.Preferencias
import com.example.upnconecta.sede.ElegirSedeActivity
import com.example.upnconecta.usuario.TerminosActivity
import com.example.upnconecta.ui.theme.Amarillo
import com.example.upnconecta.ui.theme.GrisTexto
import com.example.upnconecta.ui.theme.Negro
import com.example.upnconecta.ui.theme.NegroSuave
import com.example.upnconecta.ui.theme.pantallaConecta
import com.example.upnconecta.usuario.LoginActivity
import kotlinx.coroutines.delay

@SuppressLint("CustomSplashScreen")
class SplashActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        pantallaConecta(barraOscura = true) {
            LaunchedEffect(Unit) {
                delay(2000)
                irSiguientePantalla()
            }
            PantallaSplash()
        }
    }

    /**
     * Si el usuario marcó "Recordarme" entra directo; si no, va al Login.
     * Una sesión recordada que no aceptó los Términos o no eligió sede retoma ese paso.
     */
    private fun irSiguientePantalla() {
        val preferencias = Preferencias(this)
        val destino = when {
            !preferencias.sesionRecordada() -> LoginActivity::class.java
            !preferencias.terminosAceptados() -> TerminosActivity::class.java
            !preferencias.tieneSede() -> ElegirSedeActivity::class.java
            else -> HomeActivity::class.java
        }
        startActivity(Intent(this, destino))
        finish()
    }
}

@Composable
fun PantallaSplash() {
    val animacion = rememberInfiniteTransition(label = "carga")
    val avance = animacion.animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "barra"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(IndigoOscuro, Indigo)))
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(R.drawable.ic_logo_campus),
                contentDescription = "Logo Campus Conecta",
                modifier = Modifier.size(96.dp)
            )
            Spacer(Modifier.height(20.dp))
            Text("Campus Conecta", color = Blanco, fontSize = 32.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text("Tu experiencia universitaria, en un solo lugar", color = Blanco.copy(alpha = 0.75f), fontSize = 14.sp)
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier
                    .width(56.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Blanco.copy(alpha = 0.25f))
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = avance.value
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                        }
                        .background(Blanco)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text("UPN · UPC · UTP · Universidad de Lima", color = Blanco.copy(alpha = 0.75f), fontSize = 12.sp)
        }
    }
}
