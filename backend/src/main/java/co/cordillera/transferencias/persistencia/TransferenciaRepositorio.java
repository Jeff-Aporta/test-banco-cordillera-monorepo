package co.cordillera.transferencias.persistencia;

import java.util.UUID;

import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;

// #4.2 404 CUENTA_NO_ENCONTRADA
@Repository
public interface TransferenciaRepositorio extends ReactiveCrudRepository<TransferenciaEntidad, UUID> {
}
