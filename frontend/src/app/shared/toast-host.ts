import { Component, inject } from '@angular/core';
import { Toasts } from '../core/toast';

@Component({
  selector: 'app-toast-host',
  template: `
    <div class="host" aria-live="polite" aria-atomic="false">
      @for (m of toasts.messages(); track m.id) {
        <div class="toast" [class]="m.kind" role="status">
          <span>{{ m.text }}</span>
          <button type="button" aria-label="Dismiss message" (click)="toasts.dismiss(m.id)">×</button>
        </div>
      }
    </div>
  `,
  styles: `
    .host { position: fixed; right: 1.25rem; bottom: 1.25rem; display: flex; flex-direction: column; gap: .6rem; z-index: 100; max-width: min(380px, calc(100vw - 2.5rem)); }
    .toast { display: flex; gap: .8rem; justify-content: space-between; align-items: center; padding: .85rem 1.1rem; border-radius: 12px; color: #fff; box-shadow: var(--shadow-lg); animation: rise .25s ease both; background: var(--navy); }
    .toast.success { background: var(--ok); }
    .toast.error { background: var(--err); }
    button { background: none; border: 0; color: inherit; font-size: 1.3rem; cursor: pointer; line-height: 1; }
  `,
})
export class ToastHost {
  protected readonly toasts = inject(Toasts);
}
