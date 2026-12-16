---
status: "angenommen"
date: "2026-12-18"
decision-makers: "Dozenten (Beispiel aus Vorlesung 6)"
---

# Storno als Statuswechsel per PATCH, Order bleibt erhalten

## Kontext und Problembeschreibung

Kunden sollen offene Orders stornieren können (Anforderung 0003). Wie sieht der
Endpunkt aus, und was passiert mit der Order in der Datenbank?

## Entscheidungstreiber

* REST-Regeln aus Vorlesung 1: kein Verb im Pfad
* Nachvollziehbar: Admin und Kundin sehen später, dass es die Order gab
* Ein Muster für alle Statuswechsel (Kunde storniert, Admin führt aus)

## Betrachtete Optionen

* `PATCH /api/orders/{id}` mit `{"status": "CANCELLED"}`, Order bleibt mit Status erhalten
* `DELETE /api/orders/{id}`, Order wird gelöscht
* `POST /api/orders/{id}/cancel`

## Entscheidungsergebnis

Gewählte Option: „PATCH mit Status“, weil die Order als Beleg erhalten bleibt
und derselbe Endpunkt für den Admin („ausgeführt“) funktioniert. Wer welchen
Status setzen darf, prüft der Controller. Ob der Wechsel gerade erlaubt ist,
prüft die Entity (`Order.cancel()`).

### Konsequenzen

* Gut, weil Stornos in der Liste sichtbar bleiben und sich auswerten lassen (z. B. Umsatz ohne Stornos).
* Gut, weil die Regel „nur offene Orders“ an einer Stelle steht (`Order.cancel()`) und ohne Spring testbar ist.
* Schlecht, weil der Client den Status als Text kennen muss (`CANCELLED`).

### Bestätigung

`OrderCancelApiTests` (409 bei ausgeführter Order, 404 bei fremder Order),
`OrderTests` (Regel in der Entity), `e2e/tests/stornieren.spec.ts`.

## Vor- und Nachteile der Optionen

### DELETE

* Gut, weil kurz und jedem bekannt.
* Schlecht, weil die Order weg ist: kein Beleg, keine Auswertung, Gutschrift nicht mehr nachvollziehbar.

### POST /cancel

* Gut, weil die Absicht im Pfad steht.
* Schlecht, weil ein Verb im Pfad gegen unsere REST-Regeln verstößt. Als eigene Ressource wäre `POST /api/orders/{id}/cancellation` vertretbar.
