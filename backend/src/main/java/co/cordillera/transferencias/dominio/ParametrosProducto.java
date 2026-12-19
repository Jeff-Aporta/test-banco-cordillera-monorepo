// #4.1 parámetros del producto
package co.cordillera.transferencias.dominio;

public final class ParametrosProducto {

    // #4.1 monto mínimo 1.000
    public static final long MONTO_MINIMO = 1_000L;

    // #4.1 monto máximo 3.000.000
    public static final long MONTO_MAXIMO = 3_000_000L;

    // #4.1 tope diario 5.000.000
    public static final long TOPE_DIARIO = 5_000_000L;

    // #4.1 descripción hasta 40
    public static final int DESCRIPCION_MAXIMA = 40;

    // #4.2 más reciente primero, tamano máx 50
    public static final int TAMANO_MAXIMO_PAGINA = 50;

    // #4.2 GET historial
    public static final int TAMANO_PAGINA_POR_DEFECTO = 20;

    private ParametrosProducto() {
    }
}
