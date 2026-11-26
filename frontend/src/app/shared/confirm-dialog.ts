import { Component, ElementRef, effect, input, output, viewChild } from '@angular/core';

/** Accessible confirmation modal built on the native <dialog> element (focus trap + Esc handled by the browser). */
@Component({
  selector: 'app-confirm-dialog',
  template: `
    <dialog #dlg (cancel)="$event.preventDefault(); dismissed.emit()" (click)="onBackdrop($event)" [attr.aria-labelledby]="'dlg-title'">
      <div class="body">
        <h3 id="dlg-title">{{ title() }}</h3>
        <p class="muted">{{ message() }}</p>
        <div class="actions">
          <button type="button" class="btn btn-ghost" (click)="dismissed.emit()" [disabled]="busy()">{{ cancelLabel() }}</button>
          <button type="button" class="btn" [class.btn-danger]="danger()" [class.btn-primary]="!danger()"
                  (click)="confirmed.emit()" [disabled]="busy()">{{ busy() ? 'Please wait…' : confirmLabel() }}</button>
        </div>
      </div>
    </dialog>
  `,
  styles: `
    dialog { border: 0; border-radius: var(--radius); padding: 0; width: min(480px, calc(100vw - 2rem)); box-shadow: var(--shadow-lg); }
    dialog::backdrop { background: rgba(15, 27, 45, .55); }
    .body { padding: 1.75rem; }
    .actions { display: flex; justify-content: flex-end; gap: .6rem; margin-top: 1.5rem; flex-wrap: wrap; }
  `,
})
export class ConfirmDialog {
  readonly open = input(false);
  readonly title = input.required<string>();
  readonly message = input('');
  readonly confirmLabel = input('Confirm');
  readonly cancelLabel = input('Go back');
  readonly danger = input(false);
  readonly busy = input(false);
  readonly confirmed = output<void>();
  readonly dismissed = output<void>();

  private readonly dlg = viewChild.required<ElementRef<HTMLDialogElement>>('dlg');

  constructor() {
    effect(() => {
      const el = this.dlg().nativeElement;
      if (this.open()) {
        if (!el.open && typeof el.showModal === 'function') el.showModal();
      } else if (el.open && typeof el.close === 'function') {
        el.close();
      }
    });
  }

  protected onBackdrop(event: MouseEvent): void {
    if (event.target === this.dlg().nativeElement && !this.busy()) this.dismissed.emit();
  }
}
