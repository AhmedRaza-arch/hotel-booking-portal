import { Component, input } from '@angular/core';

@Component({
  selector: 'app-empty-state',
  template: `
    <div class="empty">
      <div class="glyph" aria-hidden="true">{{ glyph() }}</div>
      <h3>{{ title() }}</h3>
      <p class="muted">{{ message() }}</p>
      <ng-content />
    </div>
  `,
  styles: `
    .empty { text-align: center; padding: 3rem 1.25rem; background: var(--paper); border: 1px dashed #d6cfbf; border-radius: var(--radius); }
    .glyph { font-size: 2.4rem; margin-bottom: .4rem; }
    p { max-width: 46ch; margin-inline: auto; }
  `,
})
export class EmptyState {
  readonly title = input.required<string>();
  readonly message = input('');
  readonly glyph = input('🏨');
}
