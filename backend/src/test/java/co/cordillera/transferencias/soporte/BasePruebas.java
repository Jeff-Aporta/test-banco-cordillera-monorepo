package co.cordillera.transferencias.soporte;

import java.time.Duration;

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

    protected static final String CLIENTE_UNO = "CLI-1001";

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

    protected WebTestClient.RequestHeadersSpec<?> peticionHistorial(String idCliente, String idCuenta, String consulta) {
        return webTestClient.get()
                .uri("/api/v1/cuentas/" + idCuenta + "/transferencias" + consulta)
                .header("X-Cliente-Id", idCliente);
    }
}
