import { Component, effect, inject, input, output, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { addDays, controlMessage, groupMessage, notInPast, stayDatesValidator, todayIso } from '../core/util';

export interface StayValue {
  location: string;
  checkIn: string;
  checkOut: string;
}

/** Destination + dates form shared by the home page, search results and hotel pages. Reactive form with validation. */
@Component({
  selector: 'app-stay-form',
  imports: [ReactiveFormsModule],
  template: `
    <form [formGroup]="form" (ngSubmit)="submit()" novalidate [class.compact]="!showLocation()">
      @if (showLocation()) {
        <div class="field loc-field">
          <label for="sf-location">Destination</label>
          <input id="sf-location" formControlName="location" placeholder="City, state or hotel" autocomplete="off" maxlength="80" />
        </div>
      }
      <div class="field">
        <label for="sf-in">Check-in</label>
        <input id="sf-in" type="date" formControlName="checkIn" [min]="today" [class.invalid]="showError() && form.controls.checkIn.invalid" />
      </div>
      <div class="field">
        <label for="sf-out">Check-out</label>
        <input id="sf-out" type="date" formControlName="checkOut" [min]="minCheckOut()" />
      </div>
      <button type="submit" class="btn btn-gold submit">{{ submitLabel() }}</button>
      @if (message(); as msg) {
        <div class="error full" role="alert">{{ msg }}</div>
      }
    </form>
  `,
  styles: `
    form { display: grid; grid-template-columns: 1.4fr 1fr 1fr auto; gap: .9rem; align-items: end; }
    form.compact { grid-template-columns: 1fr 1fr; }
    form.compact .submit { grid-column: 1 / -1; }
    .full { grid-column: 1 / -1; }
    .error { color: var(--err); font-size: .85rem; font-weight: 500; }
    @media (max-width: 860px) { form { grid-template-columns: 1fr 1fr; } .submit { grid-column: 1 / -1; } .loc-field { grid-column: 1 / -1; } }
  `,
})
export class StayForm {
  private readonly fb = inject(FormBuilder).nonNullable;

  readonly showLocation = input(true);
  readonly requireDates = input(false);
  readonly submitLabel = input('Search');
  readonly initial = input<Partial<StayValue>>({});
  readonly submitted = output<StayValue>();

  protected readonly today = todayIso();
  private readonly attempted = signal(false);

  protected readonly form = this.fb.group(
    {
      location: this.fb.control(''),
      checkIn: this.fb.control('', notInPast),
      checkOut: this.fb.control(''),
    },
    { validators: stayDatesValidator(false) },
  );

  constructor() {
    // Keep the form in sync when the page's query params change, without wiping what the user typed otherwise.
    effect(() => {
      const v = this.initial();
      this.form.patchValue({ location: v.location ?? '', checkIn: v.checkIn ?? '', checkOut: v.checkOut ?? '' }, { emitEvent: false });
    });
    effect(() => {
      this.form.setValidators(stayDatesValidator(this.requireDates()));
      this.form.updateValueAndValidity({ emitEvent: false });
    });
    // Picking a check-in on/after the current check-out moves check-out to the next day.
    this.form.controls.checkIn.valueChanges.subscribe((ci) => {
      const co = this.form.controls.checkOut.value;
      if (ci && (!co || co <= ci)) this.form.controls.checkOut.setValue(addDays(ci, 1));
    });
  }

  protected minCheckOut(): string {
    const ci = this.form.controls.checkIn.value;
    return ci ? addDays(ci, 1) : addDays(this.today, 1);
  }

  protected showError(): boolean {
    return this.attempted();
  }

  protected message(): string | null {
    if (!this.attempted()) return null;
    return controlMessage(this.form.controls.checkIn, 'Check-in') ?? groupMessage(this.form, true);
  }

  protected submit(): void {
    this.attempted.set(true);
    this.form.controls.checkIn.markAsTouched();
    if (this.form.invalid) return;
    this.submitted.emit(this.form.getRawValue());
  }
}
