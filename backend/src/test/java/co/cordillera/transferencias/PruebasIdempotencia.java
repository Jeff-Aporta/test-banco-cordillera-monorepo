package co.cordillera.transferencias;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.reactive.server.EntityExchangeResult;

import co.cordillera.transferencias.soporte.BasePruebas;

@TestPropertySource(properties = "spring.r2dbc.url=r2dbc:h2:mem:///db_idempotencia;MODE=PostgreSQL;DB_CLOSE_DELAY=-1")
class PruebasIdempotencia extends BasePruebas {

    @Test
    @DisplayName("La misma clave devuelve la misma respuesta y debita una sola vez")
    void mismaClaveMismoCuerpo() {
        String clave = claveNueva();

        EntityExchangeResult<String> primera = peticionTransferencia(CLIENTE_UNO, clave, CUENTA_UNO, "4001239921", 850_000L, "prueba idempotencia")
                .exchange()
                .expectBody(String.class)
                .returnResult();
        EntityExchangeResult<String> segunda = peticionTransferencia(CLIENTE_UNO, clave, CUENTA_UNO, "4001239921", 850_000L, "prueba idempotencia")
                .exchange()
                .expectBody(String.class)
                .returnResult();

        assertThat(primera).isNotNull();
        assertThat(segunda).isNotNull();
        assertThat(primera.getStatus().value()).isEqualTo(201);
        assertThat(segunda.getStatus().value()).isEqualTo(201);
        assertThat(segunda.getResponseBody()).isEqualTo(primera.getResponseBody());

        peticionHistorial(CLIENTE_UNO, CUENTA_UNO, "?pagina=0&tamano=20")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.cuenta.saldoDisponible").isEqualTo(1646600)
                .jsonPath("$.totalElementos").isEqualTo(61);
    }

    @Test
    @DisplayName("La misma clave con otro cuerpo se rechaza")
    void mismaClaveOtroCuerpo() {
        String clave = claveNueva();

        peticionTransferencia(CLIENTE_UNO, clave, CUENTA_UNO, "4001239921", 850_000L, "prueba idempotencia 1")
                .exchange()
                .expectStatus().isCreated();

        peticionTransferencia(CLIENTE_UNO, clave, CUENTA_UNO, "4001239921", 900_000L, "prueba idempotencia 2")
                .exchange()
                .expectStatus().isEqualTo(422)
                .expectBody().jsonPath("$.codigo").isEqualTo("CLAVE_IDEMPOTENCIA_REUTILIZADA");
    }

    @Test
    @DisplayName("Sin clave de idempotencia la transferencia se procesa normal")
    void sinClave() {
        peticionTransferencia(CLIENTE_UNO, null, CUENTA_UNO, "4001239921", 850_000L, "prueba sin clave")
                .exchange()
                .expectStatus().isCreated()
                .expectBody().jsonPath("$.debitoTotal").isEqualTo(853400);
    }
}
