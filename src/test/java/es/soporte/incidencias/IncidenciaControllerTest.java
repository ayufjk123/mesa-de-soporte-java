package es.soporte.incidencias;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasEntry;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class IncidenciaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void listaTodasLasIncidencias() throws Exception {

        mockMvc.perform(get("/api/incidencias"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$", hasSize(8)))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].version").value(0))
                .andExpect(jsonPath("$[0].titulo")
                        .value("Error al conectar con la VPN"))
                .andExpect(jsonPath("$[0].estado").value("ABIERTA"))
                .andExpect(jsonPath("$[0].prioridad").value("ALTA"))
                .andExpect(jsonPath("$[0].usuarioNombre")
                        .value("Lucía Martín")
                )
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].titulo")
                        .value("Acceso a la carpeta compartida"))
                .andExpect(jsonPath("$[1].estado")
                        .value("EN_CURSO"))
                .andExpect(jsonPath("$[1].prioridad")
                        .value("MEDIA"))
                .andExpect(jsonPath("$[1].usuarioNombre")
                        .value("Diego Ruiz"));
    }

    // Un campo vacío en el CSV deja ese filtro fuera de la petición.
    @ParameterizedTest
    @CsvSource({"ABIERTA,,3", ",ALTA,3", "ABIERTA,ALTA,1"})
    void filtraIncidencias(String estado, String prioridad, int total) throws Exception {
        var peticion = get("/api/incidencias");
        if (estado != null) {
            peticion.param("estado", estado);
        }
        if (prioridad != null) {
            peticion.param("prioridad", prioridad);
        }
        var respuesta = mockMvc.perform(peticion)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(total)));
        if (estado != null) {
            respuesta.andExpect(jsonPath("$", everyItem(hasEntry("estado", estado))));
        }
        if (prioridad != null) {
            respuesta.andExpect(jsonPath("$", everyItem(hasEntry("prioridad", prioridad))));
        }
    }

    @Test
    @Transactional
    void creaIncidenciaAbiertaConUsuario() throws Exception {
        mockMvc.perform(post("/api/incidencias").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo":"Acceso VPN","prioridad":"MEDIA","usuarioId":1}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.version").value(0))
                .andExpect(jsonPath("$.estado").value("ABIERTA"))
                .andExpect(jsonPath("$.usuarioNombre").value("Lucía Martín"));
    }

    @Test
    @Transactional
    void revierteElAltaDeUnaIncidenciaSinUsuario() throws Exception {
        String titulo = "Fallo en el lector de tarjetas";
        mockMvc.perform(post("/api/incidencias").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo":"%s","prioridad":"BAJA"}
                                """.formatted(titulo)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.titulo").value(titulo))
                .andExpect(jsonPath("$.usuarioId").value(nullValue()))
                .andExpect(jsonPath("$.usuarioNombre").value(nullValue()));

        TestTransaction.flagForRollback();
        TestTransaction.end();

        mockMvc.perform(get("/api/incidencias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].titulo", not(hasItem(titulo))));
    }

    @Test
    void rechazaIdDeUsuarioDecimal() throws Exception {
        mockMvc.perform(post("/api/incidencias").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo":"Acceso VPN","prioridad":"MEDIA","usuarioId":1.9}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("CUERPO_INVALIDO"));
    }

    @Test
    void rechazaTituloEnBlanco() throws Exception {
        mockMvc.perform(post("/api/incidencias").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo":"   ","prioridad":"ALTA"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACION"));
    }

    @Test
    @Transactional
    void cierraIncidenciaYRechazaReapertura() throws Exception {
        String ruta = "/api/incidencias/1/estado";
        mockMvc.perform(patch(ruta).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"CERRADA\",\"version\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.estado").value("CERRADA"));
        mockMvc.perform(patch(ruta).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"ABIERTA\",\"version\":1}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("INCIDENCIA_CERRADA"));
    }

    @Test
    @Transactional
    void unaVersionAntiguaNoSobrescribeElCambioAnterior() throws Exception {
        String ruta = "/api/incidencias/1/estado";
        mockMvc.perform(patch(ruta).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"EN_CURSO\",\"version\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1));

        mockMvc.perform(patch(ruta).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"CERRADA\",\"version\":0}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("VERSION_DESACTUALIZADA"));

        mockMvc.perform(get("/api/incidencias"))
                .andExpect(jsonPath("$[0].estado").value("EN_CURSO"))
                .andExpect(jsonPath("$[0].version").value(1));
    }

    @Test
    void rechazaVersionDecimal() throws Exception {
        mockMvc.perform(patch("/api/incidencias/1/estado").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"EN_CURSO\",\"version\":0.9}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("CUERPO_INVALIDO"));
    }

    @Test
    void noInterpretaUnaVersionAusenteComoCero() throws Exception {
        mockMvc.perform(patch("/api/incidencias/1/estado").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"EN_CURSO\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACION"));
    }

    @Test
    void devuelve404SiNoExiste() throws Exception {
        mockMvc.perform(patch("/api/incidencias/999/estado").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"EN_CURSO\",\"version\":0}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("INCIDENCIA_NO_ENCONTRADA"));
    }
}
