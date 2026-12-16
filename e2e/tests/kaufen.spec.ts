import { expect, test } from '@playwright/test';
import { cancelViaApi, euro, loginAsAnna } from './helpers';

test.describe('Wertpapier kaufen', () => {
  test('Kauf erscheint als offene Order, Guthaben sinkt', async ({ page, request }) => {
    await loginAsAnna(page);
    const balance = page.getByTestId('balance');
    const before = euro(await balance.textContent());

    await page.getByLabel('Menge SAP').fill('2');
    await page.getByRole('button', { name: 'SAP kaufen' }).click();

    const message = page.getByRole('status');
    await expect(message).toContainText('aufgegeben: 2 × SAP');
    const id = Number((await message.textContent())?.match(/Order (\d+)/)?.[1]);
    await expect(page.getByTestId(`order-${id}`)).toContainText('offen');
    await expect.poll(async () => euro(await balance.textContent())).toBeCloseTo(before - 462.8, 2);

    await cancelViaApi(request, id); // aufräumen: Geld zurück für den nächsten Lauf
  });

  test('Fehlerfall: Guthaben reicht nicht -> Meldung, keine neue Order', async ({ page }) => {
    await loginAsAnna(page);
    const balance = page.getByTestId('balance');
    const before = euro(await balance.textContent());

    await page.getByLabel('Menge ALV').fill('1000');
    await page.getByRole('button', { name: 'ALV kaufen' }).click();

    await expect(page.getByRole('alert')).toContainText('Dein Guthaben reicht nicht');
    // Keine Order über 312.100,00 € in der Liste. (Nicht "Zeilen vorher zählen":
    // count() wartet nicht, bis die Liste geladen ist. Das war hier zuerst ein Fehler.)
    await expect(page.getByTestId(/^order-/).filter({ hasText: '312.100,00' })).toHaveCount(0);
    expect(euro(await balance.textContent())).toBeCloseTo(before, 2);
  });

  test('Fehlerfall: falsches Passwort -> Meldung, nicht angemeldet', async ({ page }) => {
    await page.goto('/');
    await page.getByLabel('E-Mail').fill('anna@example.org');
    await page.getByLabel('Passwort').fill('falsch');
    await page.getByRole('button', { name: 'Anmelden' }).click();

    await expect(page.getByRole('alert')).toHaveText('Anmeldung fehlgeschlagen. E-Mail oder Passwort falsch.');
    await expect(page.getByText('Angemeldet als')).toHaveCount(0);
  });
});
