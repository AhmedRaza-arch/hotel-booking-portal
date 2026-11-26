import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-footer',
  imports: [RouterLink],
  template: `
    <footer>
      <div class="container cols">
        <div>
          <div class="brand">Heritage Stays</div>
          <p class="small">Handpicked hotels across India. Fully booked? Join the cancellation waitlist and we will offer you a room the moment one opens up.</p>
        </div>
        <div>
          <h4>Explore</h4>
          <a routerLink="/hotels">All hotels</a>
          <a routerLink="/manage">Manage a booking</a>
          <a routerLink="/waitlist">Check my waitlist</a>
        </div>
        <div>
          <h4>About this project</h4>
          <p class="small">A full-stack internship assignment: Angular, Spring Boot and MySQL. Payments are intentionally not part of the scope.</p>
        </div>
      </div>
    </footer>
  `,
  styles: `
    footer { background: var(--navy); color: #cfd6e4; padding: 3rem 0 2.5rem; margin-top: 4rem; }
    .cols { display: grid; grid-template-columns: 2fr 1fr 1.4fr; gap: 2.5rem; }
    .brand { font: 600 1.6rem var(--serif); color: #fff; margin-bottom: .5rem; }
    h4 { color: #fff; font-size: 1.1rem; }
    a { display: block; color: #cfd6e4; text-decoration: none; padding: .15rem 0; }
    a:hover { color: #f1dcb0; }
    p { color: #aab4c8; }
    @media (max-width: 800px) { .cols { grid-template-columns: 1fr; gap: 1.5rem; } }
  `,
})
export class Footer {}
