import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, RouterOutlet } from '@angular/router';
import { DirectionalityService, SupportedLocale } from './core/i18n/directionality.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, RouterOutlet, RouterModule],
  templateUrl: './app.component.html',
  styleUrl: './app.component.css'
})
export class AppComponent {
  title = 'Matrixova';
  readonly i18n = inject(DirectionalityService);

  switchLanguage(locale: SupportedLocale): void {
    this.i18n.setLocale(locale);
  }
}
