import { Component, computed, input } from '@angular/core';

const STYLES: Record<string, [string, string]> = {
  CONFIRMED: ['badge-ok', 'Confirmed'],
  CANCELLED: ['badge-neutral', 'Cancelled'],
  WAITING: ['badge-info', 'On the waitlist'],
  OFFERED: ['badge-warn', 'Offer waiting'],
  BOOKED: ['badge-ok', 'Booked'],
  EXPIRED: ['badge-err', 'Expired'],
  PENDING: ['badge-warn', 'Pending'],
  ACCEPTED: ['badge-ok', 'Accepted'],
  DECLINED: ['badge-neutral', 'Declined'],
};

@Component({
  selector: 'app-status-badge',
  template: `<span class="badge" [class]="'badge ' + style()">{{ label() }}</span>`,
})
export class StatusBadge {
  readonly status = input.required<string>();
  protected readonly style = computed(() => STYLES[this.status()]?.[0] ?? 'badge-neutral');
  protected readonly label = computed(() => STYLES[this.status()]?.[1] ?? this.status());
}
