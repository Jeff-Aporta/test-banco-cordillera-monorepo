// #4.2 montos enteros COP
const formatoPesos = new Intl.NumberFormat('es-CO', {
  style: 'currency',
  currency: 'COP',
  minimumFractionDigits: 0,
  maximumFractionDigits: 0,
});

// #5.2 pantalla saldo cupo historial
export function formatearPesos(monto: number): string {
  return formatoPesos.format(monto);
}

// #4.3 enmascarado 4 dígitos
export function enmascararNumero(numero: string): string {
  const limpio = numero.replace(/\s+/g, '');
  if (limpio.length <= 4) {
    return 'XXXXXX' + limpio;
  }
  return 'XXXXXX' + limpio.slice(-4);
}

// #6 UTC clientes UTC-5
export function formatearFechaHora(fechaIso: string): string {
  const fecha = new Date(fechaIso);
  if (Number.isNaN(fecha.getTime())) {
    return fechaIso;
  }
  return new Intl.DateTimeFormat('es-CO', {
    dateStyle: 'medium',
    timeStyle: 'short',
    timeZone: 'America/Bogota',
  }).format(fecha);
}
