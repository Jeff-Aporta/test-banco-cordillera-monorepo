package co.cordillera.transferencias;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

import co.cordillera.transferencias.soporte.BasePruebas;

@TestPropertySource(properties = "spring.r2dbc.url=r2dbc:h2:mem:///db_privacidad;MODE=PostgreSQL;DB_CLOSE_DELAY=-1")
class PruebasPrivacidad extends BasePruebas {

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
}
