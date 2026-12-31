import { Injectable, signal } from '@angular/core';

export type SupportedLocale = 'en' | 'fr' | 'ar';
export type TextDirection = 'ltr' | 'rtl';

@Injectable({
  providedIn: 'root'
})
export class DirectionalityService {
  private readonly currentLocaleSignal = signal<SupportedLocale>('en');
  private readonly directionSignal = signal<TextDirection>('ltr');

  readonly currentLocale = this.currentLocaleSignal.asReadonly();
  readonly direction = this.directionSignal.asReadonly();

  constructor() {
    this.setLocale('en');
  }

  setLocale(locale: SupportedLocale): void {
    this.currentLocaleSignal.set(locale);
    const dir: TextDirection = locale === 'ar' ? 'rtl' : 'ltr';
    this.directionSignal.set(dir);

    if (typeof document !== 'undefined') {
      document.documentElement.setAttribute('lang', locale);
      document.documentElement.setAttribute('dir', dir);
    }
  }
}
