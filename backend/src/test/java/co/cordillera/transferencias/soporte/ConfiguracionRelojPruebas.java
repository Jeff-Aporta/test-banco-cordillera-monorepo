package co.cordillera.transferencias.soporte;

import java.time.Clock;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration
public class ConfiguracionRelojPruebas {

    @Bean
    @Primary
    // #6 servidor en UTC
    public Clock relojDePruebas() {
        return new RelojDePruebas();
    }
}
