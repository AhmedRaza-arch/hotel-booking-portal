import { Component, computed, input } from '@angular/core';
import { formatMoney } from '../core/util';

export interface PriceLike {
  nights: number;
  pricePerNight: number;
  subtotal: number;
  taxRate: number;
  taxAmount: number;
  totalAmount: number;
  currency: string;
}

/** Transparent price breakdown. The numbers always come from the backend, never calculated here. */
@Component({
  selector: 'app-price-breakdown',
  template: `
    @let q = quote();
    <dl class="kv" aria-label="Price breakdown">
      <dt>{{ money(q.pricePerNight) }} × {{ q.nights }} {{ q.nights === 1 ? 'night' : 'nights' }}</dt>
      <dd>{{ money(q.subtotal) }}</dd>
      <dt>Taxes (GST {{ ratePercent() }}%)</dt>
      <dd>{{ money(q.taxAmount) }}</dd>
      <dt class="total">Total payable</dt>
      <dd class="total">{{ money(q.totalAmount) }}</dd>
    </dl>
  `,
})
export class PriceBreakdown {
  readonly quote = input.required<PriceLike>();
  protected readonly ratePercent = computed(() => Math.round(this.quote().taxRate * 10000) / 100);
  protected money(v: number): string {
    return formatMoney(v, this.quote().currency);
  }
}
