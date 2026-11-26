import { Injectable, signal } from '@angular/core';

export interface ToastMessage {
  id: number;
  text: string;
  kind: 'success' | 'info' | 'error';
}

/** Lightweight, non-blocking feedback (replaces browser alerts). */
@Injectable({ providedIn: 'root' })
export class Toasts {
  private nextId = 1;
  readonly messages = signal<ToastMessage[]>([]);

  show(text: string, kind: ToastMessage['kind'] = 'success', ms = 4500): void {
    const id = this.nextId++;
    this.messages.update((list) => [...list, { id, text, kind }]);
    setTimeout(() => this.dismiss(id), ms);
  }

  dismiss(id: number): void {
    this.messages.update((list) => list.filter((m) => m.id !== id));
  }
}
