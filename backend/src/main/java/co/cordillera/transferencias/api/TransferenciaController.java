// #6 Java 17, WebFlux
package co.cordillera.transferencias.api;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import co.cordillera.transferencias.dominio.CodigoError;
import co.cordillera.transferencias.dominio.ErrorNegocioException;
import co.cordillera.transferencias.dominio.ParametrosProducto;
import co.cordillera.transferencias.dominio.ServicioTransferencias;
import jakarta.validation.Valid;
import reactor.core.publisher.Mono;

// #5.1 2 endpoints, 2 entidades
@RestController
@RequestMapping("/api/v1")
public class TransferenciaController {

    private final ServicioTransferencias servicio;

    public TransferenciaController(ServicioTransferencias servicio) {
        this.servicio = servicio;
    }

    // #4.2 POST transferencias
    // #4.2 X-Cliente-Id sin tokens
    // #2 sin doble débito
    @PostMapping("/transferencias")
    public Mono<ResponseEntity<TransferenciaRespuesta>> crear(@RequestHeader(value = "X-Cliente-Id", required = false) String idCliente, @RequestHeader(value = "Idempotency-Key", required = false) String claveIdempotencia, @Valid @RequestBody CrearTransferenciaSolicitud solicitud) {
        if (idCliente == null || idCliente.isBlank()) {
            return Mono.error(new ErrorNegocioException(CodigoError.VALIDACION, "Falta la cabecera X-Cliente-Id del cliente autenticado."));
        }
        // #4.2 respuesta 201 campos
        return servicio.crear(idCliente, solicitud, claveIdempotencia)
                .map(respuesta -> ResponseEntity.status(HttpStatus.CREATED).body(respuesta));
    }

    // #4.2 GET historial
    // #4.2 tamano máx 50
    @GetMapping("/cuentas/{idCuenta}/transferencias")
    public Mono<HistorialRespuesta> historial(@RequestHeader(value = "X-Cliente-Id", required = false) String idCliente, @PathVariable UUID idCuenta, @RequestParam(name = "pagina", defaultValue = "0") int pagina, @RequestParam(name = "tamano", defaultValue = "" + ParametrosProducto.TAMANO_PAGINA_POR_DEFECTO) int tamano) {
        if (idCliente == null || idCliente.isBlank()) {
            return Mono.error(new ErrorNegocioException(CodigoError.VALIDACION, "Falta la cabecera X-Cliente-Id del cliente autenticado."));
        }
        return servicio.historial(idCliente, idCuenta, pagina, tamano);
    }
}
