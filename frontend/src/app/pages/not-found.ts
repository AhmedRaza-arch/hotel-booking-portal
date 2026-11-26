import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { EmptyState } from '../shared/empty-state';

@Component({
  selector: 'app-not-found',
  imports: [RouterLink, EmptyState],
  template: `
    <div class="container" style="padding-top:3rem">
      <app-empty-state title="Page not found" glyph="🧭" message="The page you are looking for does not exist or has moved.">
        <a routerLink="/" class="btn btn-primary">Back to home</a>
      </app-empty-state>
    </div>
  `,
})
export class NotFound {}
