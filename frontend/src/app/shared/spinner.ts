import { Component, input } from '@angular/core';

@Component({
  selector: 'app-spinner',
  template: `<div class="wrap" role="status" aria-live="polite"><span class="ring"></span><span>{{ label() }}</span></div>`,
  styles: `
    .wrap { display: flex; align-items: center; justify-content: center; gap: .8rem; padding: 2.5rem 1rem; color: var(--muted); }
    .ring { width: 26px; height: 26px; border-radius: 50%; border: 3px solid var(--line); border-top-color: var(--gold); animation: spin .8s linear infinite; }
  `,
})
export class Spinner {
  readonly label = input('Loading…');
}
