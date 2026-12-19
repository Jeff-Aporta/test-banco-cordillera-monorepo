import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { CLAVE_IDEMPOTENCIA } from '../idempotencia';
import { TransferenciasApi } from './transferencias-api';

// #7 un solo comando de pruebas
// #5.1 prueba por regla
describe('TransferenciasApi', () => {
  let api: TransferenciasApi;
  let controlador: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(TransferenciasApi);
    controlador = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    controlador.verify();
  });

  // #2 doble débito 30-nov
  // #4.2 POST transferencias
  it('envía el POST con la clave de idempotencia del intento', () => {
    api
      .crear(
        {
          idCuentaOrigen: '7f1c2a90-0001-4a10-9d00-000000000001',
          numeroCuentaDestino: '4001239921',
          monto: 850000,
          descripcion: 'Arriendo diciembre',
        },
        'clave-1',
      )
      .subscribe();

    const peticion = controlador.expectOne('/api/v1/transferencias');
    expect(peticion.request.method).toBe('POST');
    expect(peticion.request.body.monto).toBe(850000);
    expect(peticion.request.context.get(CLAVE_IDEMPOTENCIA)).toBe('clave-1');
    peticion.flush({});
  });

  // #4.2 orden reciente tamano máx 50
  // #4.2 GET historial
  it('pide el historial con pagina y tamaño', () => {
    api.listar('7f1c2a90-0001-4a10-9d00-000000000001', 1, 20).subscribe();

    const peticion = controlador.expectOne((req) => req.url === '/api/v1/cuentas/7f1c2a90-0001-4a10-9d00-000000000001/transferencias');
    expect(peticion.request.params.get('pagina')).toBe('1');
    expect(peticion.request.params.get('tamano')).toBe('20');
    peticion.flush({});
  });
});
