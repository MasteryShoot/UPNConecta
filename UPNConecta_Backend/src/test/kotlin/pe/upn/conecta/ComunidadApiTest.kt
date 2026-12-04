package pe.upn.conecta

import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.MethodOrderer
import org.junit.jupiter.api.Order
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestMethodOrder
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put

/**
 * Examen Final: docentes, sugerencias con filtro de contenido, reportes,
 * sorteos, resultados reales del área y derechos ARCO.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation::class)
class ComunidadApiTest {

    @Autowired lateinit var mvc: MockMvc
    @Autowired lateinit var mapper: ObjectMapper

    private fun sesion(correo: String, nombre: String): String {
        mvc.post("/api/auth/registro") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"nombreCompleto":"$nombre","correo":"$correo","sedeCodigo":"los_olivos","clave":"secreta1"}"""
        }
        val respuesta = mvc.post("/api/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"correo":"$correo","clave":"secreta1"}"""
        }.andReturn().response.contentAsString
        return "Bearer " + mapper.readTree(respuesta)["token"].asText()
    }

    private fun json(vararg pares: Pair<String, Any?>) = mapper.writeValueAsString(mapOf(*pares))

    private val sugerenciaValida = "Sería útil tener más tachos de reciclaje cerca de la cafetería del primer piso."

    @Test
    @Order(1)
    fun `un alumno evalua a un docente una sola vez y un docente no puede evaluar`() {
        val alumno = sesion("n00100001@upn.pe", "Lucia Ramos")
        val cuerpo = json(
            "metodologia" to 5, "puntualidad" to 4, "dominioTema" to 5, "respeto" to 4,
            "comentario" to "Explica con ejemplos reales y responde todas las dudas en el foro del curso.",
            "esAnonima" to true
        )
        mvc.post("/api/docentes/D001/evaluaciones") {
            contentType = MediaType.APPLICATION_JSON; content = cuerpo; header("Authorization", alumno)
        }.andExpect { status { isCreated() }; jsonPath("$.promedio") { value(4.5) } }

        mvc.post("/api/docentes/D001/evaluaciones") {
            contentType = MediaType.APPLICATION_JSON; content = cuerpo; header("Authorization", alumno)
        }.andExpect { status { isConflict() } }

        // Reseña pública y anónima
        mvc.get("/api/docentes/D001/evaluaciones").andExpect {
            status { isOk() }
            jsonPath("$[0].autor") { value("Anónimo") }
        }

        val docente = sesion("cgomez@upn.edu.pe", "Carlos Gomez")
        mvc.post("/api/docentes/D002/evaluaciones") {
            contentType = MediaType.APPLICATION_JSON; content = cuerpo; header("Authorization", docente)
        }.andExpect { status { isForbidden() } }
    }

    @Test
    @Order(2)
    fun `el filtro rechaza una sugerencia con insultos`() {
        val alumno = sesion("n00100002@upn.pe", "Pedro Diaz")
        mvc.post("/api/sugerencias") {
            contentType = MediaType.APPLICATION_JSON
            content = json(
                "codigoSede" to "los_olivos", "area" to "limpieza",
                "texto" to "El encargado de limpieza es un 1d10t4, nunca hay papel en los baños del segundo piso."
            )
            header("Authorization", alumno)
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.mensaje") { value(org.hamcrest.Matchers.containsString("ofensivo")) }
        }
    }

    @Test
    @Order(3)
    fun `tres reportes ocultan la sugerencia`() {
        val autor = sesion("n00100003@upn.pe", "Rosa Quispe")
        val respuesta = mvc.post("/api/sugerencias") {
            contentType = MediaType.APPLICATION_JSON
            content = json("codigoSede" to "los_olivos", "area" to "sostenibilidad", "texto" to sugerenciaValida)
            header("Authorization", autor)
        }.andExpect { status { isCreated() } }.andReturn().response.contentAsString
        val id = mapper.readTree(respuesta)["id"].asInt()

        // No puede reportar su propia publicación
        mvc.post("/api/reportes") {
            contentType = MediaType.APPLICATION_JSON
            content = json("tipo" to "SUGERENCIA", "idContenido" to id, "motivo" to "FALSO")
            header("Authorization", autor)
        }.andExpect { status { isBadRequest() } }

        listOf("n00100004@upn.pe", "n00100005@upn.pe", "n00100006@upn.pe").forEach { correo ->
            mvc.post("/api/reportes") {
                contentType = MediaType.APPLICATION_JSON
                content = json("tipo" to "SUGERENCIA", "idContenido" to id, "motivo" to "OFENSIVO")
                header("Authorization", sesion(correo, "Reportante Uno"))
            }.andExpect { status { isCreated() } }
        }
        mvc.get("/api/sugerencias?sede=los_olivos&area=sostenibilidad").andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(0) }
        }
    }

    @Test
    @Order(4)
    fun `resumen real, comparacion de sedes y sorteos`() {
        val alumno = sesion("n00100007@upn.pe", "Diego Flores")
        // Sin evaluar no puede inscribirse
        mvc.post("/api/sorteos/kit_eco/inscripcion") { header("Authorization", alumno) }
            .andExpect { status { isConflict() } }

        mvc.post("/api/resenas") {
            contentType = MediaType.APPLICATION_JSON
            content = json(
                "codigoSede" to "los_olivos", "area" to "limpieza", "experiencia" to 3,
                "comentario" to null, "esAnonima" to false, "sinReciclaje" to false,
                "calificaciones" to listOf(4, 2, 3).mapIndexed { i, p -> mapOf("idCriterio" to 4 + i, "puntaje" to p) }
            )
            header("Authorization", alumno)
        }.andExpect { status { isCreated() } }

        mvc.get("/api/resenas/resumen?sede=los_olivos&area=limpieza").andExpect {
            status { isOk() }
            jsonPath("$.totalEvaluaciones") { value(1) }
            jsonPath("$.promedioAlumnos") { value(3.0) }
            jsonPath("$.promedioCriterios.length()") { value(3) }
        }
        mvc.get("/api/resenas/comparar?universidad=UPN&area=limpieza").andExpect {
            status { isOk() }
            jsonPath("$[0].codigoSede") { value("los_olivos") }
        }

        mvc.post("/api/sorteos/kit_eco/inscripcion") { header("Authorization", alumno) }
            .andExpect { status { isOk() } }
        mvc.get("/api/sorteos") { header("Authorization", alumno) }.andExpect {
            status { isOk() }
            jsonPath("$.boletos") { value(1) }
        }
    }

    @Test
    @Order(5)
    fun `derechos ARCO - acceso, rectificacion y cancelacion`() {
        val alumno = sesion("n00100008@upn.pe", "Ana Lopez")
        mvc.get("/api/usuarios/me/datos") { header("Authorization", alumno) }.andExpect {
            status { isOk() }
            jsonPath("$.cuenta.correo") { value("n00100008@upn.pe") }
        }
        mvc.put("/api/usuarios/me") {
            contentType = MediaType.APPLICATION_JSON
            content = json("nombreCompleto" to "Ana Lucia Lopez")
            header("Authorization", alumno)
        }.andExpect { status { isOk() }; jsonPath("$.nombreCompleto") { value("Ana Lucia Lopez") } }

        mvc.delete("/api/usuarios/me") { header("Authorization", alumno) }
            .andExpect { status { isOk() } }
        mvc.get("/api/usuarios/me/datos") { header("Authorization", alumno) }
            .andExpect { status { isUnauthorized() } }
    }
}
