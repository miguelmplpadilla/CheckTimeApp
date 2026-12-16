import { Component, DestroyRef, inject, input, output, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Subject, catchError, debounceTime, distinctUntilChanged, map, of, switchMap } from 'rxjs';
import { HolidayService, Municipality } from './holiday.service';

/** Buscador de municipios con autocompletado. */
@Component({
  selector: 'app-municipality-picker',
  templateUrl: './municipality-picker.html',
  styleUrl: './municipality-picker.scss',
})
export class MunicipalityPicker {
  private readonly service = inject(HolidayService);

  readonly selected = input<Municipality | null>(null);
  readonly picked = output<Municipality>();

  protected readonly query = signal('');
  protected readonly results = signal<Municipality[]>([]);
  protected readonly open = signal(false);
  protected readonly highlighted = signal(0);
  /** La busqueda fallo (p. ej. el servidor no responde): no es lo mismo que "sin resultados". */
  protected readonly failed = signal(false);

  private readonly search$ = new Subject<string>();

  constructor() {
    this.search$
      .pipe(
        debounceTime(200),
        distinctUntilChanged(),
        switchMap((q) =>
          q.trim().length < 2
            ? of({ results: [] as Municipality[], failed: false })
            : this.service.searchMunicipalities(q).pipe(
                map((results) => ({ results, failed: false })),
                catchError(() => of({ results: [] as Municipality[], failed: true })),
              ),
        ),
        takeUntilDestroyed(inject(DestroyRef)),
      )
      .subscribe(({ results, failed }) => {
        this.results.set(results);
        this.failed.set(failed);
        this.highlighted.set(0);
        this.open.set(true);
      });
  }

  protected onInput(value: string): void {
    this.query.set(value);
    this.search$.next(value);
  }

  protected onKeydown(event: KeyboardEvent): void {
    const results = this.results();
    if (!this.open() || results.length === 0) return;
    if (event.key === 'ArrowDown') {
      event.preventDefault();
      this.highlighted.update((i) => Math.min(i + 1, results.length - 1));
    } else if (event.key === 'ArrowUp') {
      event.preventDefault();
      this.highlighted.update((i) => Math.max(i - 1, 0));
    } else if (event.key === 'Enter') {
      event.preventDefault();
      this.choose(results[this.highlighted()]);
    } else if (event.key === 'Escape') {
      this.open.set(false);
    }
  }

  protected choose(m: Municipality): void {
    this.picked.emit(m);
    this.query.set('');
    this.results.set([]);
    this.open.set(false);
    this.search$.next('');
  }

  /** Se retrasa para que el click en un resultado llegue antes de cerrar la lista. */
  protected onBlur(): void {
    setTimeout(() => this.open.set(false), 150);
  }
}
