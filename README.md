# Angular + Spring Boot, Hello World

A single-page Angular app on top of a Spring Boot REST API: a small stock broker
used as the running example in the lectures. One command brings the whole stack up.

- **Frontend** — Angular 22, built to static files and served by nginx
- **Backend** — Spring Boot 4.1.1 on Java 21, exposing `GET /api/hello` and the broker example (see below)
- **Database** — PostgreSQL 17 in a container, data in the named volume `db-data`

## Quick start

Requires Docker with the Compose plugin (or the standalone `docker-compose`).

```bash
cp .env.example .env          # once: local passwords, gitignored
docker-compose up -d --build
```

Open <http://localhost> and sign in as `anna@example.org` with the `KUNDE_PASSWORD`
from your `.env`.

```bash
curl http://localhost/api/hello    # relative path, proxied by nginx
docker-compose down                # stop everything
```

## How a request flows

```
browser ──▶ frontend (nginx :80) ──▶ serves index.html + hashed JS/CSS
                     │
                     └──▶ /api/hello ──▶ backend (Spring Boot :8080)
```

The app calls the **relative** path `/api/hello`; nginx forwards anything under
`/api/` to the backend on the Compose network. That buys three things:

- the browser only talks to one origin, so **no CORS configuration exists anywhere**;
- the backend's port 8080 is never published to the host;
- nothing in the frontend knows where the backend lives.

To reach the backend directly while debugging:
`docker-compose exec frontend wget -qO- http://backend:8080/api/hello`.

The backend must answer `/api/hello` healthily before nginx starts, so there are
no startup races.

## Layout

```
docker-compose.yml
backend/                  Spring Boot API
  Dockerfile              maven:3.9-eclipse-temurin-21 → eclipse-temurin:21-jre-alpine
  docker/certs/           optional extra CAs for the build (see below)
  src/main/java/com/example/hello/
    Greeting.java         record(message, servedAt)
    GreetingController.java
frontend/                 Angular app
  Dockerfile              node:26-alpine → nginx:1.31-alpine
  nginx.conf              static hosting + /api reverse proxy
  src/app/
    app.ts/.html/.css     the page
    greeting.service.ts   the HTTP call
    greeting.ts           the response shape
```

## Everyday commands

| Command | What it does |
| --- | --- |
| `docker-compose up -d --build` | Build images and start both containers |
| `docker-compose logs -f` | Follow logs from both |
| `docker-compose ps` | Container status, including backend health |
| `docker-compose down` | Stop and remove containers |
| `docker-compose build --no-cache backend` | Rebuild one image from scratch |

### Tests

Both suites run inside the normal builds, so `docker-compose up --build` already
executes them. To run them on the host:

```bash
cd backend  && ./mvnw verify            # 41 tests + coverage report in target/site/jacoco/index.html (H2 in memory), needs a JDK 21
cd frontend && npm install && npx ng test
```

### Local development

The containers are built the production way, so there is no hot reload. For live
reload, run each side on the host:

```bash
cd backend  && ./mvnw spring-boot:run    # http://localhost:8080, needs DB_URL, DB_PASSWORD, ADMIN_PASSWORD, KUNDE_PASSWORD
cd frontend && npm start                 # http://localhost:4200
```

`ng serve` needs a dev proxy, since the app calls the relative `/api/hello`:

```json
{ "/api": { "target": "http://localhost:8080", "secure": false } }
```

Start it with `npx ng serve --proxy-config proxy.conf.json`.

## Beispiel aus Vorlesung 3: Broker

Ein kleiner Wertpapier-Broker zeigt Spring Web, Spring Data und Spring Security.
Bewusst kein Shop: Das Muster übertragt ihr selbst auf euer Projekt.

| Folie | Datei |
| --- | --- |
| Der Weg eines Requests | `OrderController` → `OrderService` → `OrderRepository` → Postgres |
| Dependency Injection | Konstruktoren in `OrderService`, `OrderController` (kein `new`) |
| Controller | `broker/OrderController.java`, `broker/AdminOrderController.java` |
| Entity und DTO | `broker/Order.java`, `broker/OrderDto.java`, `broker/CreateOrderRequest.java` |
| Repository und Pageable | `broker/OrderRepository.java`, `broker/PageResponse.java` |
| Fehlerformat (404, 400) | `broker/NotFoundException.java`, `broker/ApiExceptionHandler.java` |
| Security-Filter | `security/SecurityConfig.java` |
| Benutzer und Passwort-Hash | `security/AppUser.java`, `security/DbUserDetailsService.java` |
| Beispieldaten | `broker/DemoData.java` (Passwörter aus `.env`) |
| Drei Aufrufe beweisen die Sperre | `http/broker.http`, `BrokerApiTests.java` |
| Test ohne Spring | `OrderServiceTests.java` (Mocks über den Konstruktor) |
| ADRs und Anforderungen | `docs/adr/`, `docs/anforderungen/` |

Java-Dateien liegen unter `backend/src/main/java/com/example/hello/`.

Zugänge nach dem Start (Passwörter aus eurer `.env`):

| Rolle | E-Mail |
| --- | --- |
| Admin | `admin@broker.local` |
| Kundin | `anna@example.org` |

Die Beispieldaten werden nur beim ersten Start angelegt. Wer die Passwörter in
der `.env` ändert, muss die Datenbank neu anlegen: `docker-compose down -v`.

Für `http/broker.http`: `http/http-client.private.env.json.example` nach
`http/http-client.private.env.json` kopieren und die Passwörter aus der `.env`
eintragen.

## Beispiel aus Vorlesung 5: externe API und Tests

Der Broker zeigt Preise auch in anderen Währungen. Die Kurse kommen von der
kostenlosen [Frankfurter-API](https://frankfurter.dev) (EZB-Kurse, kein Key).
Fällt sie aus oder ist sie langsam, antwortet der Broker trotzdem, nur ohne
umgerechneten Preis.

```bash
curl "http://localhost/api/instruments/SAP/quote?currency=USD"
```

| Thema | Datei |
| --- | --- |
| Fremde API als Interface (wie Feign, ohne Spring Cloud) | `exchangerate/FrankfurterClient.java` |
| Antwortformat der fremden API | `exchangerate/FrankfurterRates.java` |
| Spring baut den Client | `exchangerate/HttpClientConfig.java` |
| Adresse und Timeouts | `application.properties` (`spring.http.serviceclient.frankfurter.*`) |
| Fehler abfangen, Fallback | `exchangerate/ExchangeRateService.java` |
| Fachlogik (Umrechnen, Runden, Prüfen) | `broker/QuoteService.java` |
| Endpunkt | `broker/InstrumentController.java` (`/{symbol}/quote`) |
| Unit-Tests mit Mockito, je Akzeptanzkriterium | `QuoteServiceTests.java`, `ExchangeRateServiceTests.java` |
| Integrationstest mit Fake-API (ok, 500, zu langsam) | `QuoteApiTests.java`, `FakeFrankfurterApi.java` |
| Test Coverage | `pom.xml` (JaCoCo), `./mvnw verify` |
| Anforderung und ADR | `docs/anforderungen/0002-...`, `docs/adr/0003-...` |
| Aufrufe zum Ausprobieren | `http/broker.http`, Nr. 15 bis 18 |
| Die fremde API direkt aufrufen (was der Client abschickt) | `http/frankfurter.http` |

**API-Ausfall vorführen:** In der `.env` `FX_API_URL=http://nirgendwo.invalid`
setzen und `docker-compose up -d --wait` (ganzer Stack, sonst kennt nginx das neue
Backend nicht). Danach liefert `/quote` 200 mit `rateAvailable: false`.

### Demo: Code kaputt machen, Test wird rot

Jede Stelle ist im Code mit `DEMO n` markiert. Eine Zeile umschalten, Tests
laufen lassen (IntelliJ: Rechtsklick auf `src/test/java` → Run Tests, oder
`./mvnw test`), danach zurückdrehen.

| Nr. | Wo | Was ändern | Was rot wird | Botschaft |
| --- | --- | --- | --- | --- |
| 1 | `ExchangeRateService` | `return Optional.empty();` aus-, `throw e;` einkommentieren | `QuoteApiTests` (500, zu langsam), `ExchangeRateServiceTests` | Ohne Fallback reißt die fremde API den Shop mit (H2) |
| 2 | `QuoteService.convert` | `setScale`-Zeile auskommentieren | nur `QuoteServiceTests` AK1 | Der Integrationstest merkt es nicht (231.40 × 1.1 ist zufällig glatt). Erst der Unit-Test mit krummem Kurs findet den Fehler |
| 3 | `QuoteService.normalizeCurrency` | `requireCurrencyCode(code);` auskommentieren | 5 × AK3 (parametrisiert) und `quote_invalidCurrency_is400` | Ein Testfall pro ungültiger Eingabe, jeder einzeln im Bericht |
| 4 | `src/test/resources/application.properties` | `read-timeout` auskommentieren | `quote_apiTooSlow_givesUpAfterTimeout` | Ohne Timeout wartet der Shop, bis die API antwortet (hier 3 s) |

Live im Browser statt im Test: Demo 1 umschalten, `docker-compose up -d --build --wait`
mit `FX_API_URL=http://nirgendwo.invalid` in der `.env`, dann `/quote` aufrufen: 500 statt 200.

## Beispiel aus Vorlesung 6: Storno, Durchstich und Tests wie ein Nutzer

Kundinnen stornieren offene Orders, das Geld geht zurück aufs Konto. Daran zeigen
wir den ganzen Weg vom Knopf bis in die Datenbank und die drei Testarten.

**Neu anlegen:** Orders haben jetzt einen Status, Kunden ein Guthaben, und es gibt
einen zweiten Kunden (`ben@example.org`, gleiches Passwort wie Anna). Wer den Stack
schon vorher gestartet hatte: `docker-compose down -v`, dann neu starten.

### Der Durchstich: Storno vom Knopf bis in die Datenbank

| Nr. | Station | Datei |
| --- | --- | --- |
| 1 | Knopf „Stornieren“ | `frontend/src/app/app.html` |
| 2 | Klick-Methode in der Komponente | `frontend/src/app/app.ts` → `cancel(order)` |
| 3 | HTTP-Aufruf `PATCH /api/orders/{id}` | `frontend/src/app/broker-api.service.ts` → `cancel(id)` |
| 4 | Anmeldedaten an jeden Request | `frontend/src/app/auth.interceptor.ts` |
| 5 | nginx leitet `/api/` an das Backend | `frontend/nginx.conf` |
| 6 | Türsteher: angemeldet? | `security/SecurityConfig.java` |
| 7 | Controller: HTTP → Java, wer ist angemeldet (`Principal`) | `broker/OrderController.java` → `changeStatus` |
| 8 | Service: eigene Order? offen? Geld zurück, alles in einer Transaktion | `broker/OrderService.java` → `cancel` |
| 9 | Regel „nur offene Orders“ | `broker/Order.java` → `cancel()` |
| 10 | Repository und SQL (`UPDATE orders …`, `UPDATE app_user …`) | `OrderRepository`, `AppUserRepository`, im Log: `docker-compose logs -f backend` |
| 11 | Fehler als Problem Details (409, 404) | `broker/ApiExceptionHandler.java` |
| 12 | Antwort im UI: Meldung, neuer Status | `app.ts` → `showError`, `reload` |

### Drei Testarten für dieselbe Anforderung

| Testart | Datei | Was er beweist |
| --- | --- | --- |
| Unit-Test, ohne Spring | `OrderTests.java` | Regel „nur offene Orders“ in der Entity |
| Integrationstest, ganze App mit H2 | `OrderCancelApiTests.java` | Storno, 409, **Ben bekommt 404 für Annas Order** (R1), 401 |
| Transaktion | `OrderCancelTransactionTests.java` | Absturz nach der Gutschrift: alles zurückgerollt |
| Gegenbeispiel: Controller-Test mit Mock | `OrderControllerMockTests.java` | nur, dass der Controller aus einer Exception 404 macht |
| Komponententest Angular | `frontend/src/app/app.spec.ts` | Klick schickt PATCH, Fehlermeldung aus `detail` |
| End-to-End im Browser (Playwright) | `e2e/tests/*.spec.ts` | was die Kundin sieht: Meldung, Status, Guthaben |

Anforderung mit Akzeptanzkriterien und Zuordnung zu den Tests:
`docs/anforderungen/0003-order-stornieren.md`, Entscheidung: `docs/adr/0004-...`.
Aufrufe zum Ausprobieren: `http/broker.http`, Nr. 19 bis 25.

### End-to-End-Tests starten

Der Stack muss laufen (`docker-compose up -d --build --wait`), die `.env` muss da sein.
Node.js 22 oder neuer.

```bash
cd e2e
npm install
npx playwright install chromium   # einmal: lädt den Browser
npx playwright test               # alle Tests, Ergebnis in der Konsole
npx playwright test --ui          # Oberfläche: Schritte ansehen, Zeitreise durch den Test
npx playwright show-report        # HTML-Bericht, bei Fehlern mit Screenshot und Trace
npx playwright codegen localhost  # klicken und Testcode mitschreiben lassen
```

Ohne Node auf dem Rechner, im Container (aus dem Projektordner):
`docker run --rm --network host --ipc=host -v "$PWD":/w -w /w/e2e mcr.microsoft.com/playwright:v1.66.0-noble npx playwright test`.
Die Oberfläche geht auch so: ans Ende `--ui-host=0.0.0.0 --ui-port=9323` hängen und <http://localhost:9323> im Browser öffnen.

### Demo: Code kaputt machen, Test wird rot

| Nr. | Wo | Was ändern | Was rot wird | Botschaft |
| --- | --- | --- | --- | --- |
| 5 | `OrderService.ownOrder` | Zeile mit `.filter(...)` auskommentieren | 2 × `OrderCancelApiTests` (Ben → 404). `OrderControllerMockTests` bleibt **grün** | Ein Mock-Test beweist keine Eigentümer-Prüfung. Für R1 zählt der Test mit echtem Service und zweitem Kunden |
| 6 | `OrderService.cancel` | `@Transactional` auskommentieren | `OrderCancelTransactionTests` | Ohne Transaktion: Geld gutgeschrieben, Order noch offen, Kundin kann zweimal stornieren |
| 7 | `frontend/src/app/app.html` | Knopftext „Stornieren“ in „Storno“ ändern, `docker-compose up -d --build --wait frontend` | `stornieren.spec.ts` (beide) | Der E2E-Test sucht den Knopf wie ein Mensch, über seinen Text |

## Corporate TLS interception

If your network re-signs HTTPS, Maven Central arrives with your proxy CA's
certificate and the backend build fails with `PKIX path building failed`. Export
your root CA into `backend/docker/certs/` as `.pem` — the `Dockerfile` imports
everything found there into the JVM truststore before Maven runs, and copies that
truststore into the runtime image so calls to external APIs work too.

The directory is committed empty and `*.pem` is gitignored, so on an unproxied
network this is a no-op with full certificate verification. Never commit a
corporate root CA. The frontend needs no equivalent: npm is not intercepted.
