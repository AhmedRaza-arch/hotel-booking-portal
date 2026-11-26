import { ComponentFixture, TestBed } from '@angular/core/testing';
import { addDays, todayIso } from '../core/util';
import { StayForm, StayValue } from './stay-form';

describe('StayForm', () => {
  let fixture: ComponentFixture<StayForm>;
  let emitted: StayValue[];
  const el = () => fixture.nativeElement as HTMLElement;
  const set = (id: string, value: string) => {
    const input = el().querySelector<HTMLInputElement>('#' + id)!;
    input.value = value;
    input.dispatchEvent(new Event('input'));
  };
  const submit = () => {
    el().querySelector('form')!.dispatchEvent(new Event('submit'));
    fixture.detectChanges();
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [StayForm] }).compileComponents();
    fixture = TestBed.createComponent(StayForm);
    emitted = [];
    fixture.componentInstance.submitted.subscribe((v) => emitted.push(v));
    fixture.detectChanges();
  });

  it('submits a destination-only search (dates are optional when browsing)', () => {
    set('sf-location', 'Goa');
    submit();
    expect(emitted).toEqual([{ location: 'Goa', checkIn: '', checkOut: '' }]);
  });

  it('blocks a check-in date in the past and explains why', () => {
    set('sf-in', addDays(todayIso(), -3));
    set('sf-out', addDays(todayIso(), 2));
    submit();
    expect(emitted).toHaveLength(0);
    expect(el().textContent).toContain('Check-in date cannot be in the past');
  });

  it('moves check-out to the next day when check-in is changed to a later date', () => {
    const ci = addDays(todayIso(), 5);
    set('sf-in', ci);
    expect(el().querySelector<HTMLInputElement>('#sf-out')!.value).toBe(addDays(ci, 1));
    const later = addDays(todayIso(), 9);
    set('sf-in', later);
    expect(el().querySelector<HTMLInputElement>('#sf-out')!.value).toBe(addDays(later, 1));
  });

  it('emits valid dates unchanged', () => {
    const ci = addDays(todayIso(), 4);
    const co = addDays(todayIso(), 7);
    set('sf-in', ci);
    set('sf-out', co);
    submit();
    expect(emitted[0]).toMatchObject({ checkIn: ci, checkOut: co });
  });
});
