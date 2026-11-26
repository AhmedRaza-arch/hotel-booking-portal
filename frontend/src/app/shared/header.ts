import { Component, signal } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';

@Component({
  selector: 'app-header',
  imports: [RouterLink, RouterLinkActive],
  template: `
    <header class="bar">
      <div class="container bar-inner">
        <a routerLink="/" class="brand" aria-label="Heritage Stays home">
          <span class="mark" aria-hidden="true">H</span>
          <span class="name">Heritage Stays</span>
        </a>
        <button class="burger" type="button" (click)="open.set(!open())" [attr.aria-expanded]="open()" aria-controls="main-nav" aria-label="Toggle navigation">
          <span></span><span></span><span></span>
        </button>
        <nav id="main-nav" [class.open]="open()" aria-label="Main">
          <a routerLink="/" routerLinkActive="active" [routerLinkActiveOptions]="{ exact: true }" (click)="open.set(false)">Discover</a>
          <a routerLink="/hotels" routerLinkActive="active" (click)="open.set(false)">All hotels</a>
          <a routerLink="/manage" routerLinkActive="active" (click)="open.set(false)">Manage booking</a>
          <a routerLink="/waitlist" routerLinkActive="active" (click)="open.set(false)">My waitlist</a>
        </nav>
      </div>
    </header>
  `,
  styles: `
    .bar { background: var(--navy); position: sticky; top: 0; z-index: 40; box-shadow: 0 2px 14px rgba(0,0,0,.18); }
    .bar-inner { display: flex; align-items: center; justify-content: space-between; min-height: 68px; position: relative; }
    .brand { display: flex; align-items: center; gap: .7rem; text-decoration: none; }
    .mark { width: 38px; height: 38px; border-radius: 10px; background: var(--gold); color: #fff; display: grid; place-items: center; font: 600 1.5rem var(--serif); }
    .name { font: 600 1.55rem var(--serif); color: #fff; letter-spacing: .02em; }
    nav { display: flex; gap: .35rem; }
    nav a { color: #d6dcea; text-decoration: none; padding: .55rem .95rem; border-radius: 999px; font-size: .92rem; font-weight: 500; transition: background .2s, color .2s; }
    nav a:hover { background: rgba(255,255,255,.08); color: #fff; }
    nav a.active { background: rgba(176,141,87,.22); color: #f1dcb0; }
    .burger { display: none; background: none; border: 0; padding: .6rem; cursor: pointer; }
    .burger span { display: block; width: 24px; height: 2px; background: #fff; margin: 5px 0; }
    @media (max-width: 800px) {
      .burger { display: block; }
      nav { display: none; position: absolute; top: 68px; left: -1.25rem; right: -1.25rem; flex-direction: column; background: var(--navy); padding: .75rem 1.25rem 1.25rem; border-top: 1px solid rgba(255,255,255,.1); }
      nav.open { display: flex; }
      nav a { padding: .8rem 1rem; }
    }
  `,
})
export class Header {
  protected readonly open = signal(false);
}
