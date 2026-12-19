import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';
import { MENSAJES_CAMPO } from './mensajes';

// #4.2 400 VALIDACION
// #5.2 mensajes iguales al servidor
export const PATRON_NUMERO_CUENTA = /^\d{10}$/;

// #5.2 mensajes iguales al servidor
export function validadorNumeroCuentaDestino(): ValidatorFn {
  return (control: AbstractControl): ValidationErrors | null => {
    const valor = (control.value ?? '').toString().trim();
    if (valor.length === 0) {
      return null;
    }
    return PATRON_NUMERO_CUENTA.test(valor) ? null : { destinoFormato: MENSAJES_CAMPO.DESTINO_FORMATO };
  };
}

// #4.2 422 MISMA_CUENTA
export function validadorCuentaDistinta(numeroOrigen: string): ValidatorFn {
  return (control: AbstractControl): ValidationErrors | null => {
    const valor = (control.value ?? '').toString().trim();
    if (valor.length === 0 || valor !== numeroOrigen) {
      return null;
    }
    return { destinoIgualOrigen: MENSAJES_CAMPO.DESTINO_IGUAL_ORIGEN };
  };
}

// #4.1 máximo 3.000.000
// #4.1 mínimo 1.000
export function validadorMonto(montoMinimo: number, montoMaximo: number): ValidatorFn {
  return (control: AbstractControl): ValidationErrors | null => {
    const valor = control.value;
    if (valor === null || valor === undefined || valor === '') {
      return null;
    }
    const monto = typeof valor === 'number' ? valor : Number(valor);
    // #4.2 montos enteros COP
    if (!Number.isFinite(monto) || !Number.isInteger(monto)) {
      return { montoEntero: MENSAJES_CAMPO.MONTO_ENTERO };
    }
    if (monto < montoMinimo || monto > montoMaximo) {
      return { montoRango: MENSAJES_CAMPO.MONTO_RANGO };
    }
    return null;
  };
}

// #4.1 descripción 40 caracteres
export function validadorDescripcion(maximo: number): ValidatorFn {
  return (control: AbstractControl): ValidationErrors | null => {
    const valor = (control.value ?? '').toString();
    if (valor.length > maximo) {
      return { descripcionLarga: MENSAJES_CAMPO.DESCRIPCION_LARGA };
    }
    return null;
  };
}

// #5.2 mensajes iguales al servidor
export function mensajeDeErrorControl(control: AbstractControl | null): string | null {
  if (!control || !control.errors) {
    return null;
  }
  const clave = Object.keys(control.errors)[0];
  const valor = control.errors[clave];
  return typeof valor === 'string' ? valor : null;
}
