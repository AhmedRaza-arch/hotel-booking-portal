import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { Footer } from './shared/footer';
import { Header } from './shared/header';
import { ToastHost } from './shared/toast-host';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, Header, Footer, ToastHost],
  template: `
    <a class="skip" href="#content">Skip to content</a>
    <app-header />
    <main id="content" tabindex="-1"><router-outlet /></main>
    <app-footer />
    <app-toast-host />
  `,
  styles: `
    .skip { position: absolute; left: -999px; top: 0; background: var(--gold); color: #fff; padding: .6rem 1rem; z-index: 200; }
    .skip:focus { left: 0; }
    main { min-height: 60vh; outline: none; }
  `,
})
export class App {}
