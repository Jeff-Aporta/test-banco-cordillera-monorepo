import { CuentaPropia } from './modelos/contrato';

// #5.2 validación coherente WCAG datos sensibles
export const entorno = {
  // #4.2 sesión CLI-1001
  clienteId: 'CLI-1001',
  // #4.2 POST transferencias
  apiBase: '/api/v1',
  // #4.1 cuentas iniciales
  cuentas: [
    {
      // #4.1 idCuenta
      id: '7f1c2a90-0001-4a10-9d00-000000000001',
      // #4.1 número cuenta
      numero: '4001237788',
      // #4.1 exenta No
      exentaGmf: false,
    },
    {
      // #4.1 idCuenta
      id: '7f1c2a90-0002-4a10-9d00-000000000002',
      // #4.1 número cuenta
      numero: '4001239921',
      // #4.1 exenta Sí
      exentaGmf: true,
    },
  ] as CuentaPropia[],
  // #4.1 mínimo 1.000
  montoMinimo: 1000,
  // #4.1 máximo 3.000.000
  montoMaximo: 3000000,
  // #4.1 descripción 40 caracteres
  descripcionMaxima: 40,
  // #5.2 paginado de 20
  tamanoPagina: 20,
  // #6 datos protegidos
  claveBorrador: 'cordillera.transferencias.borrador',
} as const;

// #4.2 404 CUENTA_NO_ENCONTRADA
export function cuentaPorId(id: string): CuentaPropia | undefined {
  return entorno.cuentas.find((cuenta) => cuenta.id === id);
}
