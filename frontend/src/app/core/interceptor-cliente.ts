import { HttpHeaders, HttpInterceptorFn } from '@angular/common/http';
import { entorno } from './entorno';
import { CLAVE_IDEMPOTENCIA, generarUuid } from './idempotencia';

// #4.1 l.30 no reintentar POST
export const interceptorCliente: HttpInterceptorFn = (req, next) => {
  // #4.2 X-Cliente-Id sin tokens
  let solicitud = req.clone({
    headers: new HttpHeaders({ 'X-Cliente-Id': entorno.clienteId }),
  });

  // #2 doble débito 30-nov
  if (req.method === 'POST' && req.url.includes('/transferencias')) {
    const clave = req.context.get(CLAVE_IDEMPOTENCIA) || generarUuid();
    solicitud = solicitud.clone({ setHeaders: { 'Idempotency-Key': clave } });
  }

  return next(solicitud);
};
