// #4.3 GMF 4 por mil
export const POR_MIL_GMF = 4;

// #4.3 redondeo mitades suben
export function redondearMitadArriba(valor: number): number {
  return Math.floor(valor + 0.5);
}

// #4.3 GMF sobre el monto
export function calcularGmf(monto: number, exentaGmf: boolean): number {
  // #4.3 cuenta exenta GMF
  if (exentaGmf) {
    return 0;
  }
  if (!Number.isFinite(monto) || monto < 0) {
    return 0;
  }
  return Math.floor((monto * POR_MIL_GMF + 500) / 1000);
}

// #4.3 débito total
export function calcularDebitoTotal(monto: number, exentaGmf: boolean): number {
  return monto + calcularGmf(monto, exentaGmf);
}
