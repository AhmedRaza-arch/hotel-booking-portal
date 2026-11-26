import { Component, input } from '@angular/core';

/** Inline message box. Errors use role="alert" so screen readers announce them immediately. */
@Component({
  selector: 'app-alert',
  template: `
    <div class="alert" [class]="'alert alert-' + kind()" [attr.role]="kind() === 'error' ? 'alert' : 'status'">
      <span aria-hidden="true">{{ icon() }}</span>
      <div>
        @if (title()) { <strong>{{ title() }}</strong> }
        <ng-content />
      </div>
    </div>
  `,
})
export class Alert {
  readonly kind = input<'error' | 'success' | 'info' | 'warning'>('info');
  readonly title = input('');
  protected icon() {
    return { error: '⚠', success: '✓', info: 'ℹ', warning: '⚠' }[this.kind()];
  }
}
