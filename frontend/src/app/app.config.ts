import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
// #6 Angular 17+ TypeScript
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideRouter } from '@angular/router';
import { interceptorCliente } from './core/interceptor-cliente';
import { routes } from './app.routes';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    // #5.2 pantalla saldo cupo historial
    provideRouter(routes),
    // #4.2 X-Cliente-Id sin tokens
    provideHttpClient(withInterceptors([interceptorCliente])),
  ],
};
