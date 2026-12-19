import { ChangeDetectionStrategy, Component, DestroyRef, ElementRef, HostListener, OnInit, computed, effect, inject, input, output, signal, viewChild } from '@angular/core';
// #5.2 paso de confirmación
import { AbstractControl, FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { entorno } from '../../core/entorno';
import { enmascararNumero, formatearFechaHora, formatearPesos } from '../../core/formato';
import { calcularGmf } from '../../core/gmf';
import { generarUuid } from '../../core/idempotencia';
import { MENSAJES_CAMPO, TEXTOS, mensajeDeError } from '../../core/mensajes';
import { RespuestaTransferencia } from '../../core/modelos/contrato';
import { BorradorTransferenciaService } from '../../core/servicios/borrador-transferencia';
import { extraerCodigoError, TransferenciasApi } from '../../core/servicios/transferencias-api';
import { mensajeDeErrorControl, validadorDescripcion, validadorMonto, validadorNumeroCuentaDestino } from '../../core/validadores';

// #5.2 paso de confirmación
export type PasoFormulario = 'datos' | 'confirmacion';

interface ErroresFormulario {
  destino: string | null;
  monto: string | null;
  descripcion: string | null;
}

// #5.2 validación coherente WCAG datos sensibles
@Component({
  selector: 'app-nueva-transferencia',
  imports: [ReactiveFormsModule],
  templateUrl: './nueva-transferencia.html',
  styleUrl: './nueva-transferencia.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class NuevaTransferenciaComponent implements OnInit {
  // #4.2 sesión CLI-1001
  readonly idCuentaOrigen = input<string>('');
  // #4.3 enmascarado 4 dígitos
  readonly numeroCuentaOrigen = input<string>('');
  // #4.3 cuenta exenta GMF
  readonly exentaGmf = input<boolean>(false);
  // #4.3 saldo disponible
  readonly saldoDisponible = input<number | null>(null);
  // #4.3 cupo diario
  readonly cupoDiarioDisponible = input<number | null>(null);
  // #5.2 actualiza saldo cupo historial
  readonly transferida = output<RespuestaTransferencia>();

  // #4.2 POST transferencias
  private readonly api = inject(TransferenciasApi);
  // #6 sin localStorage ni cookies
  private readonly borrador = inject(BorradorTransferenciaService);
  private readonly destroyRef = inject(DestroyRef);

  readonly textos = TEXTOS;
  readonly formatearPesos = formatearPesos;
  readonly formatearFechaHora = formatearFechaHora;
  readonly enmascararNumero = enmascararNumero;

  // #5.2 paso de confirmación
  readonly paso = signal<PasoFormulario>('datos');
  // #6 saldo nunca negativo
  readonly enviando = signal<boolean>(false);
  // #4.2 400 VALIDACION
  readonly errorServidor = signal<string | null>(null);
  // #4.2 respuesta 201
  readonly comprobante = signal<RespuestaTransferencia | null>(null);
  // #2 abandono por recarga
  readonly avisoBorrador = signal<string | null>(null);
  // #6 WCAG 2.2 AA
  readonly mensajeEstado = signal<string>('');

  // #4.2 montos enteros COP
  readonly montoActual = signal<number | null>(null);
  // #4.1 descripción 40 caracteres
  private readonly descripcionActual = signal<string>('');
  // #2 doble débito 30-nov
  private readonly claveIdempotencia = signal<string | null>(null);
  // #4.1 l.30 no reintentar POST
  private readonly enviada = signal<boolean>(false);
  // #4.2 400 VALIDACION
  private readonly errores = signal<ErroresFormulario>({
    destino: null,
    monto: null,
    descripcion: null,
  });

  // #6 WCAG 2.2 AA
  readonly resumenErrores = viewChild<ElementRef<HTMLElement>>('resumenErrores');
  // #5.2 paso de confirmación
  readonly bloqueConfirmacion = viewChild<ElementRef<HTMLElement>>('bloqueConfirmacion');
  // #4.2 400 VALIDACION
  readonly campoDestino = viewChild<ElementRef<HTMLInputElement>>('campoDestino');
  // #4.1 mínimo 1.000
  readonly campoMonto = viewChild<ElementRef<HTMLInputElement>>('campoMonto');
  // #4.1 descripción 40 caracteres
  readonly campoDescripcion = viewChild<ElementRef<HTMLInputElement>>('campoDescripcion');

  // #4.2 422 MISMA_CUENTA
  private readonly validadorDestino = (control: AbstractControl) => {
    const valor = (control.value ?? '').toString().trim();
    if (valor.length === 0 || valor !== this.numeroCuentaOrigen()) {
      return null;
    }
    return { destinoIgualOrigen: MENSAJES_CAMPO.DESTINO_IGUAL_ORIGEN };
  };

  // #5.2 validación coherente
  readonly formulario = new FormGroup({
    // #4.2 400 VALIDACION
    destino: new FormControl<string>('', {
      nonNullable: true,
      validators: [validadorNumeroCuentaDestino(), this.validadorDestino],
    }),
    // #4.1 mínimo 1.000
    monto: new FormControl<number | string | null>(null, {
      validators: [validadorMonto(entorno.montoMinimo, entorno.montoMaximo)],
    }),
    // #4.1 descripción 40 caracteres
    descripcion: new FormControl<string>('', {
      nonNullable: true,
      validators: [validadorDescripcion(entorno.descripcionMaxima)],
    }),
  });

  // #4.3 GMF 4 por mil
  readonly gmf = computed(() => calcularGmf(this.montoActual() ?? 0, this.exentaGmf()));

  // #4.3 débito total
  readonly debitoTotal = computed(() => (this.montoActual() ?? 0) + this.gmf());

  // #6 datos protegidos
  readonly destinoEnmascarado = computed(() => enmascararNumero(this.formulario.controls.destino.value ?? ''));

  // #4.1 descripción 40 caracteres
  readonly longitudDescripcion = computed(() => this.descripcionActual().length);

  // #4.2 422 CUENTA_DESTINO_INEXISTENTE
  readonly errorDestino = computed(() => this.errores().destino);

  // #4.2 422 MONTO_FUERA_DE_RANGO
  readonly errorMonto = computed(() => this.errores().monto);

  // #4.2 400 VALIDACION
  readonly errorDescripcion = computed(() => this.errores().descripcion);

  // #6 WCAG 2.2 AA
  readonly descritoPorDestino = computed(() => ['ayuda-destino', this.errorDestino() ? 'error-destino' : ''].filter(Boolean).join(' '));

  // #6 WCAG 2.2 AA
  readonly descritoPorMonto = computed(() => ['ayuda-monto', this.errorMonto() ? 'error-monto' : ''].filter(Boolean).join(' '));

  // #6 WCAG 2.2 AA
  readonly descritoPorDescripcion = computed(() => ['ayuda-descripcion', this.errorDescripcion() ? 'error-descripcion' : ''].filter(Boolean).join(' '));

  // #6 WCAG 2.2 AA
  constructor() {
    effect(() => {
      if (this.errorServidor()) {
        queueMicrotask(() => this.resumenErrores()?.nativeElement.focus());
      }
    });
  }

  // #5.2 conserva lo escrito al recargar
  ngOnInit(): void {
    this.formulario.valueChanges.pipe(takeUntilDestroyed(this.destroyRef)).subscribe(() => {
      this.montoActual.set(this.leerMonto());
      this.descripcionActual.set(this.formulario.controls.descripcion.value ?? '');
      this.claveIdempotencia.set(null);
      this.recalcularErrores();
      this.actualizarBorrador();
    });

    this.restaurarBorrador();
  }

  // #5.2 mensajes iguales al servidor
  solicitarConfirmacion(): void {
    this.errorServidor.set(null);
    this.formulario.markAllAsTouched();
    this.recalcularErrores();

    if (this.formulario.invalid) {
      this.enfocarPrimerError();
      return;
    }

    const errorNegocio = this.validarReglasDeNegocio(this.leerMonto());
    if (errorNegocio) {
      this.formulario.controls.monto.setErrors({ montoNegocio: errorNegocio });
      this.recalcularErrores();
      this.enfocarPrimerError();
      return;
    }

    this.paso.set('confirmacion');
    this.mensajeEstado.set('Paso 2 de 2: revisa y confirma la transferencia.');
    queueMicrotask(() => this.bloqueConfirmacion()?.nativeElement.focus());
  }

  // #5.2 paso de confirmación
  volver(): void {
    this.paso.set('datos');
    this.mensajeEstado.set('Paso 1 de 2: completa los datos de la transferencia.');
    queueMicrotask(() => this.campoDestino()?.nativeElement.focus());
  }

  // #5.2 actualiza saldo cupo historial
  confirmar(): void {
    if (this.enviando() || this.enviada()) {
      return;
    }
    this.enviando.set(true);
    this.errorServidor.set(null);

    const clave = this.claveIdempotencia() ?? generarUuid();
    this.claveIdempotencia.set(clave);

    const solicitud = {
      idCuentaOrigen: this.idCuentaOrigen(),
      numeroCuentaDestino: (this.formulario.controls.destino.value ?? '').trim(),
      monto: this.leerMonto(),
      descripcion: (this.formulario.controls.descripcion.value ?? '').trim(),
    };

    this.api.crear(solicitud, clave).subscribe({
      next: (respuesta) => {
        this.enviando.set(false);
        this.enviada.set(true);
        this.comprobante.set(respuesta);
        this.mensajeEstado.set('Transferencia confirmada.');
        this.borrador.limpiar();
        this.claveIdempotencia.set(null);
        this.formulario.reset({ destino: '', monto: null, descripcion: '' });
        this.montoActual.set(null);
        this.descripcionActual.set('');
        this.paso.set('datos');
        this.recalcularErrores();
        this.transferida.emit(respuesta);
      },
      error: (fallo: unknown) => {
        this.enviando.set(false);
        this.errorServidor.set(mensajeDeError(extraerCodigoError(fallo)));
        this.mensajeEstado.set('La transferencia no se pudo completar.');
      },
    });
  }

  // #6 sin localStorage ni cookies
  cancelar(): void {
    this.formulario.reset({ destino: '', monto: null, descripcion: '' });
    this.montoActual.set(null);
    this.descripcionActual.set('');
    this.comprobante.set(null);
    this.errorServidor.set(null);
    this.avisoBorrador.set(null);
    this.borrador.limpiar();
    this.claveIdempotencia.set(null);
    this.enviada.set(false);
    this.paso.set('datos');
    this.recalcularErrores();
  }

  // #2 abandono por recarga
  @HostListener('window:beforeunload', ['$event'])
  antesDeSalir(event: BeforeUnloadEvent): void {
    if (this.tieneCambiosSinEnviar()) {
      event.preventDefault();
      event.returnValue = '';
    }
  }

  // #2 doble débito 30-nov
  tieneCambiosSinEnviar(): boolean {
    if (this.enviada()) {
      return false;
    }
    const destino = (this.formulario.controls.destino.value ?? '').trim();
    return destino.length > 0 || (this.montoActual() ?? 0) > 0;
  }

  // #4.2 montos enteros COP
  private leerMonto(): number {
    const valor = this.formulario.controls.monto.value;
    const monto = typeof valor === 'number' ? valor : Number(valor ?? 0);
    return Number.isFinite(monto) ? Math.trunc(monto) : 0;
  }

  // #5.2 mensajes iguales al servidor
  private recalcularErrores(): void {
    this.errores.set({
      destino: this.mensajeVisible(this.formulario.controls.destino),
      monto: this.mensajeVisible(this.formulario.controls.monto),
      descripcion: this.mensajeVisible(this.formulario.controls.descripcion),
    });
  }

  // #5.2 mensajes iguales al servidor
  private mensajeVisible(control: AbstractControl): string | null {
    if (!control.touched && !control.dirty) {
      return null;
    }
    return mensajeDeErrorControl(control);
  }

  // #5.1 rango tope saldo
  private validarReglasDeNegocio(monto: number): string | null {
    const cupo = this.cupoDiarioDisponible();
    if (cupo !== null && monto > cupo) {
      return MENSAJES_CAMPO.MONTO_CUPO;
    }
    const saldo = this.saldoDisponible();
    if (saldo !== null && monto + this.gmf() > saldo) {
      return MENSAJES_CAMPO.MONTO_SALDO;
    }
    return null;
  }

  // #6 WCAG 2.2 AA
  private enfocarPrimerError(): void {
    queueMicrotask(() => {
      if (this.formulario.controls.destino.invalid) {
        this.campoDestino()?.nativeElement.focus();
        return;
      }
      if (this.formulario.controls.monto.invalid) {
        this.campoMonto()?.nativeElement.focus();
        return;
      }
      if (this.formulario.controls.descripcion.invalid) {
        this.campoDescripcion()?.nativeElement.focus();
      }
    });
  }

  // #5.2 conserva lo escrito al recargar
  private actualizarBorrador(): void {
    if (this.enviada()) {
      return;
    }
    this.borrador.guardar({
      idCuentaOrigen: this.idCuentaOrigen(),
      monto: this.leerMonto() || null,
      descripcion: this.formulario.controls.descripcion.value ?? '',
      paso: this.paso(),
    });
  }

  // #2 abandono por recarga
  private restaurarBorrador(): void {
    const guardado = this.borrador.leer();
    if (!guardado) {
      return;
    }
    const hayMonto = guardado.monto !== null && guardado.monto !== undefined;
    const hayDescripcion = (guardado.descripcion ?? '').length > 0;
    if (!hayMonto && !hayDescripcion) {
      this.borrador.limpiar();
      return;
    }
    this.formulario.patchValue(
      {
        monto: hayMonto ? guardado.monto : null,
        descripcion: guardado.descripcion ?? '',
      },
      { emitEvent: false },
    );
    this.montoActual.set(hayMonto ? guardado.monto : null);
    this.descripcionActual.set(guardado.descripcion ?? '');
    this.avisoBorrador.set(TEXTOS.BORRADOR_AVISO);
  }
}
