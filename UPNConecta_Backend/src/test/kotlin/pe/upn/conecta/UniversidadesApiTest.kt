package pe.upn.conecta

import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put

/** T3: la app atiende a UPN, UPC, UTP y la Universidad de Lima, cada una con sus sedes. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UniversidadesApiTest {

    @Autowired lateinit var mvc: MockMvc
    @Autowired lateinit var mapper: ObjectMapper

    private fun sesion(correo: String, sede: String): String {
        mvc.post("/api/auth/registro") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"nombreCompleto":"Prueba Multi","correo":"$correo","sedeCodigo":"$sede","clave":"secreta1"}"""
        }
        val respuesta = mvc.post("/api/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"correo":"$correo","clave":"secreta1"}"""
        }.andReturn().response.contentAsString
        return "Bearer " + mapper.readTree(respuesta)["token"].asText()
    }

    @Test
    fun `las cuatro universidades estan habilitadas`() {
        mvc.get("/api/universidades").andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(4) }
            jsonPath("$[?(@.siglas == 'UPC')].habilitada") { value(true) }
            jsonPath("$[?(@.siglas == 'ULIMA')].colorAcento") { value("#F47920") }
        }
    }

    @Test
    fun `cada universidad tiene sus sedes con coordenadas`() {
        mvc.get("/api/sedes?universidad=UTP").andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(4) }
            jsonPath("$[0].universidad") { value("UTP") }
            jsonPath("$[0].latitud") { exists() }
        }
        mvc.get("/api/sedes?universidad=UPN").andExpect { jsonPath("$.length()") { value(8) } }
    }

    @Test
    fun `un correo de la UPC ya puede ingresar`() {
        mvc.get("/api/auth/dominio?correo=u202312345@upc.edu.pe").andExpect {
            status { isOk() }
            jsonPath("$.universidad") { value("UPC") }
            jsonPath("$.rol") { value("ALUMNO") }
        }
    }

    @Test
    fun `no se puede elegir una sede de otra universidad`() {
        mvc.post("/api/auth/registro") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"nombreCompleto":"Prueba Cruzada","correo":"u20990001@utp.edu.pe","sedeCodigo":"los_olivos","clave":"secreta1"}"""
        }.andExpect { status { isBadRequest() } }
    }

    @Test
    fun `no se puede calificar una sede de otra universidad`() {
        val token = sesion("u202399999@upc.edu.pe", "upc_monterrico")
        mvc.post("/api/resenas") {
            header("Authorization", token)
            contentType = MediaType.APPLICATION_JSON
            content = """{"codigoSede":"los_olivos","area":"limpieza","experiencia":4,
                "calificaciones":[{"idCriterio":4,"puntaje":4},{"idCriterio":5,"puntaje":4},{"idCriterio":6,"puntaje":4}]}"""
        }.andExpect { status { isForbidden() } }
    }

    @Test
    fun `los terminos se aceptan una sola vez`() {
        val token = sesion("20231234@aloe.ulima.edu.pe", "ulima_monterrico")
        mvc.put("/api/usuarios/me/terminos") { header("Authorization", token) }.andExpect {
            status { isOk() }
            jsonPath("$.terminosAceptados") { value(true) }
            jsonPath("$.universidad") { value("ULIMA") }
            jsonPath("$.colorUniversidad") { value("#F47920") }
        }
    }

    @Test
    fun `los docentes se filtran por sede`() {
        mvc.get("/api/docentes?sede=ulima_monterrico").andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(2) }
        }
    }
}
