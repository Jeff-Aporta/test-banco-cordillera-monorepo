// #4.3 número enmascarado
package co.cordillera.transferencias.dominio;

public final class Enmascarado {

    // #4.2 número enmascarado
    private static final String PREFIJO = "XXXXXX";

    private Enmascarado() {
    }

    // #6 datos personales protegidos
    public static String enmascarar(String numero) {
        if (numero == null || numero.isEmpty()) {
            return PREFIJO;
        }
        String ultimos = numero.length() <= 4 ? numero : numero.substring(numero.length() - 4);
        return PREFIJO + ultimos;
    }
}
