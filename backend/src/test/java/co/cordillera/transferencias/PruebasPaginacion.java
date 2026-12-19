package co.cordillera.transferencias;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

import co.cordillera.transferencias.soporte.BasePruebas;

@TestPropertySource(properties = "spring.r2dbc.url=r2dbc:h2:mem:///db_paginacion;MODE=PostgreSQL;DB_CLOSE_DELAY=-1")
class PruebasPaginacion extends BasePruebas {

    private final ObjectMapper lector = new ObjectMapper();

    // #4.1 60 transferencias históricas
    @Test
    @DisplayName("El historial trae 60 transferencias en 3 páginas de 20")
    void historialCompleto() {
        peticionHistorial(CLIENTE_UNO, CUENTA_UNO, "?pagina=0&tamano=20")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElementos").isEqualTo(60)
                .jsonPath("$.pagina").isEqualTo(0)
                .jsonPath("$.tamano").isEqualTo(20)
                .jsonPath("$.cuenta.id").isEqualTo(CUENTA_UNO)
                .jsonPath("$.cuenta.saldoDisponible").isEqualTo(2500000)
                .jsonPath("$.cuenta.exentaGmf").isEqualTo(false)
                .jsonPath("$.cuenta.cupoDiarioDisponible").isEqualTo(5000000)
                .jsonPath("$.transferencias.length()").isEqualTo(20)
                .jsonPath("$.transferencias[0].estado").isEqualTo("EXITOSA")
                .jsonPath("$.transferencias[0].cuentaDestino").isEqualTo("XXXXXX0143");

        peticionHistorial(CLIENTE_UNO, CUENTA_UNO, "?pagina=2&tamano=20")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElementos").isEqualTo(60)
                .jsonPath("$.pagina").isEqualTo(2)
                .jsonPath("$.transferencias.length()").isEqualTo(20);

        peticionHistorial(CLIENTE_UNO, CUENTA_UNO, "?pagina=3&tamano=20")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElementos").isEqualTo(60)
                .jsonPath("$.transferencias.length()").isEqualTo(0);
    }

    // #4.2 más reciente primero
    @Test
    @DisplayName("El historial viene de la más reciente a la más antigua")
    void ordenDelHistorial() {
        List<String> fechas = fechas(cuerpoHistorial("?pagina=0&tamano=20"));
        assertThat(fechas).hasSize(20);
        assertThat(fechas).isSortedAccordingTo((primera, segunda) -> segunda.compareTo(primera));
    }

    @Test
    @DisplayName("Sin parámetros el historial trae las 20 más recientes")
    void paginacionPorDefecto() {
        peticionHistorial(CLIENTE_UNO, CUENTA_UNO, "")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.tamano").isEqualTo(20)
                .jsonPath("$.pagina").isEqualTo(0)
                .jsonPath("$.transferencias.length()").isEqualTo(20);
    }

    @Test
    @DisplayName("Un tamaño de página mayor que 50 se rechaza")
    void tamanoFueraDeRango() {
        peticionHistorial(CLIENTE_UNO, CUENTA_UNO, "?pagina=0&tamano=51")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.codigo").isEqualTo("VALIDACION");

        peticionHistorial(CLIENTE_UNO, CUENTA_UNO, "?pagina=0&tamano=0")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.codigo").isEqualTo("VALIDACION");

        peticionHistorial(CLIENTE_UNO, CUENTA_UNO, "?pagina=-1&tamano=20")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.codigo").isEqualTo("VALIDACION");
    }

    // #6 UTC servidor, UTC-5 cliente
    @Test
    @DisplayName("Las fechas del historial llegan en hora de Colombia")
    void fechasEnHoraDeColombia() {
        List<String> fechas = fechas(cuerpoHistorial("?pagina=0&tamano=20"));
        assertThat(fechas).isNotEmpty();
        OffsetDateTime fecha = OffsetDateTime.parse(fechas.get(0));
        assertThat(fecha.getOffset().toString()).isEqualTo("-05:00");
    }

    private String cuerpoHistorial(String consulta) {
        String cuerpo = peticionHistorial(CLIENTE_UNO, CUENTA_UNO, consulta)
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .returnResult()
                .getResponseBody();
        assertThat(cuerpo).isNotNull();
        return cuerpo;
    }

    private List<String> fechas(String cuerpo) {
        List<String> fechas = new ArrayList<>();
        try {
            JsonNode nodo = lector.readTree(cuerpo);
            for (JsonNode transferencia : nodo.get("transferencias")) {
                fechas.add(transferencia.get("fechaHora").asText());
            }
        } catch (Exception error) {
            throw new IllegalStateException("No se pudo leer el historial", error);
        }
        return fechas;
    }
}
