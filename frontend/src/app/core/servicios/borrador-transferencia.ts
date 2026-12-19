import { Injectable } from '@angular/core';
import { entorno } from '../entorno';

// #5.2 conserva lo escrito al recargar
// #2 abandono por recarga
export interface BorradorTransferencia {
  // #4.2 idCuentaOrigen
  idCuentaOrigen: string;
  // #4.2 monto
  monto: number | null;
  // #4.2 descripcion
  descripcion: string;
  // #5.2 paso de confirmación
  paso: 'datos' | 'confirmacion';
}

// #6 sin localStorage ni cookies
export const CAMPOS_BORRADOR: ReadonlyArray<keyof BorradorTransferencia> = ['idCuentaOrigen', 'monto', 'descripcion', 'paso'];

// #2 abandono por recarga
@Injectable({ providedIn: 'root' })
export class BorradorTransferenciaService {
  // #5.2 conserva lo escrito al recargar
  guardar(borrador: Partial<BorradorTransferencia>): void {
    const limpio: Record<string, unknown> = {};
    for (const campo of CAMPOS_BORRADOR) {
      const valor = (borrador as Record<string, unknown>)[campo];
      if (valor !== undefined) {
        limpio[campo] = valor;
      }
    }
    try {
      sessionStorage.setItem(entorno.claveBorrador, JSON.stringify(limpio));
    } catch {}
  }

  // #5.2 conserva lo escrito al recargar
  leer(): BorradorTransferencia | null {
    try {
      const crudo = sessionStorage.getItem(entorno.claveBorrador);
      if (!crudo) {
        return null;
      }
      const dato = JSON.parse(crudo) as Record<string, unknown>;
      const limpio: Record<string, unknown> = {};
      for (const campo of CAMPOS_BORRADOR) {
        if (dato[campo] !== undefined) {
          limpio[campo] = dato[campo];
        }
      }
      return limpio as unknown as BorradorTransferencia;
    } catch {
      return null;
    }
  }

  // #5.2 conserva lo escrito al recargar
  limpiar(): void {
    try {
      sessionStorage.removeItem(entorno.claveBorrador);
    } catch {}
  }
}
