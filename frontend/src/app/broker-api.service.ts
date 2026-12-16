import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { Account, Instrument, Order, PageResponse } from './models';

/**
 * Alle HTTP-Aufrufe an unser Backend. Achtung, Namensfalle: Das hier ist ein ANGULAR-Service
 * im Browser. Der Spring-Service (OrderService.java) läuft auf dem Server.
 * Dazwischen liegen HTTP und nginx.
 *
 * Relative URLs (/api/...): nginx leitet sie an das Backend weiter, kein Port 8080, kein CORS.
 */
@Injectable({ providedIn: 'root' })
export class BrokerApiService {
  private readonly http = inject(HttpClient);

  /** Mit diesen Daten anmelden. Klappt der Aufruf, stimmen E-Mail und Passwort. */
  login(email: string, password: string): Observable<Account> {
    const headers = new HttpHeaders({ Authorization: 'Basic ' + btoa(email + ':' + password) });
    return this.http.get<Account>('/api/account', { headers });
  }

  account(): Observable<Account> {
    return this.http.get<Account>('/api/account');
  }

  instruments(): Observable<Instrument[]> {
    return this.http.get<PageResponse<Instrument>>('/api/instruments').pipe(map((page) => page.items));
  }

  myOrders(): Observable<Order[]> {
    return this.http.get<Order[]>('/api/orders');
  }

  buy(symbol: string, quantity: number): Observable<Order> {
    return this.http.post<Order>('/api/orders', { symbol, quantity });
  }

  /** Storno: PATCH /api/orders/{id} mit dem neuen Status. Station 3 im Durchstich. */
  cancel(id: number): Observable<Order> {
    return this.http.patch<Order>(`/api/orders/${id}`, { status: 'CANCELLED' });
  }
}
