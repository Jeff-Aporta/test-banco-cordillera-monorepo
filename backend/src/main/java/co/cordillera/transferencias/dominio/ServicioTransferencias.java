// #5.1 2 endpoints, 2 entidades
package co.cordillera.transferencias.dominio;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.reactive.TransactionalOperator;

import co.cordillera.transferencias.api.CrearTransferenciaSolicitud;
import co.cordillera.transferencias.api.CuentaResumen;
import co.cordillera.transferencias.api.HistorialRespuesta;
import co.cordillera.transferencias.api.TransferenciaHistorial;
import co.cordillera.transferencias.api.TransferenciaRespuesta;
import co.cordillera.transferencias.persistencia.CuentaEntidad;
import co.cordillera.transferencias.persistencia.CuentaRepositorio;
import co.cordillera.transferencias.persistencia.EscrituraCuentas;
import co.cordillera.transferencias.persistencia.EscrituraTransferencias;
import co.cordillera.transferencias.persistencia.SemillaDatos;
import co.cordillera.transferencias.persistencia.TransferenciaEntidad;
import co.cordillera.transferencias.persistencia.TransferenciaRepositorio;
import reactor.core.publisher.Mono;

// #5.1 reglas de aprobación
@Service
public class ServicioTransferencias {

    private final CuentaRepositorio cuentas;
    private final TransferenciaRepositorio transferencias;
    private final EscrituraCuentas escritura;
    private final EscrituraTransferencias escrituraTransferencias;
    private final TransactionalOperator transaccional;
    private final CalendarioColombia calendario;
    // #4.1 cuentas iniciales
    private final SemillaDatos semilla;

    public ServicioTransferencias(CuentaRepositorio cuentas, TransferenciaRepositorio transferencias, EscrituraCuentas escritura, EscrituraTransferencias escrituraTransferencias, TransactionalOperator transaccional, CalendarioColombia calendario, SemillaDatos semilla) {
        this.cuentas = cuentas;
        this.transferencias = transferencias;
        this.escritura = escritura;
        this.escrituraTransferencias = escrituraTransferencias;
        this.transaccional = transaccional;
        this.calendario = calendario;
        this.semilla = semilla;
    }

    // #4.2 POST transferencias
    public Mono<TransferenciaRespuesta> crear(String idCliente, CrearTransferenciaSolicitud solicitud, String clave) {
        return semilla.esperandoListo()
                .then(Mono.defer(() -> {
                    long monto = solicitud.monto();
                    return cuentas.findById(solicitud.idCuentaOrigen())
                            // #4.2 X-Cliente-Id, sin tokens
                            .filter(cuenta -> cuenta.idCliente().equals(idCliente))
                            // #4.2 404 CUENTA_NO_ENCONTRADA
                            .switchIfEmpty(Mono.error(new ErrorNegocioException(CodigoError.CUENTA_NO_ENCONTRADA)))
                            .flatMap(origen -> {
                                if (origen.numero().equals(solicitud.numeroCuentaDestino())) {
                                    // #4.2 422 MISMA_CUENTA
                                    return Mono.error(new ErrorNegocioException(CodigoError.MISMA_CUENTA));
                                }
                                return cuentas.findByNumero(solicitud.numeroCuentaDestino())
                                        // #4.2 422 CUENTA_DESTINO_INEXISTENTE
                                        .switchIfEmpty(Mono.error(new ErrorNegocioException(CodigoError.CUENTA_DESTINO_INEXISTENTE)))
                                        .flatMap(destino -> {
                                            // #4.1 monto máximo 3.000.000
                                            // #4.1 monto mínimo 1.000
                                            if (monto < ParametrosProducto.MONTO_MINIMO || monto > ParametrosProducto.MONTO_MAXIMO) {
                                                return Mono.error(new ErrorNegocioException(CodigoError.MONTO_FUERA_DE_RANGO));
                                            }
                                            return ejecutarTransferencia(idCliente, solicitud, clave, origen, destino);
                                        });
                            });
                }))
                // #4.1 l.30 no reintentar POST
                .onErrorResume(DataIntegrityViolationException.class, original -> repetirPorClave(idCliente, solicitud, clave, original));
    }

    // #4.2 GET historial
    public Mono<HistorialRespuesta> historial(String idCliente, UUID idCuenta, int pagina, int tamano) {
        // #4.2 400 VALIDACION
        if (pagina < 0) {
            return Mono.error(new ErrorNegocioException(CodigoError.VALIDACION, "El número de página no puede ser negativo."));
        }
        // #4.2 tamano máx 50
        if (tamano < 1 || tamano > ParametrosProducto.TAMANO_MAXIMO_PAGINA) {
            return Mono.error(new ErrorNegocioException(CodigoError.VALIDACION, "El tamaño de página debe estar entre 1 y " + ParametrosProducto.TAMANO_MAXIMO_PAGINA + "."));
        }
        Instant ahora = calendario.ahora();
        LocalDateTime desde = calendario.inicioDiaUtc(ahora);
        LocalDateTime hasta = calendario.finDiaUtc(ahora);
        return semilla.esperandoListo()
                .then(cuentas.findById(idCuenta).filter(cuenta -> cuenta.idCliente().equals(idCliente)).switchIfEmpty(Mono.error(new ErrorNegocioException(CodigoError.CUENTA_NO_ENCONTRADA))))
                // #4.3 cupo diario disponible
                .flatMap(cuenta -> Mono.zip(transferencias.historial(idCuenta, idCliente, tamano, (long) pagina * tamano).collectList(), transferencias.contarHistorial(idCuenta, idCliente), transferencias.montosDelDia(idCuenta, desde, hasta))
                        .flatMap(datos -> construirHistorial(cuenta, datos.getT1(), datos.getT2(), datos.getT3(), pagina, tamano)));
    }

    private Mono<HistorialRespuesta> construirHistorial(CuentaEntidad cuenta, List<TransferenciaEntidad> filas, long total, long enviadoHoy, int pagina, int tamano) {
        List<UUID> destinos = filas.stream()
                .map(TransferenciaEntidad::idCuentaDestino)
                .distinct()
                .toList();
        return cuentas.findAllById(destinos)
                .collectMap(CuentaEntidad::id, Function.identity())
                .map((Map<UUID, CuentaEntidad> porId) -> {
                    List<TransferenciaHistorial> historial = filas.stream()
                            // #4.3 número enmascarado
                            .map(fila -> new TransferenciaHistorial(fila.id().toString(), calendario.formatear(fila.fechaHoraUtc()), Enmascarado.enmascarar(porId.get(fila.idCuentaDestino()).numero()), fila.monto(), fila.gmf(), fila.debitoTotal(), fila.estado(), fila.descripcion()))
                            .toList();
                    // #4.1 tope diario 5.000.000
                    long cupo = Math.max(0L, ParametrosProducto.TOPE_DIARIO - enviadoHoy);
                    CuentaResumen resumen = new CuentaResumen(cuenta.id().toString(), Enmascarado.enmascarar(cuenta.numero()), cuenta.saldoDisponible(), cuenta.exentaGmf(), cupo);
                    return new HistorialRespuesta(resumen, historial, pagina, tamano, total);
                });
    }

    private Mono<TransferenciaRespuesta> ejecutarTransferencia(String idCliente, CrearTransferenciaSolicitud solicitud, String clave, CuentaEntidad origen, CuentaEntidad destino) {
        // #4.1 l.30 no reintentar POST
        return transaccional.transactional(Mono.defer(() -> {
            if (clave == null || clave.isBlank()) {
                return procesarNueva(idCliente, solicitud, clave, origen, destino);
            }
            return transferencias.findByIdClienteAndClaveIdempotencia(idCliente, clave)
                    .flatMap(existente -> responderConExistente(existente, solicitud))
                    .switchIfEmpty(Mono.defer(() -> procesarNueva(idCliente, solicitud, clave, origen, destino)));
        }));
    }

    private Mono<TransferenciaRespuesta> procesarNueva(String idCliente, CrearTransferenciaSolicitud solicitud, String clave, CuentaEntidad origen, CuentaEntidad destino) {
        long monto = solicitud.monto();
        // #6 saldo nunca negativo
        return escritura.bloquearPorIds(origen.id(), destino.id())
                .flatMap(bloqueadas -> {
                    CuentaEntidad origenBloqueado = buscar(bloqueadas, origen.id());
                    CuentaEntidad destinoBloqueado = buscar(bloqueadas, destino.id());
                    if (origenBloqueado == null || destinoBloqueado == null) {
                        return Mono.error(new ErrorNegocioException(CodigoError.CUENTA_NO_ENCONTRADA));
                    }
                    // #4.3 débito total
                    long gmf = Gmf.calcular(monto, origenBloqueado.exentaGmf());
                    long debito = monto + gmf;
                    Instant ahora = calendario.ahora();
                    return transferencias
                            .montosDelDia(origenBloqueado.id(), calendario.inicioDiaUtc(ahora), calendario.finDiaUtc(ahora))
                            .flatMap(enviadoHoy -> {
                                // #4.3 tope diario sin GMF
                                if (enviadoHoy + monto > ParametrosProducto.TOPE_DIARIO) {
                                    return Mono.error(new ErrorNegocioException(CodigoError.TOPE_DIARIO_EXCEDIDO));
                                }
                                // #4.2 422 SALDO_INSUFICIENTE
                                if (origenBloqueado.saldoDisponible() < debito) {
                                    return Mono.error(new ErrorNegocioException(CodigoError.SALDO_INSUFICIENTE));
                                }
                                // #5.1 débito y crédito atómicos
                                return escritura.debitar(origenBloqueado.id(), debito)
                                        .flatMap(filasDebito -> {
                                            if (filasDebito != 1L) {
                                                return Mono.error(new ErrorNegocioException(CodigoError.SALDO_INSUFICIENTE));
                                            }
                                            return escritura.creditar(destinoBloqueado.id(), monto)
                                                    .then(Mono.defer(() -> registrarTransferencia(idCliente, solicitud, clave, origenBloqueado, destinoBloqueado, monto, gmf, debito, ahora)));
                                        });
                            });
                });
    }

    private Mono<TransferenciaRespuesta> registrarTransferencia(String idCliente, CrearTransferenciaSolicitud solicitud, String clave, CuentaEntidad origen, CuentaEntidad destino, long monto, long gmf, long debito, Instant ahora) {
        // #4.2 estado EXITOSA/RECHAZADA
        // #6 UTC servidor, UTC-5 cliente
        TransferenciaEntidad nueva = new TransferenciaEntidad(UUID.randomUUID(), origen.id(), destino.id(), monto, gmf, debito, normalizar(solicitud.descripcion()), "EXITOSA", LocalDateTime.ofInstant(ahora, ZoneOffset.UTC).truncatedTo(ChronoUnit.MILLIS), clave, idCliente, origen.saldoDisponible() - debito);
        return escrituraTransferencias.insertar(nueva)
                .map(id -> new TransferenciaRespuesta(id, nueva.estado(), nueva.monto(), nueva.gmf(), nueva.debitoTotal(), nueva.saldoResultado(), Enmascarado.enmascarar(destino.numero()), calendario.formatear(nueva.fechaHoraUtc())));
    }

    private Mono<TransferenciaRespuesta> repetirPorClave(String idCliente, CrearTransferenciaSolicitud solicitud, String clave, Throwable original) {
        if (clave == null || clave.isBlank()) {
            return Mono.error(original);
        }
        return transferencias.findByIdClienteAndClaveIdempotencia(idCliente, clave)
                .flatMap(existente -> responderConExistente(existente, solicitud))
                .switchIfEmpty(Mono.error(original));
    }

    // #2 sin doble débito
    private Mono<TransferenciaRespuesta> responderConExistente(TransferenciaEntidad existente, CrearTransferenciaSolicitud solicitud) {
        return mismoCuerpo(existente, solicitud)
                .flatMap(igual -> igual ? respuestaDesde(existente) : Mono.error(new ErrorNegocioException(CodigoError.CLAVE_IDEMPOTENCIA_REUTILIZADA)));
    }

    private Mono<Boolean> mismoCuerpo(TransferenciaEntidad existente, CrearTransferenciaSolicitud solicitud) {
        if (existente.monto() != solicitud.monto() || !existente.idCuentaOrigen().equals(solicitud.idCuentaOrigen()) || !Objects.equals(existente.descripcion(), normalizar(solicitud.descripcion()))) {
            return Mono.just(false);
        }
        return cuentas.findByNumero(solicitud.numeroCuentaDestino())
                .map(destino -> destino.id().equals(existente.idCuentaDestino()))
                .defaultIfEmpty(false);
    }

    private Mono<TransferenciaRespuesta> respuestaDesde(TransferenciaEntidad existente) {
        return cuentas.findById(existente.idCuentaDestino())
                .map(destino -> new TransferenciaRespuesta(existente.id().toString(), existente.estado(), existente.monto(), existente.gmf(), existente.debitoTotal(), existente.saldoResultado(), Enmascarado.enmascarar(destino.numero()), calendario.formatear(existente.fechaHoraUtc())));
    }

    private static CuentaEntidad buscar(List<CuentaEntidad> cuentas, UUID id) {
        return cuentas.stream()
                .filter(cuenta -> cuenta.id().equals(id))
                .findFirst()
                .orElse(null);
    }

    // #4.1 descripción hasta 40
    private static String normalizar(String descripcion) {
        return descripcion == null || descripcion.isBlank() ? null : descripcion.trim();
    }
}
