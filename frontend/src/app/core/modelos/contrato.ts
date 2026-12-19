// #5.1 2 endpoints 2 entidades
export type EstadoTransferencia = 'EXITOSA' | 'RECHAZADA';

// #4.2 idCuentaOrigen
export interface SolicitudTransferencia {
  // #4.2 idCuentaOrigen
  idCuentaOrigen: string;
  // #4.2 numeroCuentaDestino
  numeroCuentaDestino: string;
  // #4.2 monto
  monto: number;
  // #4.2 descripcion
  descripcion?: string;
}

// #4.2 respuesta 201
export interface RespuestaTransferencia {
  // #4.2 id
  id: string;
  // #4.2 estado EXITOSA RECHAZADA
  // #4.2 estado
  estado: EstadoTransferencia;
  // #4.2 monto
  monto: number;
  // #4.3 GMF 4 por mil
  // #4.2 gmf
  gmf: number;
  // #4.3 débito total
  // #4.2 debitoTotal
  debitoTotal: number;
  // #4.3 saldo disponible
  // #4.2 saldoDisponible
  saldoDisponible: number;
  // #4.3 enmascarado 4 dígitos
  // #4.2 cuentaDestino
  cuentaDestino: string;
  // #6 UTC clientes UTC-5
  // #4.2 fechaHora
  fechaHora: string;
}

// #4.2 cuerpo codigo mensaje
export interface ErrorApi {
  // #4.2 cuerpo codigo mensaje
  codigo: string;
  // #4.2 cuerpo codigo mensaje
  mensaje: string;
}

// #4.2 cuenta
export interface CuentaResumen {
  // #4.2 id
  id: string;
  // #4.3 enmascarado 4 dígitos
  // #4.2 numero
  numero: string;
  // #4.3 saldo disponible
  // #4.2 saldoDisponible
  saldoDisponible: number;
  // #4.3 cuenta exenta GMF
  // #4.2 exentaGmf
  exentaGmf: boolean;
  // #4.3 cupo diario
  // #4.2 cupoDiarioDisponible
  cupoDiarioDisponible: number;
}

// #4.2 transferencias
export interface TransferenciaHistorial {
  // #4.2 id
  id: string;
  // #4.2 fechaHora
  fechaHora: string;
  // #4.3 enmascarado 4 dígitos
  // #4.2 cuentaDestino
  cuentaDestino: string;
  // #4.2 monto
  monto: number;
  // #4.3 GMF 4 por mil
  // #4.2 gmf
  gmf: number;
  // #4.3 débito total
  // #4.2 debitoTotal
  debitoTotal: number;
  // #4.2 estado EXITOSA RECHAZADA
  // #4.2 estado
  estado: EstadoTransferencia;
  // #4.2 descripcion
  descripcion?: string;
}

// #4.2 cuenta
export interface HistorialTransferencias {
  // #4.2 cuenta
  cuenta: CuentaResumen;
  // #4.2 transferencias
  transferencias: TransferenciaHistorial[];
  // #4.2 pagina
  pagina: number;
  // #4.2 orden reciente tamano máx 50
  // #4.2 tamano
  tamano: number;
  // #4.2 totalElementos
  totalElementos: number;
}

// #4.1 cuentas iniciales
export interface CuentaPropia {
  // #4.1 idCuenta
  id: string;
  // #4.1 número cuenta
  numero: string;
  // #4.3 cuenta exenta GMF
  // #4.1 número cuenta
  exentaGmf: boolean;
}
