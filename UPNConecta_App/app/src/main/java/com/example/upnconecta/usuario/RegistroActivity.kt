package com.example.upnconecta.usuario

import com.example.upnconecta.ui.theme.SobreAcento
import androidx.compose.runtime.LaunchedEffect
import com.example.upnconecta.data.Sede
import kotlinx.coroutines.delay
import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.upnconecta.data.CuentaRepositorio
import com.example.upnconecta.data.DatosDemo
import com.example.upnconecta.data.Roles
import com.example.upnconecta.ui.componentes.BotonAmarillo
import com.example.upnconecta.ui.componentes.Etiqueta
import com.example.upnconecta.ui.theme.AmarilloSuave
import com.example.upnconecta.ui.theme.Amarillo
import com.example.upnconecta.ui.theme.Blanco
import com.example.upnconecta.ui.theme.Fondo
import com.example.upnconecta.ui.theme.GrisTexto
import com.example.upnconecta.ui.theme.Negro
import com.example.upnconecta.ui.theme.Rojo
import com.example.upnconecta.ui.theme.pantallaConecta
import kotlinx.coroutines.launch

class RegistroActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pantallaConecta {
            PantallaRegistro()
        }
    }
}

@Composable
fun PantallaRegistro() {
    val context = LocalContext.current
    val repositorio = remember { CuentaRepositorio() }
    val alcance = rememberCoroutineScope()
    var enviando by remember { mutableStateOf(false) }

    var nombre by remember { mutableStateOf("") }
    var correo by remember { mutableStateOf("") }
    var sedeId by remember { mutableStateOf("") }
    var contrasena by remember { mutableStateOf("") }
    var confirmar by remember { mutableStateOf("") }
    var aceptaTerminos by remember { mutableStateOf(false) }
    var menuSedes by remember { mutableStateOf(false) }
    var verTerminos by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val rolDetectado = Roles.rolDeCorreo(correo)

    // Las sedes dependen de la universidad del correo: se piden a la API cuando se termina de escribir
    var sedesUniversidad by remember { mutableStateOf<List<Sede>>(emptyList()) }
    val dominio = correo.substringAfter("@", "").trim().lowercase()
    LaunchedEffect(dominio) {
        sedesUniversidad = emptyList()
        if (!dominio.contains(".")) return@LaunchedEffect
        delay(600)
        repositorio.sedesDe(correo).onSuccess { lista ->
            sedesUniversidad = lista
            if (lista.none { it.id == sedeId }) sedeId = ""
        }
    }

    fun registrar() {
        error = when {
            nombre.isBlank() || correo.isBlank() || sedeId.isEmpty() ||
                contrasena.isEmpty() || confirmar.isEmpty() -> "Complete todos los campos"
            rolDetectado == null -> "Ingrese su correo institucional (por ejemplo, N00123456@upn.pe)"
            contrasena.length < 6 -> "La contraseña debe tener al menos 6 caracteres"
            contrasena != confirmar -> "Las contraseñas no coinciden"
            !aceptaTerminos -> "Debe aceptar los términos y condiciones"
            else -> null
        }
        if (error != null || enviando) return
        // RN03 (una cuenta por correo) la valida el backend: responde 409 si ya existe
        enviando = true
        alcance.launch {
            repositorio.registrar(nombre, correo, sedeId, contrasena).fold(
                onSuccess = {
                    Toast.makeText(context, "Cuenta creada correctamente. Inicia sesión.", Toast.LENGTH_SHORT).show()
                    // Regresa al Login (diagrama: Registro ↔ Login)
                    (context as? Activity)?.finish()
                },
                onFailure = { error = it.message }
            )
            enviando = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Fondo)
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Text("Crear cuenta", style = MaterialTheme.typography.headlineMedium)
        Text("Regístrate para calificar tu campus", color = GrisTexto, fontSize = 14.sp)
        Spacer(Modifier.height(24.dp))

        EtiquetaCampo("NOMBRE COMPLETO")
        OutlinedTextField(
            value = nombre, onValueChange = { nombre = it },
            placeholder = { Text("Ej. Juan Pérez") }, singleLine = true,
            shape = RoundedCornerShape(12.dp), colors = coloresCampo(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(14.dp))

        EtiquetaCampo("CORREO INSTITUCIONAL")
        OutlinedTextField(
            value = correo, onValueChange = { correo = it.trim() },
            placeholder = { Text("Ej. N00123456@upn.pe") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            shape = RoundedCornerShape(12.dp), colors = coloresCampo(),
            modifier = Modifier.fillMaxWidth()
        )
        // RN02: se muestra el rol que se asignará según el correo
        if (correo.contains("@")) {
            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (rolDetectado != null) {
                    Text("Te registrarás como ", fontSize = 12.sp, color = GrisTexto)
                    Etiqueta(rolDetectado, fondo = AmarilloSuave)
                } else {
                    Text("Solo se aceptan correos @upn.pe", fontSize = 12.sp, color = Rojo)
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        EtiquetaCampo("SEDE (CAMPUS)")
        Box {
            OutlinedTextField(
                value = sedesUniversidad.firstOrNull { it.id == sedeId }?.titulo ?: "",
                onValueChange = {},
                readOnly = true,
                placeholder = { Text("Selecciona tu sede") },
                trailingIcon = { Icon(Icons.Filled.ArrowDropDown, null) },
                shape = RoundedCornerShape(12.dp), colors = coloresCampo(),
                modifier = Modifier.fillMaxWidth()
            )
            Box(
                Modifier
                    .matchParentSize()
                    .clickable { menuSedes = true }
            )
            DropdownMenu(
                expanded = menuSedes,
                onDismissRequest = { menuSedes = false },
                containerColor = Blanco
            ) {
                if (sedesUniversidad.isEmpty()) {
                    DropdownMenuItem(text = { Text("Escribe primero tu correo institucional") }, onClick = { menuSedes = false })
                }
                sedesUniversidad.forEach { sede ->
                    DropdownMenuItem(
                        text = { Text("${sede.titulo} · ${sede.ciudad}") },
                        onClick = { sedeId = sede.id; menuSedes = false }
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        EtiquetaCampo("CONTRASEÑA")
        OutlinedTextField(
            value = contrasena, onValueChange = { contrasena = it },
            placeholder = { Text("Mínimo 6 caracteres") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            shape = RoundedCornerShape(12.dp), colors = coloresCampo(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(14.dp))

        EtiquetaCampo("CONFIRMAR CONTRASEÑA")
        OutlinedTextField(
            value = confirmar, onValueChange = { confirmar = it },
            placeholder = { Text("••••••••") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            shape = RoundedCornerShape(12.dp), colors = coloresCampo(),
            modifier = Modifier.fillMaxWidth()
        )

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
            Checkbox(
                checked = aceptaTerminos,
                onCheckedChange = { aceptaTerminos = it },
                colors = CheckboxDefaults.colors(checkedColor = Amarillo, checkmarkColor = SobreAcento)
            )
            Text(
                "Acepto los ", fontSize = 13.sp, color = GrisTexto,
                modifier = Modifier.clickable { aceptaTerminos = !aceptaTerminos }
            )
            Text(
                "términos y condiciones",
                fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Negro,
                modifier = Modifier.clickable { verTerminos = true }
            )
        }

        if (error != null) {
            Text(error!!, color = Rojo, fontSize = 13.sp, modifier = Modifier.padding(vertical = 4.dp))
        }

        Spacer(Modifier.height(20.dp))
        BotonAmarillo("Registrarse", onClick = { registrar() })

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("¿Ya tienes cuenta?", color = GrisTexto, fontSize = 13.sp)
            TextButton(onClick = { (context as? Activity)?.finish() }) {
                Text("Iniciar sesión", color = Negro, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }

    if (verTerminos) {
        DialogoTerminos(
            onAceptar = { aceptaTerminos = true; verTerminos = false },
            onCerrar = { verTerminos = false }
        )
    }
}

/** Términos y condiciones (PC 03), actualizados en la T3 con la Política de Privacidad. */
@Composable
fun DialogoTerminos(onAceptar: () -> Unit, onCerrar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = Blanco,
        title = { Text("Términos y condiciones") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("TÉRMINOS Y CONDICIONES", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                TextosPrivacidad.reglasDeUso.forEachIndexed { i, c -> TextoClausula(i + 1, c) }
                Text("POLÍTICA DE PRIVACIDAD", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                TextosPrivacidad.privacidad.forEachIndexed { i, c -> TextoClausula(i + 1, c) }
            }
        },
        confirmButton = {
            TextButton(onClick = onAceptar) { Text("Aceptar", color = Negro, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) { Text("Cerrar", color = GrisTexto) }
        }
    )
}
