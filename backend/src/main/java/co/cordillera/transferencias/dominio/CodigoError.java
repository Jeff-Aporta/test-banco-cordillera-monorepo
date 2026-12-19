// #4.2 cuerpo codigo mensaje
package co.cordillera.transferencias.dominio;

import org.springframework.http.HttpStatus;

public enum CodigoError {

    // #4.2 400 VALIDACION
    VALIDACION(HttpStatus.BAD_REQUEST, "La solicitud no tiene los datos válidos para procesar la transferencia."),
    // #4.2 404 CUENTA_NO_ENCONTRADA
    CUENTA_NO_ENCONTRADA(HttpStatus.NOT_FOUND, "La cuenta no existe o no pertenece al cliente."),
    // #4.2 422 MISMA_CUENTA
    MISMA_CUENTA(HttpStatus.UNPROCESSABLE_ENTITY, "La cuenta origen y la cuenta destino no pueden ser la misma."),
    // #4.2 422 CUENTA_DESTINO_INEXISTENTE
    CUENTA_DESTINO_INEXISTENTE(HttpStatus.UNPROCESSABLE_ENTITY, "La cuenta destino no existe en el banco."),
    // #4.2 422 MONTO_FUERA_DE_RANGO
    MONTO_FUERA_DE_RANGO(HttpStatus.UNPROCESSABLE_ENTITY, "El monto debe estar entre 1.000 y 3.000.000 de pesos."),
    // #4.2 422 TOPE_DIARIO_EXCEDIDO
    TOPE_DIARIO_EXCEDIDO(HttpStatus.UNPROCESSABLE_ENTITY, "La transferencia supera el tope diario de 5.000.000 de pesos de la cuenta."),
    // #4.2 422 SALDO_INSUFICIENTE
    SALDO_INSUFICIENTE(HttpStatus.UNPROCESSABLE_ENTITY, "El saldo disponible no cubre el monto más el GMF de la transferencia."),
    // #2 sin doble débito
    CLAVE_IDEMPOTENCIA_REUTILIZADA(HttpStatus.UNPROCESSABLE_ENTITY, "La clave de idempotencia ya se usó para otra transferencia.");

    private final HttpStatus estado;
    private final String mensaje;

    CodigoError(HttpStatus estado, String mensaje) {
        this.estado = estado;
        this.mensaje = mensaje;
    }

    public HttpStatus getEstado() {
        return estado;
    }

    public String getMensaje() {
        return mensaje;
    }
}
