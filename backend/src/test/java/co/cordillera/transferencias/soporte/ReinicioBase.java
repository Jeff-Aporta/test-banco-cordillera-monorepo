package co.cordillera.transferencias.soporte;

import java.util.List;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
public class ReinicioBase {

    // #4.1 cuenta 4005550143
    private static final List<String[]> SALDOS_INICIALES = List.of(new String[] {"4001237788", "2500000"}, new String[] {"4001239921", "800000"}, new String[] {"4005550143", "15000000"}, new String[] {"4007781200", "0"}, new String[] {"4009904417", "1004000"});

    private final DatabaseClient cliente;

    public ReinicioBase(DatabaseClient cliente) {
        this.cliente = cliente;
    }

    public Mono<Void> reiniciar() {
        Mono<Void> limpieza = Mono.from(cliente.sql("DELETE FROM transferencia WHERE descripcion LIKE 'prueba%'").fetch().rowsUpdated())
                .then();
        Mono<Void> saldos = Flux.fromIterable(SALDOS_INICIALES)
                .flatMap(saldo -> Mono.from(cliente.sql("UPDATE cuenta SET saldo_disponible = :saldo WHERE numero = :numero").bind("saldo", Long.parseLong(saldo[1])).bind("numero", saldo[0]).fetch().rowsUpdated()).then())
                .then();
        return limpieza.then(saldos);
    }
}
