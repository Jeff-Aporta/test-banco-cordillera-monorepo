package co.cordillera.transferencias.persistencia;

import java.util.UUID;

import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;

import reactor.core.publisher.Mono;

// #4.2 404 CUENTA_NO_ENCONTRADA
@Repository
public interface CuentaRepositorio extends ReactiveCrudRepository<CuentaEntidad, UUID> {

    // #4.2 422 CUENTA_DESTINO_INEXISTENTE
    Mono<CuentaEntidad> findByNumero(String numero);
}
