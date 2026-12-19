// #4.3 GMF 4 por mil
package co.cordillera.transferencias.dominio;

public final class Gmf {

    // #4.3 GMF 4 por mil
    private static final long POR_MIL = 4L;

    private Gmf() {
    }

    // #4.3 GMF redondeo mitad arriba
    public static long calcular(long monto, boolean exenta) {
        if (exenta) {
            // #4.3 cuenta exenta GMF
            return 0L;
        }
        return (monto * POR_MIL + 500) / 1000;
    }
}
