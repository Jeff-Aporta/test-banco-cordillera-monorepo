// #4.2 cuerpo codigo mensaje
export const CODIGOS = {
  // #4.2 400 VALIDACION
  VALIDACION: 'VALIDACION',
  // #4.2 404 CUENTA_NO_ENCONTRADA
  CUENTA_NO_ENCONTRADA: 'CUENTA_NO_ENCONTRADA',
  // #4.2 422 MISMA_CUENTA
  MISMA_CUENTA: 'MISMA_CUENTA',
  // #4.2 422 CUENTA_DESTINO_INEXISTENTE
  CUENTA_DESTINO_INEXISTENTE: 'CUENTA_DESTINO_INEXISTENTE',
  // #4.2 422 MONTO_FUERA_DE_RANGO
  MONTO_FUERA_DE_RANGO: 'MONTO_FUERA_DE_RANGO',
  // #4.2 422 TOPE_DIARIO_EXCEDIDO
  TOPE_DIARIO_EXCEDIDO: 'TOPE_DIARIO_EXCEDIDO',
  // #4.2 422 SALDO_INSUFICIENTE
  SALDO_INSUFICIENTE: 'SALDO_INSUFICIENTE',
  // #2 doble débito 30-nov
  CLAVE_IDEMPOTENCIA_REUTILIZADA: 'CLAVE_IDEMPOTENCIA_REUTILIZADA',
  // #4.1 l.30 no reintentar POST
  ERROR_RED: 'ERROR_RED',
} as const;

export type CodigoError = (typeof CODIGOS)[keyof typeof CODIGOS];

// #5.2 mensajes iguales al servidor
export const MENSAJES_ERROR: Record<string, string> = {
  // #4.2 400 VALIDACION
  [CODIGOS.VALIDACION]: 'La solicitud no tiene los datos válidos para procesar la transferencia.',
  // #4.2 404 CUENTA_NO_ENCONTRADA
  [CODIGOS.CUENTA_NO_ENCONTRADA]: 'La cuenta no existe o no pertenece al cliente.',
  // #4.2 422 MISMA_CUENTA
  [CODIGOS.MISMA_CUENTA]: 'La cuenta origen y la cuenta destino no pueden ser la misma.',
  // #4.2 422 CUENTA_DESTINO_INEXISTENTE
  [CODIGOS.CUENTA_DESTINO_INEXISTENTE]: 'La cuenta destino no existe en el banco.',
  // #4.2 422 MONTO_FUERA_DE_RANGO
  [CODIGOS.MONTO_FUERA_DE_RANGO]: 'El monto debe estar entre 1.000 y 3.000.000 de pesos.',
  // #4.2 422 TOPE_DIARIO_EXCEDIDO
  [CODIGOS.TOPE_DIARIO_EXCEDIDO]: 'La transferencia supera el tope diario de 5.000.000 de pesos de la cuenta.',
  // #4.2 422 SALDO_INSUFICIENTE
  [CODIGOS.SALDO_INSUFICIENTE]: 'El saldo disponible no cubre el monto más el GMF de la transferencia.',
  // #2 doble débito 30-nov
  [CODIGOS.CLAVE_IDEMPOTENCIA_REUTILIZADA]: 'La clave de idempotencia ya se usó para otra transferencia.',
  // #4.1 l.30 no reintentar POST
  [CODIGOS.ERROR_RED]: 'No pudimos conectar con el servicio de transferencias. Intenta de nuevo.',
};

// #5.2 mensajes iguales al servidor
export const MENSAJES_CAMPO = {
  // #4.2 400 VALIDACION
  DESTINO_REQUERIDO: 'El campo numeroCuentaDestino es obligatorio.',
  // #4.2 400 VALIDACION 10 dígitos
  DESTINO_FORMATO: 'El número de cuenta destino debe tener 10 dígitos.',
  // #4.2 422 MISMA_CUENTA
  DESTINO_IGUAL_ORIGEN: 'La cuenta origen y la cuenta destino no pueden ser la misma.',
  // #4.2 400 VALIDACION monto entero
  MONTO_REQUERIDO: 'El campo monto es obligatorio.',
  // #4.2 400 VALIDACION monto entero
  MONTO_ENTERO: 'El monto debe ser un número entero de pesos.',
  // #4.2 422 MONTO_FUERA_DE_RANGO
  MONTO_RANGO: 'El monto debe estar entre 1.000 y 3.000.000 de pesos.',
  // #4.2 422 TOPE_DIARIO_EXCEDIDO
  MONTO_CUPO: 'La transferencia supera el tope diario de 5.000.000 de pesos de la cuenta.',
  // #4.2 422 SALDO_INSUFICIENTE
  MONTO_SALDO: 'El saldo disponible no cubre el monto más el GMF de la transferencia.',
  // #4.2 400 VALIDACION descripción 40
  DESCRIPCION_LARGA: 'La descripción admite máximo 40 caracteres.',
} as const;

// #5.2 paso de confirmación
// #5.2 pantalla saldo cupo historial
export const TEXTOS = {
  APP_TITULO: 'Banco Cordillera · Transferencias',
  PANTALLA_TITULO: 'Transferencias',
  CUENTA_ORIGEN: 'Cuenta origen',
  SALDO_DISPONIBLE: 'Saldo disponible',
  CUPO_DIARIO: 'Cupo diario disponible',
  EXENTA_GMF: 'Cuenta exenta de GMF',
  NUMERO_ENMASCARADO: 'Número de cuenta',
  HISTORIAL_TITULO: 'Historial de transferencias',
  HISTORIAL_VACIO: 'Todavía no hay transferencias en esta cuenta.',
  HISTORIAL_ERROR: 'No pudimos cargar el historial de transferencias.',
  REINTENTAR: 'Reintentar',
  // #5.2 paginado de 20
  PAGINA: 'Página',
  DE: 'de',
  ANTERIOR: 'Anterior',
  SIGUIENTE: 'Siguiente',
  FORMULARIO_TITULO: 'Nueva transferencia',
  DESTINO: 'Cuenta destino',
  DESTINO_AYUDA: '10 dígitos, sin guiones.',
  MONTO: 'Monto',
  DESCRIPCION: 'Descripción',
  DESCRIPCION_AYUDA: 'Opcional, hasta 40 caracteres.',
  CONFIRMAR: 'Confirmar',
  VOLVER: 'Volver',
  ENVIANDO: 'Enviando…',
  CONFIRMACION_TITULO: 'Revisa la transferencia antes de confirmar',
  RESUMEN_DESTINO: 'Cuenta destino',
  RESUMEN_MONTO: 'Monto',
  RESUMEN_GMF: 'GMF (4 por mil)',
  RESUMEN_DEBITO: 'Débito total',
  RESUMEN_EXENTA: 'Sin GMF (cuenta exenta)',
  COMPROBANTE_TITULO: 'Transferencia realizada',
  COMPROBANTE_ID: 'Código de la transferencia',
  COMPROBANTE_FECHA: 'Fecha y hora',
  BORRADOR_AVISO: 'Por seguridad, vuelve a escribir la cuenta destino. Se conservaron el monto y la descripción.',
  SIN_RESULTADOS: 'Sin resultados',
  TOTAL: 'Total',
} as const;

// #4.2 cuerpo codigo mensaje
export function mensajeDeError(codigo: string | null | undefined): string {
  if (!codigo) {
    return MENSAJES_ERROR[CODIGOS.ERROR_RED];
  }
  return MENSAJES_ERROR[codigo] ?? MENSAJES_ERROR[CODIGOS.VALIDACION];
}
