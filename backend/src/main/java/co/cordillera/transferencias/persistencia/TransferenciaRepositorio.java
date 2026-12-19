package co.cordillera.transferencias.persistencia;

import java.time.LocalDateTime;
import java.util.UUID;

import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

// #4.2 404 CUENTA_NO_ENCONTRADA
@Repository
public interface TransferenciaRepositorio extends ReactiveCrudRepository<TransferenciaEntidad, UUID> {

    @Query("SELECT * FROM transferencia WHERE id_cuenta_origen = :idCuenta AND id_cliente = :idCliente ORDER BY fecha_hora_utc DESC LIMIT :limite OFFSET :desplazamiento")
    // #4.2 más reciente primero, tamano máx 50
    Flux<TransferenciaEntidad> historial(UUID idCuenta, String idCliente, long limite, long desplazamiento);

    @Query("SELECT COUNT(*) FROM transferencia WHERE id_cuenta_origen = :idCuenta AND id_cliente = :idCliente")
    // #4.2 más reciente primero, tamano máx 50
    Mono<Long> contarHistorial(UUID idCuenta, String idCliente);

    @Query("SELECT COALESCE(SUM(monto), 0) FROM transferencia WHERE id_cuenta_origen = :idCuenta AND estado = 'EXITOSA' AND fecha_hora_utc >= :desde AND fecha_hora_utc < :hasta")
    // #4.3 tope diario sin GMF
    Mono<Long> montosDelDia(UUID idCuenta, LocalDateTime desde, LocalDateTime hasta);

    @Query("SELECT * FROM transferencia WHERE id_cliente = :idCliente AND clave_idempotencia = :clave")
    // #2 sin doble débito
    Mono<TransferenciaEntidad> findByIdClienteAndClaveIdempotencia(String idCliente, String clave);
}
