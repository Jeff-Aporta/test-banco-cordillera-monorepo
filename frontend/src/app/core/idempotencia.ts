import { HttpContextToken } from '@angular/common/http';

// #2 doble débito 30-nov
// #4.1 l.30 no reintentar POST
export const CLAVE_IDEMPOTENCIA = new HttpContextToken<string>(() => '');

// #4.3 conciliación repetidas
export function generarUuid(): string {
  const cripto = globalThis.crypto;
  if (cripto && typeof cripto.randomUUID === 'function') {
    return cripto.randomUUID();
  }
  const bytes = new Uint8Array(16);
  if (cripto && typeof cripto.getRandomValues === 'function') {
    cripto.getRandomValues(bytes);
  } else {
    for (let indice = 0; indice < bytes.length; indice++) {
      bytes[indice] = Math.floor(Math.random() * 256);
    }
  }
  bytes[6] = (bytes[6] & 0x0f) | 0x40;
  bytes[8] = (bytes[8] & 0x3f) | 0x80;
  const hex = Array.from(bytes, (byte) => byte.toString(16).padStart(2, '0')).join('');
  return `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`;
}
