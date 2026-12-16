import { TestBed, ComponentFixture } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TeamPage } from './team-page';
import { Employee } from './team.service';

const ME: Employee = { id: 1, firstName: 'Miguel', lastName: 'Pérez López', jobTitle: 'Desarrollador', photoUrl: null };
const COLLEAGUES: Employee[] = [
  { id: 2, firstName: 'Lucía', lastName: 'Ferrer', jobTitle: 'Responsable de equipo', photoUrl: '/api/employees/2/photo?v=1' },
  { id: 3, firstName: 'Pablo', lastName: 'Ortega', jobTitle: '', photoUrl: null },
];

describe('TeamPage', () => {
  let fixture: ComponentFixture<TeamPage>;
  let http: HttpTestingController;
  const el = () => fixture.nativeElement as HTMLElement;
  const q = <T extends HTMLElement = HTMLElement>(sel: string) => el().querySelector<T>(sel);

  async function init(me: Employee = ME, colleagues: Employee[] = COLLEAGUES) {
    fixture = TestBed.createComponent(TeamPage);
    fixture.detectChanges();
    http.expectOne('/api/team/me').flush(me);
    http.expectOne('/api/team/colleagues').flush(colleagues);
    await fixture.whenStable();
  }

  function type(selector: string, value: string) {
    const input = q<HTMLInputElement>(selector)!;
    input.value = value;
    input.dispatchEvent(new Event('input'));
  }

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [TeamPage],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('muestra mi perfil a la izquierda y los compañeros con su puesto a la derecha', async () => {
    await init();
    expect(q('[data-testid="my-name"]')!.textContent).toBe('Miguel Pérez López');
    expect(q('[data-testid="my-job"]')!.textContent).toBe('Desarrollador');
    expect(q('[data-testid="edit-profile"]')).not.toBeNull();

    const items = el().querySelectorAll('[data-testid="colleagues"] li');
    expect(items.length).toBe(2);
    expect(items[0].textContent).toContain('Lucía Ferrer');
    expect(items[0].textContent).toContain('Responsable de equipo');
    expect(items[0].querySelector('img')!.getAttribute('src')).toBe('/api/employees/2/photo?v=1');
    // Sin foto: iniciales
    expect(items[1].querySelector('.initials')!.textContent).toBe('PO');
    expect(items[1].textContent).toContain('Sin puesto indicado');
  });

  it('edita nombre, apellidos y puesto', async () => {
    await init();
    q<HTMLButtonElement>('[data-testid="edit-profile"]')!.click();
    await fixture.whenStable();
    expect(q<HTMLInputElement>('#first-name')!.value).toBe('Miguel');

    type('#first-name', ' Miguel Ángel ');
    type('#job-title', 'Jefe de proyecto');
    q<HTMLFormElement>('[data-testid="profile-form"]')!.dispatchEvent(new Event('submit'));

    const put = http.expectOne('/api/team/me');
    expect(put.request.method).toBe('PUT');
    expect(put.request.body).toEqual({ firstName: 'Miguel Ángel', lastName: 'Pérez López', jobTitle: 'Jefe de proyecto' });
    put.flush({ ...ME, firstName: 'Miguel Ángel', jobTitle: 'Jefe de proyecto' });
    await fixture.whenStable();

    expect(q('[data-testid="profile-form"]')).toBeNull();
    expect(q('[data-testid="my-name"]')!.textContent).toBe('Miguel Ángel Pérez López');
    expect(q('[data-testid="my-job"]')!.textContent).toBe('Jefe de proyecto');
  });

  it('sube una foto de perfil al guardar', async () => {
    URL.createObjectURL ??= () => 'blob:preview';
    URL.revokeObjectURL ??= () => {};
    await init();
    q<HTMLButtonElement>('[data-testid="edit-profile"]')!.click();
    await fixture.whenStable();

    const file = new File([new Uint8Array([1, 2, 3])], 'yo.png', { type: 'image/png' });
    const input = q<HTMLInputElement>('[data-testid="photo-input"]')!;
    Object.defineProperty(input, 'files', { value: [file], configurable: true });
    input.dispatchEvent(new Event('change'));
    await fixture.whenStable();
    expect(q('[data-testid="profile-form"] img')).not.toBeNull();

    q<HTMLFormElement>('[data-testid="profile-form"]')!.dispatchEvent(new Event('submit'));
    http.expectOne((r) => r.url === '/api/team/me' && r.method === 'PUT').flush(ME);
    const upload = http.expectOne('/api/team/me/photo');
    expect(upload.request.method).toBe('PUT');
    expect((upload.request.body as FormData).get('file')).toBe(file);
    upload.flush({ ...ME, photoUrl: '/api/employees/1/photo?v=1' });
    await fixture.whenStable();

    expect(q('[data-testid="profile-view"] img')!.getAttribute('src')).toBe('/api/employees/1/photo?v=1');
  });

  it('rechaza ficheros que no son imagen o pesan mas de 2 MB', async () => {
    await init();
    q<HTMLButtonElement>('[data-testid="edit-profile"]')!.click();
    await fixture.whenStable();
    const input = q<HTMLInputElement>('[data-testid="photo-input"]')!;

    Object.defineProperty(input, 'files', { value: [new File(['x'], 'cv.pdf', { type: 'application/pdf' })], configurable: true });
    input.dispatchEvent(new Event('change'));
    await fixture.whenStable();
    expect(q('[role="alert"]')!.textContent).toContain('JPG, PNG, WebP o GIF');

    const big = new File([new Uint8Array(2 * 1024 * 1024 + 1)], 'grande.png', { type: 'image/png' });
    Object.defineProperty(input, 'files', { value: [big], configurable: true });
    input.dispatchEvent(new Event('change'));
    await fixture.whenStable();
    expect(q('[role="alert"]')!.textContent).toContain('2 MB');
  });

  it('quita la foto actual', async () => {
    await init({ ...ME, photoUrl: '/api/employees/1/photo?v=3' });
    q<HTMLButtonElement>('[data-testid="edit-profile"]')!.click();
    await fixture.whenStable();
    q<HTMLButtonElement>('[data-testid="remove-photo"]')!.click();
    await fixture.whenStable();
    expect(q('[data-testid="profile-form"] img')).toBeNull();

    q<HTMLFormElement>('[data-testid="profile-form"]')!.dispatchEvent(new Event('submit'));
    http.expectOne((r) => r.url === '/api/team/me' && r.method === 'PUT').flush(ME);
    http.expectOne((r) => r.url === '/api/team/me/photo' && r.method === 'DELETE').flush(ME);
    await fixture.whenStable();
    expect(q('[data-testid="profile-view"] .initials')!.textContent).toBe('MP');
  });

  it('el perfil sale sin poder editarse y solo se edita con el lapiz', async () => {
    await init();
    expect(q('[data-testid="profile-view"]')).not.toBeNull();
    expect(q('[data-testid="profile-form"]')).toBeNull();
    expect(el().querySelectorAll('[data-testid="profile-view"] input').length).toBe(0);
    q<HTMLButtonElement>('[data-testid="edit-profile"]')!.click();
    await fixture.whenStable();
    expect(q('[data-testid="profile-form"]')).not.toBeNull();
    Array.from(el().querySelectorAll<HTMLButtonElement>('.form-actions button'))
      .find((b) => b.textContent?.includes('Cancelar'))!.click();
    await fixture.whenStable();
    expect(q('[data-testid="profile-view"]')).not.toBeNull();
  });

  it('con el perfil vacio tampoco se abre solo; con el lapiz exige nombre y apellidos', async () => {
    await init({ id: 1, firstName: '', lastName: '', jobTitle: '', photoUrl: null }, []);
    expect(q('[data-testid="profile-form"]')).toBeNull();
    expect(q('[data-testid="my-name"]')!.textContent).toBe('Sin nombre');
    expect(q('[data-testid="profile-view"]')!.textContent).toContain('Pulsa el lápiz');
    expect(q('[data-testid="colleagues"]')!.textContent).toContain('Todavía no hay compañeros');

    q<HTMLButtonElement>('[data-testid="edit-profile"]')!.click();
    await fixture.whenStable();

    q<HTMLFormElement>('[data-testid="profile-form"]')!.dispatchEvent(new Event('submit'));
    await fixture.whenStable();
    expect(q('[role="alert"]')!.textContent).toContain('obligatorios');
    http.expectNone('/api/team/me');
  });
});
