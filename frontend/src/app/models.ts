// So sehen die Antworten des Backends aus (die DTOs aus Spring, hier als TypeScript-Typen).

export type OrderStatus = 'OPEN' | 'EXECUTED' | 'CANCELLED';

export interface Order {
  id: number;
  symbol: string;
  quantity: number;
  price: number;
  status: OrderStatus;
}

export interface Instrument {
  symbol: string;
  name: string;
  price: number;
}

export interface Account {
  email: string;
  balance: number;
}

export interface PageResponse<T> {
  items: T[];
  totalItems: number;
}
