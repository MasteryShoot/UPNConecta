package com.example.upnconecta.data

import java.text.Normalizer

/** Quita tildes y pasa a minúsculas para buscar sin importar acentos ("Garcia" = "García"). */
fun String.sinTildes(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .lowercase()
        .trim()

/**
 * Filtro de contenido (RN06 y RN09): las mismas reglas que aplica el servidor, para avisar
 * antes de enviar. El servidor vuelve a validar porque no se confía solo en el cliente.
 *
 * Detecta insultos y groserías aunque se disfracen con tildes, números por letras ("1d10t4"),
 * letras repetidas ("idiotaaa"), letras separadas ("i d i o t a") o frases pegadas.
 */
object Moderacion {

    const val MIN_CARACTERES = 50
    const val MAX_CARACTERES = 500

    const val MENSAJE_OFENSIVO =
        "Tu texto contiene lenguaje ofensivo o insultos. Redáctalo con respeto para poder publicarlo."
    const val MENSAJE_DATOS =
        "No publiques datos personales (DNI, celulares o correos)."

    /** Palabras que se bloquean completas (ya normalizadas: sin tildes y sin letras repetidas). */
    private val palabras = setOf(
        "idiota", "imbecil", "estupido", "estupida", "tarado", "tarada", "inutil", "mierda",
        "carajo", "cojudo", "cojuda", "cojudez", "huevon", "huevona", "webon", "webona", "wevon",
        "puta", "puto", "putas", "putos", "maricon", "marica", "cabron", "pendejo", "pendeja",
        "perra", "zora", "malparido", "malparida", "gil", "gila", "cagada", "joder", "jodido",
        "mongol", "mongolo", "retrasado", "retrasada", "subnormal", "ctm", "csm", "ptm", "hdp",
        "conchatumare", "conchatumadre", "conchasumare", "conchasumadre", "chucha",
        "verga", "pinga", "culo", "culero", "mrd", "lpm", "basura humana", "cholo de mierda",
        "naco", "estupides", "idiotez", "imbecilidad"
    ).map { colapsar(it) }.toSet()

    /** Raíces: bloquean también sus variantes ("huevonazo", "cojudeces", "imbéciles"). */
    private val raices = listOf(
        "huevon", "webon", "cojud", "imbecil", "estupid", "idiot", "pendej", "maricon",
        "malparid", "conchatu", "conchasu", "hijodeput", "putamadr", "mierd", "cabron", "retrasad"
    ).map { colapsar(it) }

    /** Frases que se buscan con el texto sin espacios ("concha tu madre" -> "conchatumadre"). */
    private val frasesPegadas = listOf(
        "conchatumadre", "conchatumare", "conchasumadre", "hijodeputa", "hijodeperra",
        "putamadre", "tuvieja", "malparido"
    ).map { colapsar(it) }

    private val numeroLargo = Regex("\\d{8,}")
    private val celular = Regex("\\b9\\d{2}[\\s-]?\\d{3}[\\s-]?\\d{3}\\b")
    private val correo = Regex("[\\w.+-]+@[\\w-]+\\.[\\w.]+")

    private val leet = mapOf(
        '0' to 'o', '1' to 'i', '3' to 'e', '4' to 'a', '5' to 's', '7' to 't', '8' to 'b',
        '@' to 'a', '$' to 's'
    )

    /** true si el texto tiene insultos o groserías, aunque estén disfrazados. */
    fun esOfensivo(texto: String): Boolean {
        val palabrasTexto = unirLetrasSueltas(tokens(texto))
        if (palabrasTexto.any { p -> p in palabras || raices.any { p.startsWith(it) } }) return true
        // Frases separadas por espacios: "basura humana", "cholo de mierda"
        val conEspacios = " " + palabrasTexto.joinToString(" ") + " "
        if (palabras.any { it.contains(' ') && conEspacios.contains(" $it ") }) return true
        val pegado = palabrasTexto.joinToString("")
        return frasesPegadas.any { pegado.contains(it) }
    }

    fun tieneDatosPersonales(texto: String): Boolean =
        numeroLargo.containsMatchIn(texto) || celular.containsMatchIn(texto) || correo.containsMatchIn(texto)

    /**
     * Devuelve el mensaje de error o null si el texto se puede publicar.
     * [obligatorio]: en las sugerencias el texto es obligatorio; en las evaluaciones, opcional.
     */
    fun validarComentario(texto: String, obligatorio: Boolean): String? {
        val limpio = texto.trim()
        if (limpio.isEmpty()) return if (obligatorio) "Escribe tu comentario o sugerencia" else null
        if (limpio.length < MIN_CARACTERES) {
            return "El comentario debe tener al menos $MIN_CARACTERES caracteres (llevas ${limpio.length})"
        }
        return validarTexto(limpio)
    }

    /** Sugerencia o reseña obligatoria. Devuelve el error o null. */
    fun validarTexto(texto: String): String? {
        val limpio = texto.trim()
        if (limpio.length < MIN_CARACTERES) return "El texto debe tener al menos $MIN_CARACTERES caracteres"
        if (limpio.length > MAX_CARACTERES) return "El texto no puede superar los $MAX_CARACTERES caracteres"
        if (esOfensivo(limpio)) return MENSAJE_OFENSIVO
        if (tieneDatosPersonales(limpio)) return MENSAJE_DATOS
        return null
    }

    // ---------------------------------------------------------- Normalización

    /** "¡ID1OTAAA, eres un estúpido!" -> ["idiota", "eres", "un", "estupido"] */
    private fun tokens(texto: String): List<String> {
        val sinTildes = Normalizer.normalize(texto.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
        // Los números y símbolos se cambian por letras solo si están junto a otras letras
        val traducido = Regex("[\\p{L}0-9@$]+").replace(sinTildes) { m ->
            val palabra = m.value
            if (palabra.any { it.isLetter() }) palabra.map { leet[it] ?: it }.joinToString("") else palabra
        }
        return traducido.split(Regex("[^a-zñ]+")).filter { it.isNotEmpty() }.map { colapsar(it) }
    }

    /** "i d i o t a" o "p.u.t.a" -> una sola palabra. */
    private fun unirLetrasSueltas(palabras: List<String>): List<String> {
        val resultado = mutableListOf<String>()
        var sueltas = StringBuilder()
        fun cerrar() {
            if (sueltas.length >= 3) resultado.add(colapsar(sueltas.toString()))
            else sueltas.forEach { resultado.add(it.toString()) }
            sueltas = StringBuilder()
        }
        for (p in palabras) {
            if (p.length == 1) sueltas.append(p) else { cerrar(); resultado.add(p) }
        }
        cerrar()
        return resultado
    }

    /** Quita las letras repetidas seguidas: "idiotaaa" -> "idiota", "zorra" -> "zora". */
    private fun colapsar(palabra: String): String = palabra.replace(Regex("(.)\\1+"), "$1")
}
