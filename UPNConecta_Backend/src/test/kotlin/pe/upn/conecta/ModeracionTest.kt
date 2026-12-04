package pe.upn.conecta

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import pe.upn.conecta.service.Moderacion

/** Filtro de lenguaje ofensivo: debe atrapar los disfraces comunes sin bloquear texto normal. */
class ModeracionTest {

    @Test
    fun `detecta insultos aunque esten disfrazados`() {
        listOf(
            "El profe es un idiota",
            "ESTÚPIDO el que diseñó este baño",
            "qué tal 1d10t4 el de seguridad",
            "huevonaaaaa la de caja",
            "eres un i d i o t a",
            "p.u.t.a madre con la cola",
            "concha tu madre, no hay agua",
            "un cojudazo total"
        ).forEach { assertTrue(Moderacion.esOfensivo(it), "Debió bloquear: $it") }
    }

    @Test
    fun `no bloquea opiniones normales`() {
        listOf(
            "Los tachos de basura del patio siempre están llenos al mediodía.",
            "El cálculo de notas en el aula virtual es confuso.",
            "La computadora del laboratorio 3 no enciende desde el lunes.",
            "Faltan puntos de reciclaje cerca de la cafetería del segundo piso.",
            "Disputa entre horarios del curso de Física"
        ).forEach { assertFalse(Moderacion.esOfensivo(it), "No debió bloquear: $it") }
    }

    @Test
    fun `valida longitud y datos personales`() {
        assertNull(Moderacion.validarComentario(""))
        assertNotNull(Moderacion.validarTexto("Muy corto"))
        assertNotNull(Moderacion.validarTexto("Escríbanme al 987 654 321 si quieren saber más sobre el problema del aula."))
        assertNull(Moderacion.validarTexto("Sería útil tener más tachos de reciclaje cerca de la cafetería del primer piso."))
    }
}
