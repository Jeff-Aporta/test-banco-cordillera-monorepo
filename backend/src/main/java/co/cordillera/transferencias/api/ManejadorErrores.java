// #4.2 cuerpo codigo mensaje
package co.cordillera.transferencias.api;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.codec.DecodingException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebInputException;

import co.cordillera.transferencias.dominio.CodigoError;
import co.cordillera.transferencias.dominio.ErrorNegocioException;
import reactor.core.publisher.Mono;

// #5.1 prueba por regla y código
@RestControllerAdvice
public class ManejadorErrores {

    private static final Logger log = LoggerFactory.getLogger(ManejadorErrores.class);

    // #4.2 422 MISMA_CUENTA
    @ExceptionHandler(ErrorNegocioException.class)
    public Mono<ResponseEntity<ErrorRespuesta>> errorNegocio(ErrorNegocioException error) {
        CodigoError codigo = error.getCodigo();
        log.warn("Error de negocio: {} - {}", codigo.name(), error.getMessage());
        return Mono.just(ResponseEntity.status(codigo.getEstado()).body(new ErrorRespuesta(codigo.name(), error.getMessage())));
    }

    // #4.2 400 VALIDACION
    @ExceptionHandler(WebExchangeBindException.class)
    public Mono<ResponseEntity<ErrorRespuesta>> errorValidacion(WebExchangeBindException error) {
        String mensaje = error.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(campo -> campo.getDefaultMessage())
                .orElse(CodigoError.VALIDACION.getMensaje());
        log.warn("Error de validación: {}", mensaje);
        return respuestaDeValidacion(mensaje);
    }

    // #4.2 destino 10 dígitos
    @ExceptionHandler(ServerWebInputException.class)
    public Mono<ResponseEntity<ErrorRespuesta>> errorEntrada(ServerWebInputException error) {
        log.warn("Error de formato en la solicitud: {}", error.getClass().getSimpleName());
        return respuestaDeEntrada(error);
    }

    // #4.2 montos enteros
    @ExceptionHandler(DecodingException.class)
    public Mono<ResponseEntity<ErrorRespuesta>> errorDecodificacion(DecodingException error) {
        log.warn("Error de formato en la solicitud: {}", error.getClass().getSimpleName());
        return respuestaDeEntrada(error);
    }

    // #4.2 monto entero, descripción 40
    private Mono<ResponseEntity<ErrorRespuesta>> respuestaDeEntrada(Throwable error) {
        ErrorNegocioException errorNegocio = buscarErrorNegocio(error);
        if (errorNegocio != null) {
            return errorNegocio(errorNegocio);
        }
        return respuestaDeValidacion("La solicitud no tiene el formato esperado.");
    }

    // #4.2 422 CUENTA_DESTINO_INEXISTENTE
    private ErrorNegocioException buscarErrorNegocio(Throwable error) {
        Throwable actual = error;
        while (actual != null) {
            if (actual instanceof ErrorNegocioException errorNegocio) {
                return errorNegocio;
            }
            actual = actual.getCause();
        }
        return null;
    }

    // #4.2 404 CUENTA_NO_ENCONTRADA
    @ExceptionHandler(ResponseStatusException.class)
    public Mono<ResponseEntity<ErrorRespuesta>> errorEstado(ResponseStatusException error) {
        HttpStatus estado = HttpStatus.resolve(error.getStatusCode().value());
        if (estado == null || estado.is4xxClientError()) {
            log.warn("Solicitud rechazada: {}", error.getStatusCode());
            return Mono.just(ResponseEntity.status(estado == null ? HttpStatus.BAD_REQUEST : estado).body(new ErrorRespuesta(CodigoError.VALIDACION.name(), CodigoError.VALIDACION.getMensaje())));
        }
        return errorInterno(error);
    }

    // #4.2 cuerpo codigo mensaje
    @ExceptionHandler(Exception.class)
    public Mono<ResponseEntity<ErrorRespuesta>> errorInterno(Exception error) {
        log.error("Error inesperado: {}", error.getClass().getName());
        log.debug("Traza del error inesperado", error);
        return Mono.just(ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(new ErrorRespuesta("ERROR_INTERNO", "Ocurrió un error al procesar la solicitud.")));
    }

    // #4.2 formato inválido
    private Mono<ResponseEntity<ErrorRespuesta>> respuestaDeValidacion(String mensaje) {
        return Mono.just(ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorRespuesta(CodigoError.VALIDACION.name(), mensaje)));
    }
}
