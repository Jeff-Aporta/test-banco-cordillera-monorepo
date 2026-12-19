package co.cordillera.transferencias;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

import co.cordillera.transferencias.dominio.Gmf;
import co.cordillera.transferencias.persistencia.EscrituraTransferencias;
import co.cordillera.transferencias.persistencia.TransferenciaEntidad;
import co.cordillera.transferencias.soporte.BasePruebas;
import co.cordillera.transferencias.soporte.ConfiguracionRelojPruebas;
import co.cordillera.transferencias.soporte.RelojDePruebas;

@Import(ConfiguracionRelojPruebas.class)
@TestPropertySource(properties = "spring.r2dbc.url=r2dbc:h2:mem:///db_tope;MODE=PostgreSQL;DB_CLOSE_DELAY=-1")
class PruebasTopeDiario extends BasePruebas {

    // #6 UTC servidor, UTC-5 cliente
    private static final Instant AHORA = Instant.parse("2026-06-15T10:00:00Z");

    @Autowired
    private RelojDePruebas reloj;

    @Autowired
    private EscrituraTransferencias escrituraTransferencias;

    @BeforeEach
    void fijarReloj() {
        reloj.fijar(AHORA);
    }

    // #4.3 tope diario
    @Test
    @DisplayName("Lo enviado el día anterior en Colombia no cuenta para el tope de hoy")
    void elDiaAnteriorNoCuenta() {
        insertar(UUID.fromString(CUENTA_TRES), UUID.fromString(CUENTA_UNO), 2_500_000L, LocalDateTime.of(2026, 6, 15, 4, 59, 59), "prueba-frontera-ayer");

        peticionTransferencia(CLIENTE_DOS, claveNueva(), CUENTA_TRES, "4001237788", 2_600_000L, "prueba tope día")
                .exchange()
                .expectStatus().isCreated()
                .expectBody().jsonPath("$.monto").isEqualTo(2600000);

        peticionHistorial(CLIENTE_DOS, CUENTA_TRES, "?pagina=0&tamano=20")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.cuenta.cupoDiarioDisponible").isEqualTo(2400000);
    }

    @Test
    @DisplayName("Lo enviado un minuto después de la frontera ya cuenta para el tope de hoy")
    void elDiaNuevoCuenta() {
        insertar(UUID.fromString(CUENTA_UNO), UUID.fromString(CUENTA_DOS), 2_100_000L, LocalDateTime.of(2026, 6, 15, 5, 0, 1), "prueba-frontera-hoy");

        peticionTransferencia(CLIENTE_UNO, claveNueva(), CUENTA_UNO, "4001239921", 3_000_000L, "prueba tope día")
                .exchange()
                .expectStatus().isEqualTo(422)
                .expectBody().jsonPath("$.codigo").isEqualTo("TOPE_DIARIO_EXCEDIDO");
    }

    // #4.3 tope sin GMF
    private void insertar(UUID origen, UUID destino, long monto, LocalDateTime fechaUtc, String descripcion) {
        long gmf = Gmf.calcular(monto, false);
        TransferenciaEntidad transferencia = new TransferenciaEntidad(UUID.randomUUID(), origen, destino, monto, gmf, monto + gmf, descripcion, "EXITOSA", fechaUtc, null, "CLI-PRUEBA", 0L);
        assertThat(escrituraTransferencias.insertar(transferencia).block(Duration.ofSeconds(20))).isNotNull();
    }
}
