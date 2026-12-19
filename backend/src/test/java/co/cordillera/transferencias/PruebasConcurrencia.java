package co.cordillera.transferencias;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

import co.cordillera.transferencias.soporte.BasePruebas;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import org.springframework.test.web.reactive.server.EntityExchangeResult;

@TestPropertySource(properties = "spring.r2dbc.url=r2dbc:h2:mem:///db_concurrencia;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000")
class PruebasConcurrencia extends BasePruebas {

    // #6 p95 POST 300 ms, GET 200 ms
    private static final int SOLICITUDES = 20;

    private static final long MONTO = 200_000L;

    // #6 saldo nunca negativo
    @Test
    @DisplayName("20 transferencias simultáneas: el saldo nunca queda negativo")
    void transferenciasSimultaneas() {
        List<String> resultados = Flux.range(0, SOLICITUDES)
                .flatMap(indice -> Mono.fromCallable(() -> {
                            EntityExchangeResult<String> resultado = peticionTransferencia(CLIENTE_UNO, claveNueva(), CUENTA_UNO, "4001239921", MONTO, "prueba concurrencia " + indice)
                                    .exchange()
                                    .expectBody(String.class)
                                    .returnResult();
                            return resultado.getStatus().value() + " "
                                    + (resultado.getResponseBody() == null ? "" : resultado.getResponseBody());
                        })
                        .subscribeOn(Schedulers.boundedElastic()),
                        SOLICITUDES)
                .collectList()
                .block(Duration.ofSeconds(60));

        assertThat(resultados).isNotNull();
        long aceptadas = resultados.stream().filter(resultado -> resultado.startsWith("201")).count();
        long rechazadas = resultados.stream().filter(resultado -> resultado.startsWith("422")).count();

        assertThat(aceptadas + rechazadas).isEqualTo(SOLICITUDES);
        assertThat(rechazadas).isGreaterThan(0);
        assertThat(resultados.stream().filter(resultado -> resultado.startsWith("422")).allMatch(resultado -> resultado.contains("SALDO_INSUFICIENTE"))).isTrue();

        long saldoInicial = 2_500_000L;
        long debitoPorTransferencia = MONTO + 800L; // 200.000 de monto más 800 de GMF
        long saldoEsperado = saldoInicial - aceptadas * debitoPorTransferencia;
        assertThat(saldoEsperado).isGreaterThanOrEqualTo(0L);

        peticionHistorial(CLIENTE_UNO, CUENTA_UNO, "?pagina=0&tamano=20")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.cuenta.saldoDisponible")
                .value(saldo -> assertThat(((Number) saldo).longValue()).isEqualTo(saldoEsperado));

        peticionHistorial(CLIENTE_UNO, CUENTA_DOS, "?pagina=0&tamano=20")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.cuenta.saldoDisponible")
                .value(saldo -> assertThat(((Number) saldo).longValue()).isEqualTo(800_000L + aceptadas * MONTO));
    }
}
