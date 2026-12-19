// #4.2 POST transferencias
package co.cordillera.transferencias.api;

import java.util.UUID;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// #4.2 descripción
public record CrearTransferenciaSolicitud(

        // #4.2 404 CUENTA_NO_ENCONTRADA
        @NotNull(message = "El campo idCuentaOrigen es obligatorio.")
        UUID idCuentaOrigen,

        // #4.2 400 VALIDACION
        @NotBlank(message = "El campo numeroCuentaDestino es obligatorio.")
        @Pattern(regexp = "\\d{10}", message = "El número de cuenta destino debe tener 10 dígitos.")
        String numeroCuentaDestino,

        // #4.2 montos enteros
        @NotNull(message = "El campo monto es obligatorio.")
        @JsonDeserialize(using = MontoEnteroDeserializer.class)
        Long monto,

        // #4.1 descripción hasta 40
        @Size(max = 40, message = "La descripción admite máximo 40 caracteres.")
        String descripcion) {
}
