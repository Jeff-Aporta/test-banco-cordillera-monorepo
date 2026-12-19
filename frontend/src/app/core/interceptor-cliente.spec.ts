import { HttpClient, HttpContext, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { interceptorCliente } from './interceptor-cliente';
import { CLAVE_IDEMPOTENCIA } from './idempotencia';

// #7 un solo comando de pruebas
// #5.1 prueba por regla
describe('Interceptor del canal', () => {
  let http: HttpClient;
  let controlador: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(withInterceptors([interceptorCliente])), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpClient);
    controlador = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    controlador.verify();
  });

  // #4.2 X-Cliente-Id sin tokens
  it('añade X-Cliente-Id a las peticiones', () => {
    http.get('/api/v1/cuentas/7f1c2a90-0001-4a10-9d00-000000000001/transferencias').subscribe();

    const peticion = controlador.expectOne('/api/v1/cuentas/7f1c2a90-0001-4a10-9d00-000000000001/transferencias');
    expect(peticion.request.headers.get('X-Cliente-Id')).toBe('CLI-1001');
    peticion.flush({});
  });

  // #2 doble débito 30-nov
  it('propaga la clave de idempotencia del intento en curso', () => {
    const contexto = new HttpContext().set(CLAVE_IDEMPOTENCIA, 'clave-de-prueba');
    http.post('/api/v1/transferencias', { monto: 1000 }, { context: contexto }).subscribe();

    const peticion = controlador.expectOne('/api/v1/transferencias');
    expect(peticion.request.headers.get('Idempotency-Key')).toBe('clave-de-prueba');
    peticion.flush({});
  });

  // #4.3 conciliación repetidas
  it('genera una clave de idempotencia cuando el envío no la trae', () => {
    http.post('/api/v1/transferencias', { monto: 1000 }).subscribe();

    const peticion = controlador.expectOne('/api/v1/transferencias');
    const clave = peticion.request.headers.get('Idempotency-Key');
    expect(clave).toBeTruthy();
    expect(clave).toMatch(/^[0-9a-f-]{36}$/);
    peticion.flush({});
  });

  // #2 doble débito 30-nov
  // #4.1 l.30 no reintentar POST
  it('no reintenta un POST fallido', () => {
    let errores = 0;
    http.post('/api/v1/transferencias', { monto: 1000 }).subscribe({
      error: () => {
        errores += 1;
      },
    });

    const peticion = controlador.expectOne('/api/v1/transferencias');
    peticion.flush({ codigo: 'VALIDACION', mensaje: 'error' }, { status: 504, statusText: 'Gateway Timeout' });

    expect(errores).toBe(1);
    controlador.expectNone('/api/v1/transferencias');
  });
});
