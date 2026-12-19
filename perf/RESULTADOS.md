# Rendimiento

Comando (con el servidor en http://localhost:8080):

```powershell
k6 run perf/transferencias.js
```

Escenario (§6): 50 usuarios durante 30 s.

Umbrales (§6): p95 del POST ≤ 300 ms, p95 del GET ≤ 200 ms.

Resultado:

- p95 del POST: 129,53 ms.
- p95 del GET: 124,34 ms.
- Peticiones fallidas: 0,00 %.
