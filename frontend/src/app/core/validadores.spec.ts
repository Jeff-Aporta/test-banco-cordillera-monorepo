import { FormControl } from '@angular/forms';
import { MENSAJES_CAMPO } from './mensajes';
import { validadorCuentaDistinta, validadorDescripcion, validadorMonto, validadorNumeroCuentaDestino } from './validadores';

// #7 un solo comando de pruebas
// #5.1 prueba por regla
describe('Validadores del formulario', () => {
  // #4.2 400 VALIDACION
  it('exige 10 dígitos en la cuenta destino', () => {
    const validador = validadorNumeroCuentaDestino();
    expect(validador(new FormControl('4005550143'))).toBeNull();
    expect(validador(new FormControl('400555014'))?.['destinoFormato']).toBe(MENSAJES_CAMPO.DESTINO_FORMATO);
    expect(validador(new FormControl('40055501431'))?.['destinoFormato']).toBe(MENSAJES_CAMPO.DESTINO_FORMATO);
  });

  // #4.2 422 MISMA_CUENTA
  it('rechaza la cuenta destino igual a la origen', () => {
    const validador = validadorCuentaDistinta('4001237788');
    expect(validador(new FormControl('4001237788'))?.['destinoIgualOrigen']).toBe(MENSAJES_CAMPO.DESTINO_IGUAL_ORIGEN);
    expect(validador(new FormControl('4005550143'))).toBeNull();
  });

  // #4.2 montos enteros COP
  // #4.1 máximo 3.000.000
  // #4.1 mínimo 1.000
  it('exige un monto entero dentro del rango por operación', () => {
    const validador = validadorMonto(1000, 3000000);
    expect(validador(new FormControl(1000))).toBeNull();
    expect(validador(new FormControl(3000000))).toBeNull();
    expect(validador(new FormControl(999))?.['montoRango']).toBe(MENSAJES_CAMPO.MONTO_RANGO);
    expect(validador(new FormControl(3000001))?.['montoRango']).toBe(MENSAJES_CAMPO.MONTO_RANGO);
    expect(validador(new FormControl(1000.5))?.['montoEntero']).toBe(MENSAJES_CAMPO.MONTO_ENTERO);
  });

  // #4.1 descripción 40 caracteres
  it('limita la descripción a 40 caracteres', () => {
    const validador = validadorDescripcion(40);
    expect(validador(new FormControl('a'.repeat(40)))).toBeNull();
    expect(validador(new FormControl('a'.repeat(41)))?.['descripcionLarga']).toBe(MENSAJES_CAMPO.DESCRIPCION_LARGA);
  });
});
