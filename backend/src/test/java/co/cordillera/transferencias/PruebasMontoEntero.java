package co.cordillera.transferencias;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

import co.cordillera.transferencias.api.MontoEnteroDeserializer;
import co.cordillera.transferencias.soporte.BasePruebas;

@TestPropertySource(properties = "spring.r2dbc.url=r2dbc:h2:mem:///db_monto_entero;MODE=PostgreSQL;DB_CLOSE_DELAY=-1")
class PruebasMontoEntero extends BasePruebas {

    // #4.2 montos enteros
    @Test
    @DisplayName("VALIDACION: un monto con decimales se rechaza con 400")
    void montoConDecimales() {
        peticionCruda(CLIENTE_UNO, """
                {"idCuentaOrigen":"7f1c2a90-0001-4a10-9d00-000000000001","numeroCuentaDestino":"4001239921","monto":1500.5}
                """)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.codigo").isEqualTo("VALIDACION")
                .jsonPath("$.mensaje").isEqualTo(MontoEnteroDeserializer.MENSAJE_MONTO_ENTERO);
    }

    // #4.2 monto no entero
    @Test
    @DisplayName("VALIDACION: un monto con decimales expressed en notacion cientifica se rechaza")
    void montoEnNotacionCientifica() {
        peticionCruda(CLIENTE_UNO, """
                {"idCuentaOrigen":"7f1c2a90-0001-4a10-9d00-000000000001","numeroCuentaDestino":"4001239921","monto":1.5e3}
                """)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.codigo").isEqualTo("VALIDACION")
                .jsonPath("$.mensaje").isEqualTo(MontoEnteroDeserializer.MENSAJE_MONTO_ENTERO);
    }

    // #4.2 400 formato inválido
    @Test
    @DisplayName("VALIDACION: un monto enviado como texto se rechaza con 400")
    void montoComoTexto() {
        peticionCruda(CLIENTE_UNO, """
                {"idCuentaOrigen":"7f1c2a90-0001-4a10-9d00-000000000001","numeroCuentaDestino":"4001239921","monto":"1500"}
                """)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.codigo").isEqualTo("VALIDACION")
                .jsonPath("$.mensaje").isEqualTo(MontoEnteroDeserializer.MENSAJE_MONTO_ENTERO);
    }

    // #5.1 monto en rango
    @Test
    @DisplayName("Un monto entero se sigue aceptando con 201")
    void montoEnteroSeAcepta() {
        peticionCruda(CLIENTE_UNO, """
                {"idCuentaOrigen":"7f1c2a90-0001-4a10-9d00-000000000001","numeroCuentaDestino":"4001239921","monto":1500}
                """)
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.estado").isEqualTo("EXITOSA")
                .jsonPath("$.monto").isEqualTo(1500);
    }

    @Test
    @DisplayName("VALIDACION: un JSON mal formado sigue respondiendo 400 VALIDACION")
    void jsonMalFormado() {
        peticionCruda(CLIENTE_UNO, """
                {"idCuentaOrigen":"7f1c2a90-0001-4a10-9d00-000000000001","numeroCuentaDestino":"4001239921",
                """)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.codigo").isEqualTo("VALIDACION")
                .jsonPath("$.mensaje").value(mensaje -> assertThat(mensaje.toString()).isNotBlank());
    }
}
