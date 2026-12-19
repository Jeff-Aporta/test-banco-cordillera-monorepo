import { defineConfig, devices } from '@playwright/test';

const URL_BASE = 'http://localhost:4200';

export default defineConfig({
  testDir: './e2e',
  timeout: 30000,
  expect: { timeout: 5000 },
  fullyParallel: false,
  workers: 1,
  reporter: [['list']],
  use: {
    baseURL: URL_BASE,
    locale: 'es-CO',
    // #6 UTC-5 sin secretos
    timezoneId: 'America/Bogota',
    trace: 'retain-on-failure',
  },
  projects: [
    {
      name: 'escritorio-1280',
      use: { ...devices['Desktop Chrome'], viewport: { width: 1280, height: 800 } },
    },
    {
      name: 'movil-360',
      // #6 WCAG 2.2 AA Chrome Edge Firefox 360 px
      use: { ...devices['Desktop Chrome'], viewport: { width: 360, height: 740 } },
    },
  ],
  webServer: {
    command: 'npm run start',
    url: URL_BASE,
    reuseExistingServer: true,
    timeout: 120000,
  },
});
