// #6 Java 17, WebFlux
package co.cordillera.transferencias;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// #5.1 2 endpoints, 2 entidades
@SpringBootApplication
public class TransferenciasApplication {

    // #4.2 WebFlux Reactor Netty
    public static void main(String[] args) {
        SpringApplication.run(TransferenciasApplication.class, args);
    }
}
