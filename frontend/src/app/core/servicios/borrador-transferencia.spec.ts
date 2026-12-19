import { TestBed } from '@angular/core/testing';
import { entorno } from '../entorno';
import { BorradorTransferenciaService } from './borrador-transferencia';

// #7 un solo comando de pruebas
// #5.1 prueba por regla
describe('Borrador de la transferencia', () => {
  let servicio: BorradorTransferenciaService;

  beforeEach(() => {
    sessionStorage.clear();
    localStorage.clear();
    TestBed.configureTestingModule({});
    servicio = TestBed.inject(BorradorTransferenciaService);
  });

  afterEach(() => {
    sessionStorage.clear();
  });

  // #6 sin localStorage ni cookies
  it('guarda solo los campos de la lista blanca', () => {
    servicio.guardar({
      idCuentaOrigen: '7f1c2a90-0001-4a10-9d00-000000000001',
      monto: 850000,
      descripcion: 'Arriendo diciembre',
      paso: 'datos',
    });

    const guardado = sessionStorage.getItem(entorno.claveBorrador) ?? '';
    const datos = JSON.parse(guardado);
    expect(Object.keys(datos).sort()).toEqual(['descripcion', 'idCuentaOrigen', 'monto', 'paso']);
    expect(datos.monto).toBe(850000);
  });

  // #6 datos protegidos
  it('descarta cualquier campo ajeno a la lista blanca, incluido el destino', () => {
    servicio.guardar({
      idCuentaOrigen: '7f1c2a90-0001-4a10-9d00-000000000001',
      monto: 850000,
      descripcion: 'Arriendo diciembre',
      paso: 'datos',
      numeroCuentaDestino: '4005550143',
      titular: 'Ana Restrepo',
    } as never);

    const guardado = sessionStorage.getItem(entorno.claveBorrador) ?? '';
    expect(guardado).not.toContain('4005550143');
    expect(guardado).not.toContain('Ana Restrepo');
    expect(guardado).not.toContain('numeroCuentaDestino');
    expect(guardado).not.toContain('titular');
  });

  // #5.2 conserva lo escrito al recargar
  it('lee el borrador guardado y devuelve null si no hay', () => {
    expect(servicio.leer()).toBeNull();
    servicio.guardar({ monto: 1000, descripcion: 'prueba' });
    expect(servicio.leer()?.monto).toBe(1000);
  });

  // #2 abandono por recarga
  it('limpia el borrador', () => {
    servicio.guardar({ monto: 1000 });
    servicio.limpiar();
    expect(sessionStorage.getItem(entorno.claveBorrador)).toBeNull();
  });
});
