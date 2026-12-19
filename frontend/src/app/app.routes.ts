// #5.2 pantalla saldo cupo historial
import { Routes } from '@angular/router';
import { TransferenciasComponent } from './features/transferencias/transferencias';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'transferencias' },
  // #5.2 validación coherente WCAG datos sensibles
  { path: 'transferencias', component: TransferenciasComponent, title: 'Transferencias' },
  { path: '**', redirectTo: 'transferencias' },
];
