// #4.2 montos enteros
package co.cordillera.transferencias.api;

import java.io.IOException;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

import co.cordillera.transferencias.dominio.CodigoError;
import co.cordillera.transferencias.dominio.ErrorNegocioException;

// #4.2 400 VALIDACION
public class MontoEnteroDeserializer extends JsonDeserializer<Long> {

    // #4.2 monto no entero
    public static final String MENSAJE_MONTO_ENTERO = "El monto debe ser un número entero de pesos.";

    // #4.2 formato destino y monto
    @Override
    public Long deserialize(JsonParser parser, DeserializationContext contexto) throws IOException {
        if (parser.currentToken() == JsonToken.VALUE_NUMBER_INT) {
            return parser.getLongValue();
        }
        throw new ErrorNegocioException(CodigoError.VALIDACION, MENSAJE_MONTO_ENTERO);
    }
}
