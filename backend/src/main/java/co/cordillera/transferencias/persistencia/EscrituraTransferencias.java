package co.cordillera.transferencias.persistencia;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;

import reactor.core.publisher.Mono;

// #5.1 débito y crédito atómicos
@Repository
public class EscrituraTransferencias {

    private final DatabaseClient cliente;

    public EscrituraTransferencias(DatabaseClient cliente) {
        this.cliente = cliente;
    }

    // #5.1 débito y crédito atómicos
    public Mono<String> insertar(TransferenciaEntidad transferencia) {
        DatabaseClient.GenericExecuteSpec peticion = cliente.sql("INSERT INTO transferencia (id, id_cuenta_origen, id_cuenta_destino, monto, gmf, debito_total, descripcion, estado, fecha_hora_utc, id_cliente, saldo_resultante) VALUES (:id, :origen, :destino, :monto, :gmf, :debito, :descripcion, :estado, :fecha, :cliente, :saldo)")
                .bind("id", transferencia.id())
                .bind("origen", transferencia.idCuentaOrigen())
                .bind("destino", transferencia.idCuentaDestino())
                .bind("monto", transferencia.monto())
                .bind("gmf", transferencia.gmf())
                .bind("debito", transferencia.debitoTotal())
                .bind("estado", transferencia.estado())
                .bind("fecha", transferencia.fechaHoraUtc())
                .bind("cliente", transferencia.idCliente())
                .bind("saldo", transferencia.saldoResultado());
        if (transferencia.descripcion() == null) {
            peticion = peticion.bindNull("descripcion", String.class);
        } else {
            peticion = peticion.bind("descripcion", transferencia.descripcion());
        }
        return peticion.fetch().rowsUpdated().map(filas -> transferencia.id().toString());
    }
}
