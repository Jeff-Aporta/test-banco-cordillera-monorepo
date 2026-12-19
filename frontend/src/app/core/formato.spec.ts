import { enmascararNumero, formatearPesos } from './formato';

// #7 un solo comando de pruebas
// #5.1 prueba por regla
describe('Formato de presentación', () => {
  // #4.3 enmascarado 4 dígitos
  it('enmascara el número de cuenta dejando los 4 últimos dígitos', () => {
    expect(enmascararNumero('4001237788')).toBe('XXXXXX7788');
  });

  // #5.2 pantalla saldo cupo historial
  it('enmascara también los números cortos', () => {
    expect(enmascararNumero('1234')).toBe('XXXXXX1234');
  });

  // #4.2 montos enteros COP
  it('formatea los montos en pesos colombianos', () => {
    expect(formatearPesos(2500000)).toContain('2.500.000');
  });
});
