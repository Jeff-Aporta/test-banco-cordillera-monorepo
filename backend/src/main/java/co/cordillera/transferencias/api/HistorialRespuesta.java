// #4.2 GET historial
package co.cordillera.transferencias.api;

import java.util.List;

// #4.2 más reciente primero, tamano máx 50
public record HistorialRespuesta(
        // #4.2 cuenta resumen
        CuentaResumen cuenta,
        // #4.2 fechaHora -05:00
        List<TransferenciaHistorial> transferencias,
        // #4.2 pagina tamano total
        int pagina,
        // #4.2 tamano máx 50
        int tamano,
        // #4.1 60 transferencias históricas
        long totalElementos) {
}
