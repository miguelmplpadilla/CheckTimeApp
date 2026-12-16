import { Component, computed, input } from '@angular/core';

const COLORS = ['#1a73e8', '#d93025', '#1e8e3e', '#f29900', '#9334e6', '#e52592', '#12b5cb', '#e8710a'];

/** Foto de perfil, o las iniciales sobre un color si no hay foto. */
@Component({
  selector: 'app-avatar',
  template: `
    @if (src()) {
      <img [src]="src()" [alt]="'Foto de ' + name()" />
    } @else {
      <span class="initials" [style.background]="color()" aria-hidden="true">{{ initials() }}</span>
    }
  `,
  styles: `
    :host {
      display: inline-block;
      width: var(--avatar-size, 40px);
      height: var(--avatar-size, 40px);
      flex-shrink: 0;
      border-radius: 50%;
      overflow: hidden;
    }
    img { width: 100%; height: 100%; object-fit: cover; display: block; }
    .initials {
      width: 100%;
      height: 100%;
      display: grid;
      place-items: center;
      color: #fff;
      font-weight: 600;
      font-size: calc(var(--avatar-size, 40px) * 0.4);
      font-family: system-ui, sans-serif;
    }
  `,
})
export class Avatar {
  readonly src = input<string | null>(null);
  readonly name = input('');

  protected readonly initials = computed(() => {
    const parts = this.name().trim().split(/\s+/).filter(Boolean);
    if (parts.length === 0) return '?';
    return (parts[0][0] + (parts.length > 1 ? parts[1][0] : '')).toUpperCase();
  });

  protected readonly color = computed(() => {
    let hash = 0;
    for (const ch of this.name()) hash = (hash * 31 + ch.charCodeAt(0)) | 0;
    return COLORS[Math.abs(hash) % COLORS.length];
  });
}
