// #4.2 POST transferencias
package co.cordillera.transferencias.api;

// #4.2 respuesta 201
public record TransferenciaRespuesta(
        // #4.2 id transferencia
        String id,
        // #4.2 estado EXITOSA/RECHAZADA
        String estado,
        // #4.2 montos enteros
        long monto,
        // #4.3 GMF 4 por mil
        long gmf,
        // #4.3 débito total
        long debitoTotal,
        // #4.3 saldo disponible
        long saldoDisponible,
        // #4.3 número enmascarado
        String cuentaDestino,
        // #6 UTC servidor, UTC-5 cliente
        String fechaHora) {
}
