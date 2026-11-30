import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { App } from './app';
import { BASIS } from './fixture';

describe('App', () => {
  let http: HttpTestingController;

  async function render() {
    TestBed.configureTestingModule({
      imports: [App],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(App);
    http.expectOne('/api/v1/basis').flush(BASIS);
    http.expectOne('/api/v1/basis/yaml').flush('apiVersion: fcd/v0\n');
    fixture.detectChanges();
    await fixture.whenStable();
    return fixture;
  }

  afterEach(() => http.verify());

  it('shows that the check stops; the findings are under their own menu choice Controle', async () => {
    const fixture = await render();
    const el: HTMLElement = fixture.nativeElement;
    expect(el.querySelector('[data-testid="status"]')!.textContent).toContain(
      'Stopt: 1 zonder explain',
    );
    expect(el.querySelector('[data-testid="findings"]')).toBeNull();
    expect(el.querySelector('[data-testid="tab-check"]')!.textContent).toContain('1');
    (el.querySelector('[data-testid="tab-check"]') as HTMLButtonElement).click();
    fixture.detectChanges();
    await fixture.whenStable();
    expect(el.querySelector('[data-testid="findings"]')!.textContent).toContain('Policy/tdd-open');
    expect(el.querySelector('[data-testid="overview"]')).toBeNull();
  });

  it('shows the overview tables (S6)', async () => {
    const el: HTMLElement = (await render()).nativeElement;
    expect(el.querySelector('[data-testid="policies"]')!.textContent).toContain('Unittesten');
    expect(el.querySelector('[data-testid="gates"]')!.textContent).toContain('Goedkeuring');
    expect(el.querySelector('[data-testid="steps"]')!.textContent).toContain('backlog');
  });

  it('S2 offers only existing principles and perspectives for a policy', async () => {
    const fixture = await render();
    const el: HTMLElement = fixture.nativeElement;
    (Array.from(el.querySelectorAll('.tabs button')) as HTMLButtonElement[])[1].click();
    fixture.detectChanges();
    await fixture.whenStable();
    const options = Array.from(el.querySelectorAll('[data-testid="f-principle"] option')).map((o) =>
      o.textContent!.trim(),
    );
    expect(options).toEqual(['kies een principle', 'Geautomatiseerd testen', 'TDD']);
    const perspectives = Array.from(
      el.querySelectorAll('[data-testid="f-perspectives"] input'),
    ).map((i) => i.getAttribute('data-name'));
    expect(perspectives).toEqual(['testing', 'security']);
  });
});
