package co.cordillera.transferencias;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

import co.cordillera.transferencias.soporte.BasePruebas;

@TestPropertySource(properties = "spring.r2dbc.url=r2dbc:h2:mem:///db_reglas;MODE=PostgreSQL;DB_CLOSE_DELAY=-1")
class PruebasReglas extends BasePruebas {

    @Test
    @DisplayName("Una transferencia válida se aprueba con el ejemplo del enunciado")
    void transferenciaValida() {
        peticionTransferencia(CLIENTE_UNO, claveNueva(), CUENTA_UNO, "4001239921", 850_000L, "prueba válida")
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.estado").isEqualTo("EXITOSA")
                .jsonPath("$.monto").isEqualTo(850000)
                .jsonPath("$.gmf").isEqualTo(3400)
                .jsonPath("$.debitoTotal").isEqualTo(853400)
                .jsonPath("$.saldoDisponible").isEqualTo(1646600)
                .jsonPath("$.cuentaDestino").isEqualTo("XXXXXX9921")
                .jsonPath("$.id").exists()
                .jsonPath("$.fechaHora").value(fecha -> assertThat(fecha.toString()).endsWith("-05:00"));
    }

    // #4.2 destino 10 dígitos
    @Test
    @DisplayName("VALIDACION: el número de cuenta destino debe tener 10 dígitos")
    void numeroDestinoInvalido() {
        peticionTransferencia(CLIENTE_UNO, claveNueva(), CUENTA_UNO, "400123992", 850_000L, "prueba destino corto")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.codigo").isEqualTo("VALIDACION")
                .jsonPath("$.mensaje").exists();
    }

    // #4.2 400 formato inválido
    @Test
    @DisplayName("VALIDACION: un monto no numérico se rechaza")
    void montoNoNumerico() {
        peticionCruda(CLIENTE_UNO, """
                {"idCuentaOrigen":"7f1c2a90-0001-4a10-9d00-000000000001","numeroCuentaDestino":"4001239921","monto":"abc"}
                """)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.codigo").isEqualTo("VALIDACION");
    }

    @Test
    @DisplayName("VALIDACION: la descripción admite máximo 40 caracteres")
    void descripcionDemasiadoLarga() {
        peticionTransferencia(CLIENTE_UNO, claveNueva(), CUENTA_UNO, "4001239921", 850_000L, "prueba " + "x".repeat(40))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.codigo").isEqualTo("VALIDACION");
    }

    // #4.2 montos enteros
    @Test
    @DisplayName("La descripción es opcional: sin descripción la transferencia se aprueba")
    void descripcionOpcional() {
        peticionCruda(CLIENTE_UNO, """
                {"idCuentaOrigen":"7f1c2a90-0001-4a10-9d00-000000000001","numeroCuentaDestino":"4001239921","monto":100000}
                """)
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.estado").isEqualTo("EXITOSA")
                .jsonPath("$.gmf").isEqualTo(400)
                .jsonPath("$.debitoTotal").isEqualTo(100400);

        peticionCruda(CLIENTE_UNO, """
                {"idCuentaOrigen":"7f1c2a90-0001-4a10-9d00-000000000001","numeroCuentaDestino":"4001239921","monto":100000,"descripcion":null}
                """)
                .exchange()
                .expectStatus().isCreated()
                .expectBody().jsonPath("$.estado").isEqualTo("EXITOSA");

        peticionCruda(CLIENTE_UNO, """
                {"idCuentaOrigen":"7f1c2a90-0001-4a10-9d00-000000000001","numeroCuentaDestino":"4001239921","monto":100000,"descripcion":"   "}
                """)
                .exchange()
                .expectStatus().isCreated()
                .expectBody().jsonPath("$.estado").isEqualTo("EXITOSA");
    }

    @Test
    @DisplayName("VALIDACION: el identificador de cuenta origen debe ser un UUID")
    void identificadorDeCuentaInvalido() {
        peticionCruda(CLIENTE_UNO, """
                {"idCuentaOrigen":"no-es-un-uuid","numeroCuentaDestino":"4001239921","monto":850000}
                """)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.codigo").isEqualTo("VALIDACION");
    }

    @Test
    @DisplayName("VALIDACION: sin la cabecera X-Cliente-Id no hay operación")
    void sinCabeceraDeCliente() {
        webTestClient.post()
                .uri("/api/v1/transferencias")
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {"idCuentaOrigen":"7f1c2a90-0001-4a10-9d00-000000000001",
                         "numeroCuentaDestino":"4001239921","monto":850000}
                        """)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.codigo").isEqualTo("VALIDACION");
    }

    @Test
    @DisplayName("CUENTA_NO_ENCONTRADA: la cuenta origen no pertenece al cliente")
    void cuentaOrigenAjena() {
        peticionTransferencia(CLIENTE_UNO, claveNueva(), CUENTA_TRES, "4001239921", 850_000L, "prueba ajena")
                .exchange()
                .expectStatus().isNotFound()
                .expectBody().jsonPath("$.codigo").isEqualTo("CUENTA_NO_ENCONTRADA");
    }

    // #4.2 cuenta origen inexistente
    @Test
    @DisplayName("CUENTA_NO_ENCONTRADA: la cuenta origen no existe")
    void cuentaOrigenInexistente() {
        peticionTransferencia(CLIENTE_UNO, claveNueva(), "7f1c2a90-9999-4a10-9d00-000000000099", "4001239921", 850_000L, "prueba inexistente")
                .exchange()
                .expectStatus().isNotFound()
                .expectBody().jsonPath("$.codigo").isEqualTo("CUENTA_NO_ENCONTRADA");
    }

    @Test
    @DisplayName("MISMA_CUENTA: el destino no puede ser la cuenta origen")
    void mismaCuenta() {
        peticionTransferencia(CLIENTE_UNO, claveNueva(), CUENTA_UNO, "4001237788", 850_000L, "prueba misma")
                .exchange()
                .expectStatus().isEqualTo(422)
                .expectBody().jsonPath("$.codigo").isEqualTo("MISMA_CUENTA");
    }

    @Test
    @DisplayName("CUENTA_DESTINO_INEXISTENTE: el número destino no existe en el banco")
    void destinoInexistente() {
        peticionTransferencia(CLIENTE_UNO, claveNueva(), CUENTA_UNO, "4000000000", 850_000L, "prueba destino")
                .exchange()
                .expectStatus().isEqualTo(422)
                .expectBody().jsonPath("$.codigo").isEqualTo("CUENTA_DESTINO_INEXISTENTE");
    }

    @Test
    @DisplayName("MONTO_FUERA_DE_RANGO: por debajo del mínimo")
    void montoPorDebajoDelMinimo() {
        peticionTransferencia(CLIENTE_UNO, claveNueva(), CUENTA_UNO, "4001239921", 999L, "prueba mínima")
                .exchange()
                .expectStatus().isEqualTo(422)
                .expectBody().jsonPath("$.codigo").isEqualTo("MONTO_FUERA_DE_RANGO");
    }

    @Test
    @DisplayName("MONTO_FUERA_DE_RANGO: por encima del máximo")
    void montoPorEncimaDelMaximo() {
        peticionTransferencia(CLIENTE_UNO, claveNueva(), CUENTA_UNO, "4001239921", 3_000_001L, "prueba máximo")
                .exchange()
                .expectStatus().isEqualTo(422)
                .expectBody().jsonPath("$.codigo").isEqualTo("MONTO_FUERA_DE_RANGO");
    }

    @Test
    @DisplayName("TOPE_DIARIO_EXCEDIDO: la suma del día no puede pasar de 5.000.000")
    void topeDiarioExcedido() {
        peticionTransferencia(CLIENTE_DOS, claveNueva(), CUENTA_TRES, "4001239921", 3_000_000L, "prueba tope 1")
                .exchange()
                .expectStatus().isCreated();

        peticionTransferencia(CLIENTE_DOS, claveNueva(), CUENTA_TRES, "4001239921", 3_000_000L, "prueba tope 2")
                .exchange()
                .expectStatus().isEqualTo(422)
                .expectBody().jsonPath("$.codigo").isEqualTo("TOPE_DIARIO_EXCEDIDO");
    }

    @Test
    @DisplayName("SALDO_INSUFICIENTE: el saldo no cubre el monto más el GMF")
    void saldoInsuficiente() {
        peticionTransferencia(CLIENTE_CUATRO, claveNueva(), CUENTA_CINCO, "4001239921", 1_000_001L, "prueba saldo")
                .exchange()
                .expectStatus().isEqualTo(422)
                .expectBody().jsonPath("$.codigo").isEqualTo("SALDO_INSUFICIENTE");
    }

    // #4.2 404 cuenta ajena
    @Test
    @DisplayName("CUENTA_NO_ENCONTRADA: el historial de una cuenta ajena no se entrega")
    void historialDeCuentaAjena() {
        peticionHistorial(CLIENTE_UNO, CUENTA_TRES, "?pagina=0&tamano=20")
                .exchange()
                .expectStatus().isNotFound()
                .expectBody().jsonPath("$.codigo").isEqualTo("CUENTA_NO_ENCONTRADA");
    }
}
