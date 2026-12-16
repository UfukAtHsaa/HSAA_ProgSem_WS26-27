---
status: "erfüllt"
prioritaet: "Must"
sprint: "Beispiel (Vorlesung 6)"
quelle: "Eigene Idee"
adr: "ADR-0004"
---

# Order stornieren

## Grobe Anforderung (Vorgabe)

Eigene Idee: Kunden stornieren eine Order, solange die Börse sie noch nicht
ausgeführt hat. Der Broker macht dabei alles rückgängig, was die Order ausgelöst hat.

### Rahmenbedingungen und Qualität

* Nur eigene Orders, auch beim direkten Aufruf der API.
* Gutschrift und Statuswechsel passieren ganz oder gar nicht.
* Fehler kommen im Format Problem Details (RFC 9457).

## User Story

Als Kundin möchte ich eine offene Order stornieren, damit ich einen Fehlkauf
zurücknehmen kann, bevor er ausgeführt wird.

## Akzeptanzkriterien

### Erwartetes Verhalten

* **AK1** Gegeben ich habe eine offene Order über 2 × SAP zu 231,40 €, wenn ich auf „Stornieren“ klicke, dann steht sie auf „storniert“, der Knopf verschwindet und mein Guthaben steigt um 462,80 €.

### Fehlerfälle

* **AK2** Gegeben meine Order ist inzwischen ausgeführt (die Seite zeigt noch „offen“), wenn ich auf „Stornieren“ klicke, dann sehe ich „Order … ist schon ausgeführt und lässt sich nicht mehr stornieren.“, der Status springt auf „ausgeführt“ und mein Guthaben bleibt gleich (API: 409).
* **AK3** Gegeben die Order gehört Anna, wenn Ben sie über die API stornieren oder lesen will, dann bekommt er 404 und Annas Order bleibt offen.
* **AK4** Gegeben ich bin nicht angemeldet, wenn ich `PATCH /api/orders/{id}` schicke, dann bekomme ich 401.
* **AK5** Gegeben der Storno bricht nach der Gutschrift ab (z. B. Datenbankfehler), wenn ich danach mein Konto ansehe, dann sind Guthaben und Status wie vorher.

### Bewusst nicht umgesetzt

* Teilstorno (nur einen Teil der Menge): selten gebraucht, eigener Status nötig.
* Storno-Gebühr: gibt es bei unserem Beispiel-Broker nicht.

## Tests

| AK | Backend (Integrationstest) | Browser (Playwright) |
| --- | --- | --- |
| AK1 | `OrderCancelApiTests.cancel_ownOpenOrder_isCancelledAndMoneyIsBack` | `stornieren.spec.ts` AK1 |
| AK2 | `OrderCancelApiTests.cancel_executedOrder_is409AndNothingChanges`, `OrderTests` | `stornieren.spec.ts` AK2 |
| AK3 | `OrderCancelApiTests.cancel_orderOfOtherCustomer_is404AndOrderStaysOpen`, `get_orderOfOtherCustomer_is404`, `list_containsOnlyOwnOrders` | (nur API: im Browser gibt es keinen Knopf dafür) |
| AK4 | `OrderCancelApiTests.cancel_withoutLogin_is401` | |
| AK5 | `OrderCancelTransactionTests` | |
