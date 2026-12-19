// #7 un solo comando de pruebas
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { CLAVE_IDEMPOTENCIA } from '../../core/idempotencia';
import { MENSAJES_CAMPO, MENSAJES_ERROR, TEXTOS } from '../../core/mensajes';
import { RespuestaTransferencia } from '../../core/modelos/contrato';
import { NuevaTransferenciaComponent } from './nueva-transferencia';

// #4.2 sesión CLI-1001
const CUENTA_ORIGEN = '7f1c2a90-0001-4a10-9d00-000000000001';
// #4.1 exenta No
const NUMERO_ORIGEN = '4001237788';
// #4.1 exenta No
const NUMERO_DESTINO = '4005550143';

// #4.2 respuesta 201
const RESPUESTA: RespuestaTransferencia = {
  id: 'c0a8e1f2-0000-4000-8000-000000000001',
  estado: 'EXITOSA',
  monto: 850000,
  gmf: 3400,
  debitoTotal: 853400,
  saldoDisponible: 1646600,
  cuentaDestino: 'XXXXXX0143',
  fechaHora: '2026-12-01T10:04:05-05:00',
};

// #5.1 prueba por regla
describe('NuevaTransferenciaComponent', () => {
  let fixture: ComponentFixture<NuevaTransferenciaComponent>;
  let componente: NuevaTransferenciaComponent;
  let controlador: HttpTestingController;

  // #6 sin localStorage ni cookies
  beforeEach(async () => {
    sessionStorage.clear();
    localStorage.clear();
    document.cookie = '';
    await TestBed.configureTestingModule({
      imports: [NuevaTransferenciaComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    controlador = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(NuevaTransferenciaComponent);
    componente = fixture.componentInstance;
    fixture.componentRef.setInput('idCuentaOrigen', CUENTA_ORIGEN);
    fixture.componentRef.setInput('numeroCuentaOrigen', NUMERO_ORIGEN);
    fixture.componentRef.setInput('exentaGmf', false);
    fixture.componentRef.setInput('saldoDisponible', 2500000);
    fixture.componentRef.setInput('cupoDiarioDisponible', 5000000);
    fixture.detectChanges();
  });

  afterEach(() => {
    sessionStorage.clear();
  });

  // #5.2 mensajes iguales al servidor
  function escribir(idCampo: string, valor: string): void {
    const campo = fixture.nativeElement.querySelector(`#${idCampo}`) as HTMLInputElement;
    campo.value = valor;
    campo.dispatchEvent(new Event('input'));
    fixture.detectChanges();
  }

  // #5.2 paso de confirmación
  function continuar(): void {
    const boton = Array.from(fixture.nativeElement.querySelectorAll('button') as NodeListOf<HTMLButtonElement>).find((boton) => boton.textContent?.includes('Continuar'));
    boton?.click();
    fixture.detectChanges();
  }

  // #4.2 POST transferencias
  function confirmar(): void {
    const boton = Array.from(fixture.nativeElement.querySelectorAll('button') as NodeListOf<HTMLButtonElement>).find((boton) => boton.textContent?.includes('Confirmar'));
    boton?.click();
    fixture.detectChanges();
  }

  // #5.2 paso de confirmación
  it('llena el formulario completo, revisa la confirmación y envía la transferencia', () => {
    escribir('destino', NUMERO_DESTINO);
    escribir('monto', '850000');
    escribir('descripcion', 'Arriendo diciembre');

    continuar();

    const texto = fixture.nativeElement.textContent as string;
    expect(texto).toContain('XXXXXX0143');
    expect(texto).toContain('850.000');
    expect(texto).toContain('3.400');
    expect(texto).toContain('853.400');

    confirmar();

    const peticion = controlador.expectOne('/api/v1/transferencias');
    expect(peticion.request.method).toBe('POST');
    expect(peticion.request.body).toEqual({
      idCuentaOrigen: CUENTA_ORIGEN,
      numeroCuentaDestino: NUMERO_DESTINO,
      monto: 850000,
      descripcion: 'Arriendo diciembre',
    });
    expect(peticion.request.context.get(CLAVE_IDEMPOTENCIA)).toMatch(/^[0-9a-f-]{36}$/);

    peticion.flush(RESPUESTA, { status: 201, statusText: 'Created' });
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain(TEXTOS.COMPROBANTE_TITULO);
  });

  // #4.2 400 VALIDACION
  it('no deja confirmar cuando la cuenta destino no tiene 10 dígitos', () => {
    escribir('destino', '400555');
    continuar();

    expect(componente.paso()).toBe('datos');
    expect(fixture.nativeElement.textContent).toContain(MENSAJES_CAMPO.DESTINO_FORMATO);
    controlador.expectNone('/api/v1/transferencias');
  });

  // #4.2 422 MONTO_FUERA_DE_RANGO
  it('no deja confirmar cuando el monto supera el rango permitido', () => {
    escribir('destino', NUMERO_DESTINO);
    escribir('monto', '9000000');
    continuar();

    expect(componente.paso()).toBe('datos');
    expect(fixture.nativeElement.textContent).toContain(MENSAJES_CAMPO.MONTO_RANGO);
  });

  // #4.2 422 TOPE_DIARIO_EXCEDIDO
  it('no deja confirmar cuando el monto supera el cupo diario disponible', () => {
    fixture.componentRef.setInput('cupoDiarioDisponible', 400000);
    fixture.detectChanges();
    escribir('destino', NUMERO_DESTINO);
    escribir('monto', '900000');
    continuar();

    expect(componente.paso()).toBe('datos');
    expect(fixture.nativeElement.textContent).toContain(MENSAJES_CAMPO.MONTO_CUPO);
  });

  // #4.2 422 SALDO_INSUFICIENTE
  it('muestra el mensaje del servidor sin reintentar el POST', () => {
    escribir('destino', NUMERO_DESTINO);
    escribir('monto', '850000');
    continuar();
    confirmar();

    const peticion = controlador.expectOne('/api/v1/transferencias');
    peticion.flush({ codigo: 'SALDO_INSUFICIENTE', mensaje: 'saldo insuficiente' }, { status: 422, statusText: 'Unprocessable Entity' });
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain(MENSAJES_ERROR['SALDO_INSUFICIENTE']);
    controlador.expectNone('/api/v1/transferencias');
  });

  // #2 doble débito 30-nov
  it('reutiliza la misma clave de idempotencia cuando el usuario reintenta el envío', () => {
    escribir('destino', NUMERO_DESTINO);
    escribir('monto', '850000');
    continuar();
    confirmar();

    const primera = controlador.expectOne('/api/v1/transferencias');
    primera.flush({ codigo: 'VALIDACION', mensaje: 'error' }, { status: 400, statusText: 'Bad Request' });
    fixture.detectChanges();

    confirmar();
    const segunda = controlador.expectOne('/api/v1/transferencias');
    expect(segunda.request.context.get(CLAVE_IDEMPOTENCIA)).toBe(primera.request.context.get(CLAVE_IDEMPOTENCIA));
  });

  // #5.2 conserva lo escrito al recargar
  it('conserva monto y descripción al recargar y no guarda el número de cuenta destino', () => {
    escribir('destino', NUMERO_DESTINO);
    escribir('monto', '850000');
    escribir('descripcion', 'Arriendo diciembre');

    fixture.destroy();
    fixture = TestBed.createComponent(NuevaTransferenciaComponent);
    componente = fixture.componentInstance;
    fixture.componentRef.setInput('idCuentaOrigen', CUENTA_ORIGEN);
    fixture.componentRef.setInput('numeroCuentaOrigen', NUMERO_ORIGEN);
    fixture.detectChanges();

    expect(componente.formulario.controls.monto.value).toBe(850000);
    expect(componente.formulario.controls.descripcion.value).toBe('Arriendo diciembre');
    expect(componente.formulario.controls.destino.value).toBe('');
    expect(fixture.nativeElement.textContent).toContain(TEXTOS.BORRADOR_AVISO);

    for (const almacen of [sessionStorage, localStorage]) {
      for (let indice = 0; indice < almacen.length; indice++) {
        const clave = almacen.key(indice);
        expect(almacen.getItem(clave ?? '') ?? '').not.toContain(NUMERO_DESTINO);
      }
    }
    expect(document.cookie).not.toContain(NUMERO_DESTINO);
    expect(window.location.href).not.toContain(NUMERO_DESTINO);
  });

  // #6 sin localStorage ni cookies
  it('limpia el borrador cuando la transferencia se confirma', () => {
    escribir('destino', NUMERO_DESTINO);
    escribir('monto', '850000');
    escribir('descripcion', 'Arriendo diciembre');
    expect(sessionStorage.length).toBeGreaterThan(0);

    continuar();
    confirmar();
    controlador.expectOne('/api/v1/transferencias').flush(RESPUESTA, {
      status: 201,
      statusText: 'Created',
    });
    fixture.detectChanges();

    expect(sessionStorage.length).toBe(0);
  });

  // #2 abandono por recarga
  it('advierte antes de salir de la página con cambios sin enviar', () => {
    escribir('monto', '850000');
    let aviso = false;
    componente.antesDeSalir({
      preventDefault: () => {
        aviso = true;
      },
      returnValue: '',
    } as unknown as BeforeUnloadEvent);

    expect(aviso).toBe(true);
  });

  // #6 sin localStorage ni cookies
  it('no advierte antes de salir cuando ya no hay cambios pendientes', () => {
    let aviso = false;
    componente.antesDeSalir({
      preventDefault: () => {
        aviso = true;
      },
      returnValue: '',
    } as unknown as BeforeUnloadEvent);

    expect(aviso).toBe(false);
  });
});
