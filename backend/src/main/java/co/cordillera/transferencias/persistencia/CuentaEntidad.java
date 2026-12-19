package co.cordillera.transferencias.persistencia;

import java.util.UUID;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

@Table("cuenta")
public record CuentaEntidad(

        @Id
        // #4.1 cuentas iniciales
        @Column("id")
        UUID id,

        // #4.3 número enmascarado
        @Column("numero")
        String numero,

        // #4.2 sesión CLI-1001
        @Column("id_cliente")
        String idCliente,

        // #6 datos personales protegidos
        @Column("titular")
        String titular,

        // #4.3 saldo disponible
        @Column("saldo_disponible")
        long saldoDisponible,

        // #4.3 cuenta exenta GMF
        @Column("exenta_gmf")
        boolean exentaGmf,

        // #6 saldo nunca negativo
        @Column("version")
        long version) {
}
