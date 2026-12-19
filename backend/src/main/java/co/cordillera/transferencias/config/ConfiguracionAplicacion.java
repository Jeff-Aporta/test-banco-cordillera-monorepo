// #6 Java 17, WebFlux
package co.cordillera.transferencias.config;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.r2dbc.connection.R2dbcTransactionManager;
import org.springframework.transaction.reactive.TransactionalOperator;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
import org.springframework.web.server.WebFilter;

import reactor.core.publisher.Mono;

// #5.1 débito y crédito atómicos
@Configuration
public class ConfiguracionAplicacion {

    private static final Logger log = LoggerFactory.getLogger(ConfiguracionAplicacion.class);

    // #6 Angular 17, TypeScript
    private static final String ORIGEN_CANAL = "http://localhost:4200";

    // #6 UTC servidor, UTC-5 cliente
    @Bean
    public Clock reloj() {
        return Clock.systemUTC();
    }

    // #5.1 débito y crédito atómicos
    @Bean
    public TransactionalOperator transaccional(R2dbcTransactionManager gestor) {
        return TransactionalOperator.create(gestor);
    }

    // #4.2 X-Cliente-Id, sin tokens
    @Bean
    public CorsWebFilter corsWebFilter() {
        CorsConfiguration configuracion = new CorsConfiguration();
        configuracion.setAllowedOrigins(List.of(ORIGEN_CANAL));
        configuracion.setAllowedMethods(List.of(HttpMethod.GET.name(), HttpMethod.POST.name(), HttpMethod.OPTIONS.name()));
        configuracion.setAllowedHeaders(List.of(HttpHeaders.CONTENT_TYPE, "X-Cliente-Id", "Idempotency-Key"));
        configuracion.setExposedHeaders(List.of("X-Request-Id"));
        configuracion.setAllowCredentials(true);
        configuracion.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource origen = new UrlBasedCorsConfigurationSource();
        origen.registerCorsConfiguration("/api/**", configuracion);
        return new CorsWebFilter(origen);
    }

    // #6 datos personales protegidos
    @Bean
    public WebFilter cabecerasSeguridad() {
        return (intercambio, siguiente) -> {
            intercambio.getResponse().beforeCommit(() -> {
                HttpHeaders cabeceras = intercambio.getResponse().getHeaders();
                cabeceras.add("X-Content-Type-Options", "nosniff");
                cabeceras.add("X-Frame-Options", "DENY");
                cabeceras.add("Referrer-Policy", "no-referrer");
                cabeceras.add("Content-Security-Policy", "default-src 'none'");
                if (intercambio.getRequest().getPath().value().startsWith("/api/")) {
                    cabeceras.add(HttpHeaders.CACHE_CONTROL, "no-store");
                }
                return Mono.empty();
            });
            return siguiente.filter(intercambio);
        };
    }

    // #4.2 logs sin cuenta ni titular
    @Bean
    public WebFilter filtroPeticion() {
        return (intercambio, siguiente) -> {
            String idPeticion = UUID.randomUUID().toString();
            long inicio = System.nanoTime();
            intercambio.getResponse().beforeCommit(() -> {
                long duracionMs = (System.nanoTime() - inicio) / 1_000_000L;
                log.info("peticion={} metodo={} ruta={} estado={} duracionMs={}", idPeticion, intercambio.getRequest().getMethod(), intercambio.getRequest().getPath().value(), intercambio.getResponse().getStatusCode() == null ? 0 : intercambio.getResponse().getStatusCode().value(), duracionMs);
                return Mono.empty();
            });
            intercambio.getResponse().getHeaders().add("X-Request-Id", idPeticion);
            return siguiente.filter(intercambio)
                    .doOnError(error -> log.warn("peticion={} metodo={} ruta={} error={}", idPeticion, intercambio.getRequest().getMethod(), intercambio.getRequest().getPath().value(), error.getClass().getSimpleName()));
        };
    }
}
