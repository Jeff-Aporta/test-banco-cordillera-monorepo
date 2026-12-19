package co.cordillera.transferencias.persistencia;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.r2dbc.connection.init.ResourceDatabasePopulator;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;

import co.cordillera.transferencias.dominio.CalendarioColombia;
import co.cordillera.transferencias.dominio.Gmf;
import io.r2dbc.spi.ConnectionFactory;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

// #4.1 cuentas iniciales
@Component
public class SemillaDatos implements ApplicationRunner {

    private static final long SEMILLA = 20261201L;

    // #4.1 60 transferencias históricas
    private static final int CANTIDAD_HISTORICAS = 60;

    // #4.1 históricas últimos 30 días
    private static final long MONTO_MINIMO_HISTORICO = 10_000L;

    // #4.1 históricas últimos 30 días
    private static final long MONTO_MAXIMO_HISTORICO = 500_000L;

    private static final List<String> DESCRIPCIONES = List.of("Mercado", "Servicios", "Recarga", "Pago de cuota", "Transferencia historia");

    private final ConnectionFactory connectionFactory;
    private final DatabaseClient cliente;
    private final Clock reloj;
    private final CalendarioColombia calendario;

    private final Mono<Void> listo;

    public SemillaDatos(ConnectionFactory connectionFactory, DatabaseClient cliente, Clock reloj, CalendarioColombia calendario) {
        this.connectionFactory = connectionFactory;
        this.cliente = cliente;
        this.reloj = reloj;
        this.calendario = calendario;
        this.listo = Mono.defer(this::prepararBase).cache();
    }

    @Override
    public void run(ApplicationArguments args) {
        this.listo.subscribe();
    }

    public Mono<Void> esperandoListo() {
        return this.listo;
    }

    private Mono<Void> prepararBase() {
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator(new ClassPathResource("schema.sql"));
        return populator.populate(connectionFactory).then(cargarDatosIniciales());
    }

    private Mono<Void> cargarDatosIniciales() {
        return contarCuentas()
                .flatMap(existentes -> existentes > 0 ? Mono.empty() : crearCuentas())
                .then(crearHistoricas())
                .then();
    }

    private Mono<Long> contarCuentas() {
        return cliente.sql("SELECT COUNT(*) FROM cuenta")
                .map((fila, meta) -> ((Number) fila.get(0)).longValue())
                .one();
    }

    // #4.1 cuenta 4001237788
    private Mono<Void> crearCuentas() {
        List<CuentaEntidad> iniciales = List.of(new CuentaEntidad(UUID.fromString("7f1c2a90-0001-4a10-9d00-000000000001"), "4001237788", "CLI-1001", "Laura Restrepo Gil", 2_500_000L, false, 0L), new CuentaEntidad(UUID.fromString("7f1c2a90-0002-4a10-9d00-000000000002"), "4001239921", "CLI-1001", "Laura Restrepo Gil", 800_000L, true, 0L), new CuentaEntidad(UUID.fromString("7f1c2a90-0003-4a10-9d00-000000000003"), "4005550143", "CLI-2002", "Andrés Mejía Ortiz", 15_000_000L, false, 0L), new CuentaEntidad(UUID.fromString("7f1c2a90-0004-4a10-9d00-000000000004"), "4007781200", "CLI-3003", "Paola Cárdenas Ruiz", 0L, false, 0L), new CuentaEntidad(UUID.fromString("7f1c2a90-0005-4a10-9d00-000000000005"), "4009904417", "CLI-4004", "Camilo Herrera Díaz", 1_004_000L, false, 0L));
        return Flux.fromIterable(iniciales)
                .flatMap(cuenta -> cliente.sql("INSERT INTO cuenta (id, numero, id_cliente, titular, saldo_disponible, exenta_gmf, version) VALUES (:id, :numero, :idCliente, :titular, :saldo, :exenta, 0)").bind("id", cuenta.id()).bind("numero", cuenta.numero()).bind("idCliente", cuenta.idCliente()).bind("titular", cuenta.titular()).bind("saldo", cuenta.saldoDisponible()).bind("exenta", cuenta.exentaGmf()).fetch().rowsUpdated().then())
                .then();
    }

    // #4.1 60 transferencias históricas
    private Mono<Void> crearHistoricas() {
        Random aleatorio = new Random(SEMILLA);
        Instant ahora = reloj.instant();
        LocalDateTime inicioHoy = calendario.inicioDiaUtc(ahora);
        LocalDateTime ahoraUtc = LocalDateTime.ofInstant(ahora, ZoneOffset.UTC);
        UUID idOrigen = UUID.fromString("7f1c2a90-0001-4a10-9d00-000000000001");
        UUID idDestino = UUID.fromString("7f1c2a90-0003-4a10-9d00-000000000003");

        List<TransferenciaEntidad> historicas = new ArrayList<>(CANTIDAD_HISTORICAS);
        for (int i = 0; i < CANTIDAD_HISTORICAS; i++) {
            long monto = MONTO_MINIMO_HISTORICO
                    + (long) (aleatorio.nextDouble() * (MONTO_MAXIMO_HISTORICO - MONTO_MINIMO_HISTORICO));
            monto = monto / 1000L * 1000L;
            long gmf = Gmf.calcular(monto, false);
            long diasAtras = 1L + aleatorio.nextInt(30);
            long horasAtras = aleatorio.nextInt(24);
            LocalDateTime fecha = ahoraUtc.minusDays(diasAtras).minusHours(horasAtras);
            if (!fecha.isBefore(inicioHoy)) {
                fecha = fecha.minusDays(1);
            }
            historicas.add(new TransferenciaEntidad(UUID.randomUUID(), idOrigen, idDestino, monto, gmf, monto + gmf, DESCRIPCIONES.get(aleatorio.nextInt(DESCRIPCIONES.size())), "EXITOSA", fecha, null, "CLI-1001", 2_500_000L));
        }
        return Flux.fromIterable(historicas)
                .flatMap(transferencia -> cliente.sql("INSERT INTO transferencia (id, id_cuenta_origen, id_cuenta_destino, monto, gmf, debito_total, descripcion, estado, fecha_hora_utc, clave_idempotencia, id_cliente, saldo_resultante) VALUES (:id, :origen, :destino, :monto, :gmf, :debito, :descripcion, :estado, :fecha, :clave, :cliente, :saldo)").bind("id", transferencia.id()).bind("origen", transferencia.idCuentaOrigen()).bind("destino", transferencia.idCuentaDestino()).bind("monto", transferencia.monto()).bind("gmf", transferencia.gmf()).bind("debito", transferencia.debitoTotal()).bind("descripcion", transferencia.descripcion()).bind("estado", transferencia.estado()).bind("fecha", transferencia.fechaHoraUtc()).bind("cliente", transferencia.idCliente()).bind("saldo", transferencia.saldoResultado()).bindNull("clave", String.class).fetch().rowsUpdated().then())
                .then();
    }
}
