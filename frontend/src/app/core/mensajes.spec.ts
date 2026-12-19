import { CODIGOS, MENSAJES_ERROR, mensajeDeError } from './mensajes';

// #7 un solo comando de pruebas
// #5.1 prueba por regla
describe('Mensajes de la aplicación', () => {
  // #4.2 cuerpo codigo mensaje
  it('tiene un mensaje para cada código de error del contrato', () => {
    for (const codigo of Object.values(CODIGOS)) {
      expect(MENSAJES_ERROR[codigo]).toBeTruthy();
    }
  });

  // #5.2 mensajes iguales al servidor
  it('usa exactamente los mismos textos que devuelve el servidor', () => {
    // #4.2 400 VALIDACION
    expect(MENSAJES_ERROR[CODIGOS.VALIDACION]).toBe('La solicitud no tiene los datos válidos para procesar la transferencia.');
    // #4.2 404 CUENTA_NO_ENCONTRADA
    expect(MENSAJES_ERROR[CODIGOS.CUENTA_NO_ENCONTRADA]).toBe('La cuenta no existe o no pertenece al cliente.');
    // #4.2 422 MISMA_CUENTA
    expect(MENSAJES_ERROR[CODIGOS.MISMA_CUENTA]).toBe('La cuenta origen y la cuenta destino no pueden ser la misma.');
    // #4.2 422 CUENTA_DESTINO_INEXISTENTE
    expect(MENSAJES_ERROR[CODIGOS.CUENTA_DESTINO_INEXISTENTE]).toBe('La cuenta destino no existe en el banco.');
    // #4.2 422 MONTO_FUERA_DE_RANGO
    expect(MENSAJES_ERROR[CODIGOS.MONTO_FUERA_DE_RANGO]).toBe('El monto debe estar entre 1.000 y 3.000.000 de pesos.');
    // #4.2 422 TOPE_DIARIO_EXCEDIDO
    expect(MENSAJES_ERROR[CODIGOS.TOPE_DIARIO_EXCEDIDO]).toBe('La transferencia supera el tope diario de 5.000.000 de pesos de la cuenta.');
    // #4.2 422 SALDO_INSUFICIENTE
    expect(MENSAJES_ERROR[CODIGOS.SALDO_INSUFICIENTE]).toBe('El saldo disponible no cubre el monto más el GMF de la transferencia.');
    // #2 doble débito 30-nov
    expect(MENSAJES_ERROR[CODIGOS.CLAVE_IDEMPOTENCIA_REUTILIZADA]).toBe('La clave de idempotencia ya se usó para otra transferencia.');
  });

  // #4.2 cuerpo codigo mensaje
  it('devuelve el mensaje del código recibido', () => {
    expect(mensajeDeError(CODIGOS.SALDO_INSUFICIENTE)).toBe(MENSAJES_ERROR[CODIGOS.SALDO_INSUFICIENTE]);
  });

  // #4.2 cuerpo codigo mensaje
  it('devuelve un mensaje genérico para un código desconocido', () => {
    expect(mensajeDeError('OTRO_CODIGO')).toBe(MENSAJES_ERROR[CODIGOS.VALIDACION]);
  });
});
