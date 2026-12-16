import { Injectable, signal } from '@angular/core';

/**
 * Merkt sich die Anmeldedaten im Speicher (nicht im localStorage).
 * Nach einem Neuladen der Seite ist man abgemeldet. Für das Beispiel reicht das.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  readonly basicToken = signal<string | null>(null);

  remember(email: string, password: string): void {
    this.basicToken.set('Basic ' + btoa(email + ':' + password));
  }

  forget(): void {
    this.basicToken.set(null);
  }
}
