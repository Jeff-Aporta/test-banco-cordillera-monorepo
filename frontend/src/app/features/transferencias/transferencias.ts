// #5.2 pantalla saldo cupo historial
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { entorno } from '../../core/entorno';
import { enmascararNumero, formatearFechaHora, formatearPesos } from '../../core/formato';
import { TEXTOS } from '../../core/mensajes';
import { HistorialTransferencias, RespuestaTransferencia } from '../../core/modelos/contrato';
import { TransferenciasApi } from '../../core/servicios/transferencias-api';
import { NuevaTransferenciaComponent } from './nueva-transferencia';

// #5.2 validación coherente WCAG datos sensibles
@Component({
  selector: 'app-transferencias',
  imports: [NuevaTransferenciaComponent],
  templateUrl: './transferencias.html',
  styleUrl: './transferencias.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TransferenciasComponent {
  // #4.2 X-Cliente-Id sin tokens
  private readonly api = inject(TransferenciasApi);

  readonly textos = TEXTOS;
  readonly formatearPesos = formatearPesos;
  readonly formatearFechaHora = formatearFechaHora;
  readonly enmascararNumero = enmascararNumero;

  // #4.1 cuentas iniciales
  readonly cuentas = entorno.cuentas;
  // #4.2 sesión CLI-1001
  readonly idCuentaSeleccionada = signal<string>(entorno.cuentas[0].id);
  // #4.2 orden reciente tamano máx 50
  readonly pagina = signal<number>(0);
  // #4.1 60 históricas
  readonly historial = signal<HistorialTransferencias | null>(null);
  // #5.2 carga vacío error
  readonly cargando = signal<boolean>(false);
  // #4.2 404 CUENTA_NO_ENCONTRADA
  readonly error = signal<string | null>(null);

  // #4.1 exenta No
  readonly cuentaActual = computed(() => entorno.cuentas.find((cuenta) => cuenta.id === this.idCuentaSeleccionada()) ?? entorno.cuentas[0]);

  // #4.3 enmascarado 4 dígitos
  readonly numeroEnmascarado = computed(() => {
    const delServidor = this.historial()?.cuenta?.numero;
    if (delServidor) {
      return delServidor;
    }
    return enmascararNumero(this.cuentaActual().numero);
  });

  // #4.3 saldo disponible
  readonly saldoDisponible = computed(() => this.historial()?.cuenta?.saldoDisponible ?? null);

  // #4.3 cupo diario
  readonly cupoDiarioDisponible = computed(() => this.historial()?.cuenta?.cupoDiarioDisponible ?? null);

  // #4.3 cuenta exenta GMF
  readonly exentaGmf = computed(() => this.historial()?.cuenta?.exentaGmf ?? this.cuentaActual().exentaGmf);

  // #4.1 paginación
  readonly totalPaginas = computed(() => {
    const total = this.historial()?.totalElementos ?? 0;
    const tamano = this.historial()?.tamano ?? entorno.tamanoPagina;
    return Math.max(1, Math.ceil(total / tamano));
  });

  // #5.2 historial 20 en 20 con estados
  readonly paginaVisible = computed(() => this.pagina() + 1);

  // #5.2 historial 20 en 20 con estados
  readonly hayTransferencias = computed(() => (this.historial()?.transferencias?.length ?? 0) > 0);

  constructor() {
    this.cargar();
  }

  // #4.2 GET historial
  cargar(): void {
    this.cargando.set(true);
    this.error.set(null);
    const idCuenta = this.idCuentaSeleccionada();
    const pagina = this.pagina();
    this.api.listar(idCuenta, pagina, entorno.tamanoPagina).subscribe({
      next: (datos) => {
        this.historial.set(datos);
        this.cargando.set(false);
      },
      error: () => {
        this.error.set(TEXTOS.HISTORIAL_ERROR);
        this.cargando.set(false);
      },
    });
  }

  // #5.1 reglas de aprobación
  cambiarCuenta(idCuenta: string): void {
    if (idCuenta === this.idCuentaSeleccionada()) {
      return;
    }
    this.idCuentaSeleccionada.set(idCuenta);
    this.pagina.set(0);
    this.historial.set(null);
    this.cargar();
  }

  // #4.2 orden reciente tamano máx 50
  paginaAnterior(): void {
    if (this.pagina() === 0) {
      return;
    }
    this.pagina.update((actual) => actual - 1);
    this.cargar();
  }

  // #6 desde 360 px
  paginaSiguiente(): void {
    if (this.pagina() + 1 >= this.totalPaginas()) {
      return;
    }
    this.pagina.update((actual) => actual + 1);
    this.cargar();
  }

  // #5.2 actualiza saldo cupo historial
  alTransferir(_respuesta: RespuestaTransferencia): void {
    this.pagina.set(0);
    this.cargar();
  }
}
