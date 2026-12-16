import { registerLocaleData } from '@angular/common';
import localeDe from '@angular/common/locales/de';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { App } from './app';
import { authInterceptor } from './auth.interceptor';

/** Komponententest: kein Backend, kein Browser. Die HTTP-Antworten geben wir selbst vor. */
describe('App', () => {
  let fixture: ComponentFixture<App>;
  let http: HttpTestingController;

  beforeAll(() => registerLocaleData(localeDe));

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideHttpClient(withInterceptors([authInterceptor])), provideHttpClientTesting()],
    }).compileComponents();
    fixture = TestBed.createComponent(App);
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  });

  afterEach(() => http.verify());

  const text = () => (fixture.nativeElement as HTMLElement).textContent ?? '';
  const click = (label: string) =>
    [...(fixture.nativeElement as HTMLElement).querySelectorAll('button')]
      .find((b) => b.textContent?.trim() === label)!
      .click();

  function loginAsAnnaWithOneOpenOrder(): void {
    const form = fixture.nativeElement.querySelector('form') as HTMLFormElement;
    (form.querySelector('[name=email]') as HTMLInputElement).value = 'anna@example.org';
    (form.querySelector('[name=password]') as HTMLInputElement).value = 'geheim';
    form.dispatchEvent(new Event('submit'));
    http.expectOne('/api/account').flush({ email: 'anna@example.org', balance: 10000 });
    http.expectOne('/api/account').flush({ email: 'anna@example.org', balance: 10000 });
    http.expectOne('/api/instruments').flush({ items: [], totalItems: 0 });
    http.expectOne('/api/orders').flush([{ id: 7, symbol: 'SAP', quantity: 2, price: 231.4, status: 'OPEN' }]);
    fixture.detectChanges();
  }

  it('zeigt ohne Anmeldung das Login-Formular', () => {
    expect(text()).toContain('Anmelden');
  });

  it('schickt beim Storno PATCH mit Status CANCELLED und Anmeldedaten', () => {
    loginAsAnnaWithOneOpenOrder();

    click('Stornieren');

    const req = http.expectOne('/api/orders/7');
    expect(req.request.method).toBe('PATCH');
    expect(req.request.body).toEqual({ status: 'CANCELLED' });
    expect(req.request.headers.get('Authorization')).toMatch(/^Basic /);
    req.flush({ id: 7, symbol: 'SAP', quantity: 2, price: 231.4, status: 'CANCELLED' });
    http.match(() => true).forEach((r) => r.flush(r.request.url === '/api/orders' ? [] : {}));
  });

  it('zeigt die Meldung aus Problem Details, wenn das Backend ablehnt', () => {
    loginAsAnnaWithOneOpenOrder();

    click('Stornieren');
    http.expectOne('/api/orders/7').flush(
      { status: 409, detail: 'Order 7 ist schon ausgeführt und lässt sich nicht mehr stornieren.' },
      { status: 409, statusText: 'Conflict' },
    );
    http.match(() => true).forEach((r) => r.flush(r.request.url === '/api/orders' ? [] : {}));
    fixture.detectChanges();

    expect(text()).toContain('schon ausgeführt');
  });
});
