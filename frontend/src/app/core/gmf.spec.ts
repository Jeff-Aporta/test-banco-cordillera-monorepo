import { calcularDebitoTotal, calcularGmf } from './gmf';

// #7 un solo comando de pruebas
// #5.1 prueba por regla
describe('GMF (4 por mil)', () => {
  // #4.3 GMF 4 por mil
  it('calcula 3400 para 850000 pesos', () => {
    expect(calcularGmf(850000, false)).toBe(3400);
  });

  // #4.3 redondeo mitades suben
  it('redondea al peso más cercano con las mitades hacia arriba', () => {
    expect(calcularGmf(125, false)).toBe(1);
    expect(calcularGmf(250, false)).toBe(1);
    expect(calcularGmf(1000, false)).toBe(4);
  });

  // #4.3 cuenta exenta GMF
  it('devuelve cero para una cuenta exenta de GMF', () => {
    expect(calcularGmf(850000, true)).toBe(0);
  });

  // #4.3 débito total
  it('suma el GMF al monto para el débito total', () => {
    expect(calcularDebitoTotal(850000, false)).toBe(853400);
    expect(calcularDebitoTotal(850000, true)).toBe(850000);
  });
});
