package co.cordillera.transferencias;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

import co.cordillera.transferencias.soporte.BasePruebas;

@TestPropertySource(properties = "spring.r2dbc.url=r2dbc:h2:mem:///db_privacidad;MODE=PostgreSQL;DB_CLOSE_DELAY=-1")
class PruebasPrivacidad extends BasePruebas {

    @Test
    @DisplayName("La respuesta del POST solo muestra el número enmascarado del destino")
    void postNoExponeNumeroCompleto() {
        String cuerpo = peticionTransferencia(CLIENTE_UNO, claveNueva(), CUENTA_UNO, "4001239921", 850_000L, "prueba privacidad")
                .exchange()
                .expectStatus().isCreated()
                .expectBody(String.class)
                .returnResult()
                .getResponseBody();

        assertThat(cuerpo).isNotNull();
        assertThat(cuerpo).contains("XXXXXX9921");
        assertThat(cuerpo).doesNotContain("4001239921");
        assertThat(cuerpo).doesNotContain("Laura");
    }

    // #4.2 logs sin cuenta ni titular
    @Test
    @DisplayName("El historial solo muestra el número enmascarado de las cuentas")
    void historialNoExponeNumeroCompleto() {
        String cuerpo = peticionHistorial(CLIENTE_UNO, CUENTA_UNO, "?pagina=0&tamano=20")
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .returnResult()
                .getResponseBody();

        assertThat(cuerpo).isNotNull();
        assertThat(cuerpo).contains("XXXXXX7788");
        assertThat(cuerpo).contains("XXXXXX0143");
        assertThat(cuerpo).doesNotContain("4001237788");
        assertThat(cuerpo).doesNotContain("4005550143");
        assertThat(cuerpo).doesNotContain("Laura");
        assertThat(cuerpo).doesNotContain("Andrés");
    }

    // #6 datos personales protegidos
    @Test
    @DisplayName("El cuerpo de error tampoco repite los datos recibidos")
    void errorNoExponeNumeroCompleto() {
        String cuerpo = peticionTransferencia(CLIENTE_UNO, claveNueva(), CUENTA_UNO, "4000000000", 850_000L, "prueba privacidad")
                .exchange()
                .expectStatus().isEqualTo(422)
                .expectBody(String.class)
                .returnResult()
                .getResponseBody();

        assertThat(cuerpo).isNotNull();
        assertThat(cuerpo).doesNotContain("4000000000");
        assertThat(cuerpo).doesNotContain("4001237788");
    }
}
