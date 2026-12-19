import AxeBuilder from '@axe-core/playwright';
import { APIRequestContext, Page, expect, test } from '@playwright/test';
import { CUENTA_ORIGEN, DEBITO_ESPERADO, DESCRIPCION, DESTINO_ENMASCARADO, GMF_ESPERADO, MONTO, NUMERO_DESTINO, NUMERO_DESTINO_INEXISTENTE } from './fixtures';

// #4.2 sesión CLI-1001
const CLIENTE = 'CLI-1001';

// #6 WCAG 2.2 AA Chrome Edge Firefox 360 px
const IMPACTOS_BLOQUEANTES = ['serious', 'critical'];

function soloDigitos(texto: string): string {
  return texto.replace(/\D/g, '');
}

interface ResumenServidor {
  saldoDisponible: number;
  cupoDiarioDisponible: number;
  totalElementos: number;
}

// #4.2 GET historial
async function consultarResumen(request: APIRequestContext): Promise<ResumenServidor> {
  const respuesta = await request.get(`/api/v1/cuentas/${CUENTA_ORIGEN}/transferencias?pagina=0&tamano=20`, { headers: { 'X-Cliente-Id': CLIENTE } });
  expect(respuesta.status()).toBe(200);
  const cuerpo = (await respuesta.json()) as {
    cuenta: { saldoDisponible: number; cupoDiarioDisponible: number };
    totalElementos: number;
  };
  return {
    saldoDisponible: cuerpo.cuenta.saldoDisponible,
    cupoDiarioDisponible: cuerpo.cuenta.cupoDiarioDisponible,
    totalElementos: cuerpo.totalElementos,
  };
}

// #5.2 paso de confirmación
async function llenarFormulario(page: Page, destino: string, monto: string): Promise<void> {
  await page.getByLabel('Cuenta destino').fill(destino);
  await page.getByLabel('Monto').fill(monto);
  await page.getByLabel('Descripción').fill(DESCRIPCION);
}

test.beforeEach(async ({ page }) => {
  await page.goto('/transferencias');
  await expect(page.getByRole('heading', { level: 1, name: 'Transferencias' })).toBeVisible();
});

// #5.2 pantalla saldo cupo historial
test('muestra el resumen de la cuenta y el historial', async ({ page, request }) => {
  const resumen = page.locator('dl.resumen');
  // #4.3 enmascarado 4 dígitos
  await expect(resumen.locator('dd').nth(0)).toHaveText('XXXXXX7788');

  const servidor = await consultarResumen(request);
  // #4.3 saldo disponible
  expect(soloDigitos(await resumen.locator('dd').nth(1).innerText())).toBe(String(servidor.saldoDisponible));
  // #4.3 cupo diario
  expect(soloDigitos(await resumen.locator('dd').nth(2).innerText())).toBe(String(servidor.cupoDiarioDisponible));

  await expect(page.getByRole('columnheader', { name: 'Destino' })).toBeVisible();
  // #4.2 orden reciente tamano máx 50
  await expect(page.getByRole('row')).toHaveCount(21);
  await expect(page.getByRole('cell', { name: DESTINO_ENMASCARADO })).toHaveCount(20);
  // #4.2 estado EXITOSA RECHAZADA
  await expect(page.getByRole('cell', { name: 'Exitosa' })).toHaveCount(20);
  await expect(page.getByText(/Página 1 de \d+/)).toBeVisible();
});

// #5.2 paso de confirmación
test('completa el flujo de transferencia con paso de confirmación', async ({ page, request }) => {
  await llenarFormulario(page, NUMERO_DESTINO, MONTO);
  await page.getByRole('button', { name: 'Continuar a la confirmación' }).click();

  await expect(page.getByRole('heading', { name: /revisa la transferencia/i })).toBeVisible();
  const resumen = page.locator('.confirmacion dl dd');
  await expect(resumen.nth(0)).toHaveText(DESTINO_ENMASCARADO);
  // #4.2 montos enteros COP
  await expect(resumen.nth(1)).toHaveText(/10\.000$/);
  // #4.3 GMF 4 por mil
  await expect(resumen.nth(2)).toHaveText(/40$/);
  // #4.3 débito total
  await expect(resumen.nth(3)).toHaveText(/10\.040$/);

  // #4.2 POST transferencias
  const pendiente = page.waitForResponse((respuesta) => respuesta.url().includes('/api/v1/transferencias') && respuesta.request().method() === 'POST');
  await page.getByRole('button', { name: 'Confirmar' }).click();
  const respuesta = await pendiente;
  expect(respuesta.status()).toBe(201);

  const cuerpo = (await respuesta.json()) as {
    id: string;
    estado: string;
    monto: number;
    gmf: number;
    debitoTotal: number;
    cuentaDestino: string;
  };
  // #4.2 estado EXITOSA RECHAZADA
  expect(cuerpo.estado).toBe('EXITOSA');
  expect(cuerpo.monto).toBe(Number(MONTO));
  expect(cuerpo.gmf).toBe(GMF_ESPERADO);
  expect(cuerpo.debitoTotal).toBe(DEBITO_ESPERADO);
  expect(cuerpo.cuentaDestino).toBe(DESTINO_ENMASCARADO);

  await expect(page.getByRole('heading', { name: 'Transferencia realizada' })).toBeVisible();
  await expect(page.getByText(cuerpo.id)).toBeVisible();

  const servidor = await consultarResumen(request);
  expect(soloDigitos(await page.locator('.comprobante dl dd').nth(6).innerText())).toBe(String(servidor.saldoDisponible));
});

// #4.2 422 CUENTA_DESTINO_INEXISTENTE
test('muestra el mensaje del servidor cuando la cuenta destino no existe', async ({ page }) => {
  await llenarFormulario(page, NUMERO_DESTINO_INEXISTENTE, MONTO);
  await page.getByRole('button', { name: 'Continuar a la confirmación' }).click();
  await expect(page.getByRole('heading', { name: /revisa la transferencia/i })).toBeVisible();

  await page.getByRole('button', { name: 'Confirmar' }).click();
  await expect(page.getByRole('alert')).toContainText('La cuenta destino no existe en el banco.');
});

// #4.1 descripción 40 caracteres
test('acepta una transferencia sin descripción (campo opcional)', async ({ page }) => {
  await page.getByLabel('Cuenta destino').fill(NUMERO_DESTINO);
  await page.getByLabel('Monto').fill(MONTO);
  await page.getByRole('button', { name: 'Continuar a la confirmación' }).click();
  await expect(page.getByRole('heading', { name: /revisa la transferencia/i })).toBeVisible();

  await page.getByRole('button', { name: 'Confirmar' }).click();
  await expect(page.getByRole('heading', { name: 'Transferencia realizada' })).toBeVisible();
  await expect(page.getByRole('alert')).toHaveCount(0);
});
// #5.2 conserva lo escrito al recargar
test('conserva monto y descripción al recargar y no guarda el número de cuenta destino', async ({ page }) => {
  await llenarFormulario(page, NUMERO_DESTINO, MONTO);

  await page.reload();
  await expect(page.getByText(/Por seguridad, vuelve a escribir la cuenta destino/)).toBeVisible();
  await expect(page.getByLabel('Monto')).toHaveValue(MONTO);
  await expect(page.getByLabel('Descripción')).toHaveValue(DESCRIPCION);
  await expect(page.getByLabel('Cuenta destino')).toHaveValue('');

  // #6 sin localStorage ni cookies
  const almacenamiento = await page.evaluate(() => {
    const leer = (almacen: Storage): string => {
      const partes: string[] = [];
      for (let indice = 0; indice < almacen.length; indice++) {
        const clave = almacen.key(indice);
        partes.push(`${clave ?? ''}=${almacen.getItem(clave ?? '') ?? ''}`);
      }
      return partes.join('|');
    };
    return {
      local: leer(localStorage),
      sesion: leer(sessionStorage),
      cookies: document.cookie,
      url: window.location.href,
    };
  });

  expect(almacenamiento.local).not.toContain(NUMERO_DESTINO);
  expect(almacenamiento.sesion).not.toContain(NUMERO_DESTINO);
  expect(almacenamiento.cookies).not.toContain(NUMERO_DESTINO);
  expect(almacenamiento.url).not.toContain(NUMERO_DESTINO);
});

// #6 WCAG 2.2 AA Chrome Edge Firefox 360 px
test('no tiene violaciones de accesibilidad serias ni críticas', async ({ page }) => {
  const analizador = new AxeBuilder({ page }).withTags(['wcag2a', 'wcag2aa', 'wcag21aa', 'wcag22aa']);

  const pantalla = await analizador.analyze();
  const gravesPantalla = pantalla.violations.filter((violacion) => IMPACTOS_BLOQUEANTES.includes(violacion.impact ?? ''));
  expect(gravesPantalla.map((violacion) => violacion.id)).toEqual([]);

  await llenarFormulario(page, NUMERO_DESTINO, MONTO);
  await page.getByRole('button', { name: 'Continuar a la confirmación' }).click();
  await expect(page.getByRole('heading', { name: /revisa la transferencia/i })).toBeVisible();

  const confirmacion = await new AxeBuilder({ page }).withTags(['wcag2a', 'wcag2aa', 'wcag21aa', 'wcag22aa']).analyze();
  const gravesConfirmacion = confirmacion.violations.filter((violacion) => IMPACTOS_BLOQUEANTES.includes(violacion.impact ?? ''));
  expect(gravesConfirmacion.map((violacion) => violacion.id)).toEqual([]);
});
