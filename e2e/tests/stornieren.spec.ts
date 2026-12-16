import { expect, test } from '@playwright/test';
import { euro, executeViaApi, loginAsAnna, placeOrderViaApi } from './helpers';

test.describe('Order stornieren', () => {
  test('AK1: offene Order stornieren -> Status storniert, Geld zurück', async ({ page, request }) => {
    const id = await placeOrderViaApi(request, 'SAP', 2); // 2 × 231,40 € = 462,80 €
    await loginAsAnna(page);
    const balance = page.getByTestId('balance');
    const before = euro(await balance.textContent());
    const row = page.getByTestId(`order-${id}`);
    await expect(row).toContainText('offen');

    await row.getByRole('button', { name: 'Stornieren' }).click();

    // Geprüft wird, was die Kundin sieht: Meldung, Status, Guthaben.
    await expect(page.getByRole('status')).toHaveText(`Order ${id} storniert. Das Geld ist zurück auf deinem Konto.`);
    await expect(row).toContainText('storniert');
    await expect(row.getByRole('button', { name: 'Stornieren' })).toHaveCount(0);
    await expect.poll(async () => euro(await balance.textContent())).toBeCloseTo(before + 462.8, 2);
  });

  test('AK2 Fehlerfall: Order wird ausgeführt, während die Seite offen ist -> Meldung, kein Storno', async ({ page, request }) => {
    const id = await placeOrderViaApi(request, 'SIE', 1);
    await loginAsAnna(page);
    const row = page.getByTestId(`order-${id}`);
    await expect(row).toContainText('offen'); // Die Seite zeigt noch "offen" ...

    await executeViaApi(request, id); // ... aber inzwischen hat die Börse ausgeführt.
    await row.getByRole('button', { name: 'Stornieren' }).click();

    await expect(page.getByRole('alert')).toHaveText(`Order ${id} ist schon ausgeführt und lässt sich nicht mehr stornieren.`);
    await expect(row).toContainText('ausgeführt');
  });
});
