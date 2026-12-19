package co.cordillera.transferencias.persistencia;

import java.time.LocalDateTime;
import java.util.UUID;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

@Table("transferencia")
public record TransferenciaEntidad(

        @Id
        // #4.1 cuentas iniciales
        @Column("id")
        UUID id,

        // #4.1 cuentas iniciales
        @Column("id_cuenta_origen")
        UUID idCuentaOrigen,

        // #4.3 número enmascarado
        @Column("id_cuenta_destino")
        UUID idCuentaDestino,

        // #4.2 montos enteros
        @Column("monto")
        long monto,

        // #4.3 GMF 4 por mil
        @Column("gmf")
        long gmf,

        // #4.3 débito total
        @Column("debito_total")
        long debitoTotal,

        // #4.1 descripción hasta 40
        @Column("descripcion")
        String descripcion,

        // #4.2 estado EXITOSA/RECHAZADA
        @Column("estado")
        String estado,

        // #6 UTC servidor, UTC-5 cliente
        @Column("fecha_hora_utc")
        LocalDateTime fechaHoraUtc,

        // #2 sin doble débito
        @Column("clave_idempotencia")
        String claveIdempotencia,

        // #4.2 sesión CLI-1001
        @Column("id_cliente")
        String idCliente,

        // #4.3 saldo disponible
        @Column("saldo_resultante")
        long saldoResultado) {
}
