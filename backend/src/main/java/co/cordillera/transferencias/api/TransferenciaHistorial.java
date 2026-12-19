// #4.2 GET historial
package co.cordillera.transferencias.api;

// #4.2 fechaHora -05:00
public record TransferenciaHistorial(
        // #4.2 id transferencia
        String id,
        // #4.2 fechaHora -05:00
        String fechaHora,
        // #4.3 número enmascarado
        String cuentaDestino,
        // #4.2 montos enteros
        long monto,
        // #4.3 GMF 4 por mil
        long gmf,
        // #4.3 débito total
        long debitoTotal,
        // #4.2 estado EXITOSA/RECHAZADA
        String estado,
        // #4.1 descripción hasta 40
        String descripcion) {
}
