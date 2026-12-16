import { defineConfig, devices } from '@playwright/test';
import { existsSync } from 'node:fs';

// Passwörter der Beispielbenutzer aus der .env im Projektordner (gitignored), nie aus dem Code.
if (existsSync('../.env')) {
  process.loadEnvFile('../.env');
}

export default defineConfig({
  testDir: './tests',
  // Alle Tests teilen sich eine Datenbank und Annas Konto: nacheinander, nicht parallel.
  workers: 1,
  fullyParallel: false,
  retries: 0,
  reporter: [['list'], ['html', { open: 'never' }]],
  use: {
    // Der ganze Stack hinter nginx, wie beim echten Nutzer. Vorher: docker compose up -d --wait
    baseURL: process.env.BASE_URL ?? 'http://localhost',
    locale: 'de-DE',
    screenshot: 'only-on-failure',
    trace: 'retain-on-failure',
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
});
