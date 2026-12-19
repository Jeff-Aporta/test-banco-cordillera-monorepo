import { HttpClient, HttpContext, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { entorno } from '../entorno';
import { CLAVE_IDEMPOTENCIA } from '../idempotencia';
import { HistorialTransferencias, RespuestaTransferencia, SolicitudTransferencia } from '../modelos/contrato';

// #4.2 POST transferencias
@Injectable({ providedIn: 'root' })
export class TransferenciasApi {
  private readonly http = inject(HttpClient);
  private readonly base = entorno.apiBase;

  // #4.2 POST transferencias
  crear(solicitud: SolicitudTransferencia, claveIdempotencia: string): Observable<RespuestaTransferencia> {
    // #2 doble débito 30-nov
    const contexto = new HttpContext().set(CLAVE_IDEMPOTENCIA, claveIdempotencia);
    return this.http.post<RespuestaTransferencia>(`${this.base}/transferencias`, solicitud, {
      context: contexto,
    });
  }

  // #4.2 GET historial
  listar(idCuenta: string, pagina: number, tamano: number = entorno.tamanoPagina): Observable<HistorialTransferencias> {
    // #4.2 orden reciente tamano máx 50
    const params = new HttpParams().set('pagina', pagina).set('tamano', tamano);
    return this.http.get<HistorialTransferencias>(`${this.base}/cuentas/${idCuenta}/transferencias`, { params });
  }
}

// #4.2 cuerpo codigo mensaje
export function extraerCodigoError(error: unknown): string | null {
  if (error instanceof HttpErrorResponse) {
    const cuerpo = error.error as { codigo?: string } | null;
    if (cuerpo && typeof cuerpo.codigo === 'string') {
      return cuerpo.codigo;
    }
    return null;
  }
  return null;
}
