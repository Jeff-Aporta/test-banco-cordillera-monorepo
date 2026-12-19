// #7 un solo comando de pruebas
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { TEXTOS } from '../../core/mensajes';
import { HistorialTransferencias } from '../../core/modelos/contrato';
import { TransferenciasComponent } from './transferencias';

// #4.2 sesión CLI-1001
const CUENTA = '7f1c2a90-0001-4a10-9d00-000000000001';

// #4.1 60 históricas
function historial(overrides: Partial<HistorialTransferencias> = {}): HistorialTransferencias {
  return {
    cuenta: {
      id: CUENTA,
      numero: 'XXXXXX7788',
      saldoDisponible: 2500000,
      exentaGmf: false,
      cupoDiarioDisponible: 5000000,
    },
    transferencias: [
      {
        id: 'trf-1',
        fechaHora: '2026-11-28T09:15:00-05:00',
        cuentaDestino: 'XXXXXX0143',
        monto: 120000,
        gmf: 480,
        debitoTotal: 120480,
        estado: 'EXITOSA',
        descripcion: 'Mercado',
      },
    ],
    pagina: 0,
    tamano: 20,
    totalElementos: 60,
    ...overrides,
  };
}

// #5.1 prueba por regla
describe('TransferenciasComponent', () => {
  let fixture: ComponentFixture<TransferenciasComponent>;
  let componente: TransferenciasComponent;
  let controlador: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [TransferenciasComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    controlador = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(TransferenciasComponent);
    componente = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => {
    controlador.verify();
  });

  // #4.2 GET historial
  function peticionHistorial() {
    return controlador.expectOne((req) => req.url === `/api/v1/cuentas/${CUENTA}/transferencias` && req.method === 'GET');
  }

  // #4.3 enmascarado 4 dígitos
  it('muestra saldo, cupo e historial de la cuenta', () => {
    peticionHistorial().flush(historial());
    fixture.detectChanges();

    const texto = fixture.nativeElement.textContent as string;
    expect(texto).toContain('XXXXXX7788');
    expect(texto).toContain('2.500.000');
    expect(texto).toContain('5.000.000');
    expect(texto).toContain('Mercado');
    expect(texto).toContain(`${TEXTOS.PAGINA} 1 ${TEXTOS.DE} 3`);
  });

  // #5.2 carga vacío error
  it('muestra el estado vacío cuando la cuenta no tiene transferencias', () => {
    peticionHistorial().flush(historial({ transferencias: [], totalElementos: 0 }));
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain(TEXTOS.HISTORIAL_VACIO);
  });

  // #4.2 gateway 10 s 504
  it('muestra el estado de error y permite reintentar', () => {
    peticionHistorial().flush({ codigo: 'CUENTA_NO_ENCONTRADA', mensaje: 'error' }, { status: 404, statusText: 'Not Found' });
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain(TEXTOS.HISTORIAL_ERROR);

    const boton = Array.from(fixture.nativeElement.querySelectorAll('button') as NodeListOf<HTMLButtonElement>).find((elemento) => elemento.textContent?.includes(TEXTOS.REINTENTAR));
    boton?.click();
    fixture.detectChanges();

    peticionHistorial().flush(historial());
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Mercado');
  });

  // #4.2 orden reciente tamano máx 50
  it('pagina el historial de 20 en 20', () => {
    peticionHistorial().flush(historial());
    fixture.detectChanges();

    const siguiente = Array.from(fixture.nativeElement.querySelectorAll('button') as NodeListOf<HTMLButtonElement>).find((elemento) => elemento.textContent?.includes(TEXTOS.SIGUIENTE));
    siguiente?.click();
    fixture.detectChanges();

    const peticion = peticionHistorial();
    expect(peticion.request.params.get('pagina')).toBe('1');
    expect(peticion.request.params.get('tamano')).toBe('20');
    peticion.flush(historial({ pagina: 1 }));
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain(`${TEXTOS.PAGINA} 2 ${TEXTOS.DE} 3`);
  });

  // #5.1 reglas de aprobación
  it('cambia de cuenta y vuelve a la primera página', () => {
    peticionHistorial().flush(historial());
    fixture.detectChanges();

    componente.cambiarCuenta('7f1c2a90-0002-4a10-9d00-000000000002');
    fixture.detectChanges();

    const peticion = controlador.expectOne((req) => req.url === '/api/v1/cuentas/7f1c2a90-0002-4a10-9d00-000000000002/transferencias');
    expect(peticion.request.params.get('pagina')).toBe('0');
    peticion.flush(historial());
    fixture.detectChanges();
  });

  // #5.2 actualiza saldo cupo historial
  it('refresca saldo, cupo e historial tras una transferencia confirmada', () => {
    peticionHistorial().flush(historial());
    fixture.detectChanges();

    componente.alTransferir({
      id: 'trf-2',
      estado: 'EXITOSA',
      monto: 1000,
      gmf: 4,
      debitoTotal: 1004,
      saldoDisponible: 2498996,
      cuentaDestino: 'XXXXXX0143',
      fechaHora: '2026-12-01T10:04:05-05:00',
    });
    fixture.detectChanges();

    peticionHistorial().flush(historial());
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Mercado');
  });
});
