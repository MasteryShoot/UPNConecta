package pe.upn.conecta.service

import org.springframework.http.HttpStatus
import pe.upn.conecta.config.ApiException
import pe.upn.conecta.model.Usuario

/** Reglas sobre las cuentas: rol según el correo (RN02) y uso indebido (Términos, cláusula 6). */
object ReglasUsuario {

    /** Publicaciones ocultadas por la comunidad que suspenden una cuenta. */
    const val OCULTAS_PARA_SUSPENDER = 3

    // UPN: N00329320 | UPC y UTP: U + dígitos | Universidad de Lima: solo dígitos
    private val codigosAlumno = listOf(
        Regex("^N\\d{8}$"),
        Regex("^U\\d{6,}$"),
        Regex("^\\d{8}$")
    )

    fun rolDeCodigo(codigo: String): String =
        if (codigosAlumno.any { it.matches(codigo.uppercase()) }) "ALUMNO" else "DOCENTE"

    /** Una cuenta suspendida puede consultar, pero no publicar ni calificar. */
    fun validarQuePuedePublicar(usuario: Usuario) {
        if (usuario.suspendido) {
            throw ApiException(
                HttpStatus.FORBIDDEN,
                "Tu cuenta está suspendida para publicar por uso indebido. Escribe a soporte si crees que es un error."
            )
        }
    }
}
