package co.cordillera.transferencias.soporte;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.reactive.server.WebTestClient;

import co.cordillera.transferencias.persistencia.SemillaDatos;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient(timeout = "30s")
public abstract class BasePruebas {

    protected static final String CUENTA_UNO = "7f1c2a90-0001-4a10-9d00-000000000001";

    protected static final String CUENTA_DOS = "7f1c2a90-0002-4a10-9d00-000000000002";

    protected static final String CUENTA_TRES = "7f1c2a90-0003-4a10-9d00-000000000003";

    protected static final String CUENTA_CINCO = "7f1c2a90-0005-4a10-9d00-000000000005";

    protected static final String CLIENTE_UNO = "CLI-1001";

    protected static final String CLIENTE_DOS = "CLI-2002";

    protected static final String CLIENTE_CUATRO = "CLI-4004";

    @Autowired
    protected WebTestClient webTestClient;

    @Autowired
    protected ReinicioBase reinicio;

    @Autowired
    protected SemillaDatos semilla;

    @BeforeEach
    void reiniciarBase() {
        semilla.esperandoListo()
                .then(reinicio.reiniciar())
                .block(Duration.ofSeconds(20));
    }

    protected WebTestClient.RequestHeadersSpec<?> peticionTransferencia(String idCliente, String claveIdempotencia, String idCuentaOrigen, String numeroCuentaDestino, long monto, String descripcion) {
        WebTestClient.RequestBodySpec peticion = webTestClient.post()
                .uri("/api/v1/transferencias")
                .header("X-Cliente-Id", idCliente);
        if (claveIdempotencia != null) {
            peticion = peticion.header("Idempotency-Key", claveIdempotencia);
        }
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("idCuentaOrigen", idCuentaOrigen);
        cuerpo.put("numeroCuentaDestino", numeroCuentaDestino);
        cuerpo.put("monto", monto);
        cuerpo.put("descripcion", descripcion);
        return peticion.bodyValue(cuerpo);
    }

    protected WebTestClient.RequestHeadersSpec<?> peticionCruda(String idCliente, String cuerpoJson) {
        return webTestClient.post()
                .uri("/api/v1/transferencias")
                .header("X-Cliente-Id", idCliente)
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .bodyValue(cuerpoJson);
    }

    protected WebTestClient.RequestHeadersSpec<?> peticionHistorial(String idCliente, String idCuenta, String consulta) {
        return webTestClient.get()
                .uri("/api/v1/cuentas/" + idCuenta + "/transferencias" + consulta)
                .header("X-Cliente-Id", idCliente);
    }

    protected String claveNueva() {
        return UUID.randomUUID().toString();
    }
}
