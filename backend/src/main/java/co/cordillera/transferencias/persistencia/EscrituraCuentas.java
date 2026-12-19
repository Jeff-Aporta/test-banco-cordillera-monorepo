package co.cordillera.transferencias.persistencia;

import java.util.List;
import java.util.UUID;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;

import reactor.core.publisher.Mono;

// #6 saldo nunca negativo
@Repository
public class EscrituraCuentas {

    private final DatabaseClient cliente;

    public EscrituraCuentas(DatabaseClient cliente) {
        this.cliente = cliente;
    }

    // #6 saldo nunca negativo
    public Mono<List<CuentaEntidad>> bloquearPorIds(UUID idOrigen, UUID idDestino) {
        return cliente.sql("SELECT id, numero, id_cliente, titular, saldo_disponible, exenta_gmf, version FROM cuenta WHERE id IN (:idOrigen, :idDestino) ORDER BY id FOR UPDATE")
                .bind("idOrigen", idOrigen)
                .bind("idDestino", idDestino)
                .map((fila, meta) -> mapear(fila))
                .all()
                .collectList();
    }

    // #4.3 débito total
    public Mono<Long> debitar(UUID idCuenta, long debito) {
        return filasAfectadas("UPDATE cuenta SET saldo_disponible = saldo_disponible - :debito, version = version + 1 WHERE id = :idCuenta AND saldo_disponible >= :debito", idCuenta, debito, "debito");
    }

    // #5.1 débito y crédito atómicos
    public Mono<Long> creditar(UUID idCuenta, long monto) {
        return filasAfectadas("UPDATE cuenta SET saldo_disponible = saldo_disponible + :monto, version = version + 1 WHERE id = :idCuenta", idCuenta, monto, "monto");
    }

    private Mono<Long> filasAfectadas(String sql, UUID idCuenta, long valor, String parametro) {
        return Mono.from(cliente.sql(sql).bind("idCuenta", idCuenta).bind(parametro, valor).fetch().rowsUpdated());
    }

    private static CuentaEntidad mapear(io.r2dbc.spi.Row fila) {
        return new CuentaEntidad(aUuid(fila.get("id")), fila.get("numero", String.class), fila.get("id_cliente", String.class), fila.get("titular", String.class), ((Number) fila.get("saldo_disponible")).longValue(), Boolean.TRUE.equals(fila.get("exenta_gmf", Boolean.class)), ((Number) fila.get("version")).longValue());
    }

    private static UUID aUuid(Object valor) {
        return valor instanceof UUID uuid ? uuid : UUID.fromString(valor.toString());
    }
}
