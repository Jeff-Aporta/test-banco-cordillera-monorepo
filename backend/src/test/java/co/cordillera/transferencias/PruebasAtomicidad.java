package co.cordillera.transferencias;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

import co.cordillera.transferencias.soporte.BasePruebas;

@TestPropertySource(properties = "spring.r2dbc.url=r2dbc:h2:mem:///db_atomicidad;MODE=PostgreSQL;DB_CLOSE_DELAY=-1")
class PruebasAtomicidad extends BasePruebas {

    @Test
    @DisplayName("El débito total sale de la origen y el monto entra a la destino")
    void saldosDespuesDelExito() {
        peticionTransferencia(CLIENTE_UNO, claveNueva(), CUENTA_UNO, "4001239921", 850_000L, "prueba atomicidad")
                .exchange()
                .expectStatus().isCreated()
                .expectBody().jsonPath("$.debitoTotal").isEqualTo(853400);

        peticionHistorial(CLIENTE_UNO, CUENTA_UNO, "?pagina=0&tamano=20")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.cuenta.saldoDisponible").isEqualTo(1646600)
                .jsonPath("$.cuenta.exentaGmf").isEqualTo(false)
                .jsonPath("$.cuenta.numero").isEqualTo("XXXXXX7788");

        peticionHistorial(CLIENTE_UNO, CUENTA_DOS, "?pagina=0&tamano=20")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.cuenta.saldoDisponible").isEqualTo(1650000)
                .jsonPath("$.cuenta.exentaGmf").isEqualTo(true);
    }

    // #5.1 saldo cubre débito total
    @Test
    @DisplayName("Un débito que consume todo el saldo se aprueba y deja el saldo en cero")
    void debitoExactoAlSaldo() {
        peticionTransferencia(CLIENTE_CUATRO, claveNueva(), CUENTA_CINCO, "4001239921", 1_000_000L, "prueba exactitud")
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.gmf").isEqualTo(4000)
                .jsonPath("$.debitoTotal").isEqualTo(1004000)
                .jsonPath("$.saldoDisponible").isEqualTo(0);

        peticionHistorial(CLIENTE_CUATRO, CUENTA_CINCO, "?pagina=0&tamano=20")
                .exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.cuenta.saldoDisponible").isEqualTo(0);
    }

    @Test
    @DisplayName("Una transferencia rechazada no mueve ningún saldo")
    void rechazoNoMueveSaldos() {
        peticionTransferencia(CLIENTE_UNO, claveNueva(), CUENTA_UNO, "4000000000", 850_000L, "prueba rechazo")
                .exchange()
                .expectStatus().isEqualTo(422);

        peticionHistorial(CLIENTE_UNO, CUENTA_UNO, "?pagina=0&tamano=20")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.cuenta.saldoDisponible").isEqualTo(2500000)
                .jsonPath("$.totalElementos").isEqualTo(60);
    }
}
