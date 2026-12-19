// #4.2 cuerpo codigo mensaje
package co.cordillera.transferencias.dominio;

public class ErrorNegocioException extends RuntimeException {

    private final CodigoError codigo;

    // #5.1 reglas de aprobación
    public ErrorNegocioException(CodigoError codigo) {
        super(codigo.getMensaje());
        this.codigo = codigo;
    }

    // #4.2 400 VALIDACION
    public ErrorNegocioException(CodigoError codigo, String mensaje) {
        super(mensaje);
        this.codigo = codigo;
    }

    public CodigoError getCodigo() {
        return codigo;
    }
}
