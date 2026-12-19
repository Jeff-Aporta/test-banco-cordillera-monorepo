// #5.1 2 endpoints, 2 entidades
package co.cordillera.transferencias.dominio;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

import org.springframework.stereotype.Service;

import co.cordillera.transferencias.api.CuentaResumen;
import co.cordillera.transferencias.api.HistorialRespuesta;
import co.cordillera.transferencias.api.TransferenciaHistorial;
import co.cordillera.transferencias.persistencia.CuentaEntidad;
import co.cordillera.transferencias.persistencia.CuentaRepositorio;
import co.cordillera.transferencias.persistencia.SemillaDatos;
import co.cordillera.transferencias.persistencia.TransferenciaEntidad;
import co.cordillera.transferencias.persistencia.TransferenciaRepositorio;
import reactor.core.publisher.Mono;

// #5.1 reglas de aprobación
@Service
public class ServicioTransferencias {

    private final CuentaRepositorio cuentas;
    private final TransferenciaRepositorio transferencias;
    private final CalendarioColombia calendario;
    // #4.1 cuentas iniciales
    private final SemillaDatos semilla;

    public ServicioTransferencias(CuentaRepositorio cuentas, TransferenciaRepositorio transferencias, CalendarioColombia calendario, SemillaDatos semilla) {
        this.cuentas = cuentas;
        this.transferencias = transferencias;
        this.calendario = calendario;
        this.semilla = semilla;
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
}
