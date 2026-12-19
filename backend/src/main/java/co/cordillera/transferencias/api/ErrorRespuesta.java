// #4.2 cuerpo codigo mensaje
package co.cordillera.transferencias.api;

// #4.2 422 SALDO_INSUFICIENTE
// #4.2 422 MISMA_CUENTA
// #4.2 400 VALIDACION
public record ErrorRespuesta(String codigo, String mensaje) {
}
