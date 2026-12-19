// #4.2 GET historial
package co.cordillera.transferencias.api;

// #4.2 respuesta cuenta
public record CuentaResumen(
        // #4.2 id cuenta
        String id,
        // #4.3 número enmascarado
        String numero,
        // #4.3 saldo disponible
        long saldoDisponible,
        // #4.3 cuenta exenta GMF
        boolean exentaGmf,
        // #4.3 cupo diario disponible
        long cupoDiarioDisponible) {
}
