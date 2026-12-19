import crypto from 'k6/crypto';
import http from 'k6/http';
import { check, sleep } from 'k6';

// #7 medición de rendimiento
const URL_BASE = __ENV.BASE_URL || 'http://localhost:8080';

// #4.1 cuentas iniciales
const ORIGENES = [
  { id: '7f1c2a90-0001-4a10-9d00-000000000001', cliente: 'CLI-1001', numero: '4001237788', exenta: false },
  { id: '7f1c2a90-0002-4a10-9d00-000000000002', cliente: 'CLI-1001', numero: '4001239921', exenta: true },
  { id: '7f1c2a90-0003-4a10-9d00-000000000003', cliente: 'CLI-2002', numero: '4005550143', exenta: false },
  { id: '7f1c2a90-0005-4a10-9d00-000000000005', cliente: 'CLI-4004', numero: '4009904417', exenta: false },
];

const DESTINOS = ['4005550143', '4009904417', '4001237788', '4001239921'];

// #4.1 monto minimo 1.000
const MONTO = 1000;

const ESPERA_ENTRE_ITERACIONES = 1;

// #2 sin doble débito
function claveIdempotencia() {
  const bytes = new Uint8Array(crypto.randomBytes(16));
  const hex = Array.from(bytes)
    .map((byte) => byte.toString(16).padStart(2, '0'))
    .join('');
  return `${hex.slice(0, 8)}-${hex.slice(8, 12)}-4${hex.slice(13, 16)}-a${hex.slice(17, 20)}-${hex.slice(20, 32)}`;
}

// #6 p95 POST 300 ms, GET 200 ms
export const options = {
  scenarios: {
    transferencias: {
      executor: 'constant-vus',
      vus: 50,
      duration: '30s',
      gracefulStop: '5s',
    },
  },
  thresholds: {
    'http_req_duration{tipo:post}': ['p(95)<300'],
    'http_req_duration{tipo:get}': ['p(95)<200'],
    http_req_failed: ['rate<0.01'],
    checks: ['rate>0.99'],
  },
};

export default function () {
  const origen = ORIGENES[(__VU - 1) % ORIGENES.length];
  const candidatos = DESTINOS.filter((numero) => numero !== origen.numero);
  const destino = candidatos[(__VU + __ITER) % candidatos.length];

  const monto = MONTO;
  const gmf = origen.exenta ? 0 : Math.floor((monto * 4 + 500) / 1000);

  // #4.2 X-Cliente-Id, sin tokens
  const cabeceras = {
    'Content-Type': 'application/json',
    'X-Cliente-Id': origen.cliente,
  };

  // #4.2 POST transferencias
  // #4.2 montos enteros
  const cuerpo = JSON.stringify({ idCuentaOrigen: origen.id, numeroCuentaDestino: destino, monto, descripcion: 'Prueba de carga' });
  const respuestaPost = http.post(`${URL_BASE}/api/v1/transferencias`, cuerpo, { headers: { ...cabeceras, 'Idempotency-Key': claveIdempotencia() }, tags: { tipo: 'post' } });
  // #4.3 débito total
  check(respuestaPost, {
    'POST responde 201': (r) => r.status === 201,
    'POST debita monto más GMF': (r) => r.status !== 201 || r.json('debitoTotal') === monto + gmf,
  });

  // #4.2 GET historial
  const respuestaGet = http.get(`${URL_BASE}/api/v1/cuentas/${origen.id}/transferencias?pagina=0&tamano=20`, { headers: cabeceras, tags: { tipo: 'get' }, responseType: 'none' });
  check(respuestaGet, {
    'GET responde 200': (r) => r.status === 200,
  });

  sleep(ESPERA_ENTRE_ITERACIONES);
}
