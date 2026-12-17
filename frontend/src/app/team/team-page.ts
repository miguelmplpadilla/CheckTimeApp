import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { Observable, concatMap, of } from 'rxjs';
import { Avatar } from '../shared/avatar';
import { Employee, MAX_PHOTO_BYTES, PHOTO_TYPES, TeamService } from './team.service';

/** Cambio pendiente de la foto mientras se edita el perfil. */
type PhotoChange = { kind: 'none' } | { kind: 'new'; file: File; preview: string } | { kind: 'remove' };

@Component({
  selector: 'app-team-page',
  imports: [Avatar],
  templateUrl: './team-page.html',
  styleUrl: './team-page.scss',
})
export class TeamPage implements OnInit {
  private readonly team = inject(TeamService);

  protected readonly me = signal<Employee | null>(null);
  protected readonly colleagues = signal<Employee[]>([]);
  protected readonly loadError = signal<string | null>(null);

  protected readonly editing = signal(false);
  protected readonly saving = signal(false);
  protected readonly formError = signal<string | null>(null);
  protected readonly firstName = signal('');
  protected readonly lastName = signal('');
  protected readonly jobTitle = signal('');
  protected readonly photo = signal<PhotoChange>({ kind: 'none' });

  protected readonly fullName = computed(() => {
    const m = this.me();
    return m ? `${m.firstName} ${m.lastName}`.trim() : '';
  });

  /** Foto que se ve en el formulario: la nueva elegida, ninguna si se va a quitar, o la actual. */
  protected readonly previewPhoto = computed(() => {
    const change = this.photo();
    if (change.kind === 'new') return change.preview;
    if (change.kind === 'remove') return null;
    return this.me()?.photoUrl ?? null;
  });

  constructor() {
    inject(DestroyRef).onDestroy(() => this.revokePreview());
  }

  ngOnInit(): void {
    this.team.me().subscribe({
      next: (me) => this.me.set(me),
      error: () => this.loadError.set('No se puede conectar con el servidor. Comprueba que el backend está arrancado.'),
    });
    this.team.colleagues().subscribe({
      next: (list) => this.colleagues.set(list),
      error: () => this.loadError.set('No se puede conectar con el servidor. Comprueba que el backend está arrancado.'),
    });
  }

  protected startEditing(): void {
    const m = this.me();
    this.firstName.set(m?.firstName ?? '');
    this.lastName.set(m?.lastName ?? '');
    this.jobTitle.set(m?.jobTitle ?? '');
    this.setPhotoChange({ kind: 'none' });
    this.formError.set(null);
    this.editing.set(true);
  }

  protected cancel(): void {
    this.setPhotoChange({ kind: 'none' });
    this.editing.set(false);
  }

  protected onFileChosen(input: HTMLInputElement): void {
    const file = input.files?.[0];
    input.value = '';
    if (!file) return;
    if (!PHOTO_TYPES.includes(file.type)) {
      this.formError.set('La imagen tiene que ser JPG, PNG, WebP o GIF');
      return;
    }
    if (file.size > MAX_PHOTO_BYTES) {
      this.formError.set('La imagen no puede superar 1 MB');
      return;
    }
    this.formError.set(null);
    this.setPhotoChange({ kind: 'new', file, preview: URL.createObjectURL(file) });
  }

  protected removePhoto(): void {
    this.setPhotoChange({ kind: 'remove' });
  }

  protected save(): void {
    const firstName = this.firstName().trim();
    const lastName = this.lastName().trim();
    if (!firstName || !lastName) {
      this.formError.set('El nombre y los apellidos son obligatorios');
      return;
    }
    const change = this.photo();
    const photoStep = (): Observable<Employee | null> =>
      change.kind === 'new' ? this.team.setMyPhoto(change.file)
        : change.kind === 'remove' ? this.team.removeMyPhoto()
          : of(null);

    this.saving.set(true);
    this.team
      .updateMe({ firstName, lastName, jobTitle: this.jobTitle().trim() })
      .pipe(concatMap((updated) => photoStep().pipe(concatMap((withPhoto) => of(withPhoto ?? updated)))))
      .subscribe({
        next: (me) => {
          this.me.set(me);
          this.saving.set(false);
          this.cancel();
        },
        error: (err) => {
          this.saving.set(false);
          this.formError.set(err?.error?.detail ?? 'No se ha podido guardar el perfil');
        },
      });
  }

  protected nameOf(e: Employee): string {
    return `${e.firstName} ${e.lastName}`.trim();
  }

  private setPhotoChange(change: PhotoChange): void {
    this.revokePreview();
    this.photo.set(change);
  }

  private revokePreview(): void {
    const current = this.photo();
    if (current.kind === 'new') URL.revokeObjectURL(current.preview);
  }
}
