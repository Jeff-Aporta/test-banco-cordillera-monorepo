// #7 un solo comando de pruebas
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { TestBed } from '@angular/core/testing';
import { App } from './app';
import { routes } from './app.routes';

// #5.1 prueba por regla
describe('App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter(routes), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
  });

  // #6 WCAG 2.2 AA Chrome Edge Firefox 360 px
  it('muestra la cabecera y el enlace de salto al contenido', () => {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();

    const texto = fixture.nativeElement.textContent as string;
    expect(texto).toContain('Banco Cordillera');
    expect(fixture.nativeElement.querySelector('a.saltar')).toBeTruthy();
  });
});
