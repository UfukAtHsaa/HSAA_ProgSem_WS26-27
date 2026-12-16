import { APIRequestContext, Page, expect } from '@playwright/test';

export const ANNA = 'anna@example.org';

function basic(email: string, password: string | undefined): string {
  if (!password) {
    throw new Error('Passwort fehlt: .env im Projektordner anlegen (cp .env.example .env)');
  }
  return 'Basic ' + Buffer.from(`${email}:${password}`).toString('base64');
}

const anna = () => basic(ANNA, process.env.KUNDE_PASSWORD);
const admin = () => basic('admin@broker.local', process.env.ADMIN_PASSWORD);

/** Anmelden wie ein Mensch: Felder über ihre Beschriftung finden, Knopf über seinen Text. */
export async function loginAsAnna(page: Page): Promise<void> {
  await page.goto('/');
  await page.getByLabel('E-Mail').fill(ANNA);
  await page.getByLabel('Passwort').fill(process.env.KUNDE_PASSWORD ?? '');
  await page.getByRole('button', { name: 'Anmelden' }).click();
  await expect(page.getByText(`Angemeldet als ${ANNA}`)).toBeVisible();
}

/**
 * Testdaten über die API anlegen statt durch Klicken: schneller, und jeder Test
 * hat seine eigene Order. So ist die Reihenfolge der Tests egal.
 */
export async function placeOrderViaApi(request: APIRequestContext, symbol: string, quantity: number): Promise<number> {
  const res = await request.post('/api/orders', {
    headers: { Authorization: anna() },
    data: { symbol, quantity },
  });
  expect(res.status()).toBe(201);
  return (await res.json()).id;
}

export async function cancelViaApi(request: APIRequestContext, id: number): Promise<void> {
  await request.patch(`/api/orders/${id}`, { headers: { Authorization: anna() }, data: { status: 'CANCELLED' } });
}

/** Die Börse führt die Order aus (bei uns: der Admin). */
export async function executeViaApi(request: APIRequestContext, id: number): Promise<void> {
  const res = await request.patch(`/api/admin/orders/${id}`, {
    headers: { Authorization: admin() },
    data: { status: 'EXECUTED' },
  });
  expect(res.status()).toBe(200);
}

/** "9.537,20 €" -> 9537.2 */
export function euro(text: string | null): number {
  return Number((text ?? '').replace(/[^\d,]/g, '').replace(',', '.'));
}
