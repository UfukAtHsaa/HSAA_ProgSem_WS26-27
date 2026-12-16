import { CurrencyPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { AuthService } from './auth.service';
import { BrokerApiService } from './broker-api.service';
import { Account, Instrument, Order, OrderStatus } from './models';

@Component({
  imports: [CurrencyPipe],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {
  private readonly api = inject(BrokerApiService);
  private readonly auth = inject(AuthService);

  protected readonly account = signal<Account | null>(null);
  protected readonly instruments = signal<Instrument[]>([]);
  protected readonly orders = signal<Order[]>([]);
  protected readonly message = signal<string | null>(null);
  protected readonly error = signal<string | null>(null);

  protected readonly statusLabel: Record<OrderStatus, string> = {
    OPEN: 'offen',
    EXECUTED: 'ausgeführt',
    CANCELLED: 'storniert',
  };

  protected login(email: string, password: string): void {
    this.error.set(null);
    this.api.login(email, password).subscribe({
      next: (account) => {
        this.auth.remember(email, password);
        this.account.set(account);
        this.reload();
      },
      error: () => this.error.set('Anmeldung fehlgeschlagen. E-Mail oder Passwort falsch.'),
    });
  }

  protected logout(): void {
    this.auth.forget();
    this.account.set(null);
    this.orders.set([]);
    this.message.set(null);
    this.error.set(null);
  }

  protected buy(symbol: string, quantity: number): void {
    this.clearMessages();
    this.api.buy(symbol, quantity).subscribe({
      next: (order) => {
        this.message.set(`Order ${order.id} aufgegeben: ${order.quantity} × ${order.symbol}.`);
        this.reload();
      },
      error: (e) => this.showError(e),
    });
  }

  /** Station 2 im Durchstich: Der Klick auf "Stornieren" landet hier. */
  protected cancel(order: Order): void {
    this.clearMessages();
    this.api.cancel(order.id).subscribe({
      next: () => {
        this.message.set(`Order ${order.id} storniert. Das Geld ist zurück auf deinem Konto.`);
        this.reload();
      },
      error: (e) => {
        this.showError(e);
        this.reload(); // Die Seite war veraltet: neu laden, damit der echte Status zu sehen ist.
      },
    });
  }

  private reload(): void {
    this.api.account().subscribe((account) => this.account.set(account));
    this.api.instruments().subscribe((list) => this.instruments.set(list));
    this.api.myOrders().subscribe((list) => this.orders.set(list));
  }

  /** Das Backend schickt Fehler als Problem Details. Den Text für den Kunden liefert "detail". */
  private showError(e: HttpErrorResponse): void {
    this.error.set(e.error?.detail ?? 'Das hat nicht geklappt. Bitte später noch einmal versuchen.');
  }

  private clearMessages(): void {
    this.message.set(null);
    this.error.set(null);
  }
}
