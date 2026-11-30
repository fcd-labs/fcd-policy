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
      'Stopt: 2 zonder explain',
    );
    expect(el.querySelector('[data-testid="findings"]')).toBeNull();
    expect(el.querySelector('[data-testid="tab-check"]')!.textContent).toContain('2');
    (el.querySelector('[data-testid="tab-check"]') as HTMLButtonElement).click();
    fixture.detectChanges();
    await fixture.whenStable();
    expect(el.querySelector('[data-testid="findings"]')!.textContent).toContain('Policy/tdd-open');
    expect(el.querySelector('[data-testid="overview"]')).toBeNull();
  });

  it('Controle: an open point with an explain offers Goedkeuren, not a second explain', async () => {
    const fixture = await render();
    const el: HTMLElement = fixture.nativeElement;
    (el.querySelector('[data-testid="tab-check"]') as HTMLButtonElement).click();
    fixture.detectChanges();
    await fixture.whenStable();
    const findings = el.querySelector('[data-testid="findings"]')!;
    expect(findings.querySelectorAll('[data-testid="approve-open-tdd"]').length).toBe(2);
    expect(findings.textContent).not.toContain('Explain toevoegen');
    (findings.querySelector('[data-testid="approve-open-tdd"]') as HTMLButtonElement).click();
    const req = http.expectOne('/api/v1/preview');
    expect(req.request.body.operations[0]).toMatchObject({
      op: 'update',
      kind: 'Explanation',
      name: 'open-tdd',
      spec: { approver: 'sim007', policy: 'tdd-open' },
    });
    req.flush({
      docs: BASIS.docs,
      yaml: '',
      diff: '',
      check: { ok: true, findings: [] },
      canSave: true,
    });
  });

  it('shows the overview tables (S6)', async () => {
    const el: HTMLElement = (await render()).nativeElement;
    expect(el.querySelector('[data-testid="policies"]')!.textContent).toContain('Unittesten');
    expect(el.querySelector('[data-testid="perspectives"]')!.textContent).toContain('Testen');
    expect(el.querySelector('[data-testid="gates"]')!.textContent).toContain('Goedkeuring');
    expect(el.querySelector('[data-testid="steps"]')!.textContent).toContain('backlog');
  });

  it('S6 groups the policies per principle', async () => {
    const fixture = await render();
    const el: HTMLElement = fixture.nativeElement;
    (el.querySelector('[data-testid="group-principle"]') as HTMLButtonElement).click();
    fixture.detectChanges();
    await fixture.whenStable();
    const groups = Array.from(el.querySelectorAll('[data-testid="policies"] .group h3')).map((h) =>
      h.textContent!.trim(),
    );
    expect(groups).toEqual(['Geautomatiseerd testen (1)', 'TDD (1)']);
  });

  it('an explain: one choice, the policy; then all its explains and the form', async () => {
    const fixture = await render();
    const el: HTMLElement = fixture.nativeElement;
    (Array.from(el.querySelectorAll('.tabs button')) as HTMLButtonElement[])[1].click();
    fixture.detectChanges();
    await fixture.whenStable();
    const kind = el.querySelector('[data-testid="kind"]') as HTMLSelectElement;
    kind.value = 'Explanation';
    kind.dispatchEvent(new Event('change'));
    fixture.detectChanges();
    await fixture.whenStable();
    expect(el.querySelector('[data-testid="object"]')).toBeNull();
    expect(el.querySelector('[data-testid="f-name"]')).toBeNull();
    expect(el.querySelector('[data-testid="submit"]')).toBeNull();
    const choice = Array.from(el.querySelectorAll('[data-testid="explain-policy"] option')).map(
      (o) => o.textContent!.trim(),
    );
    expect(choice).toEqual(['kies een policy', 'Unittesten', '? (1 explain)']);

    const policy = el.querySelector('[data-testid="explain-policy"]') as HTMLSelectElement;
    policy.value = 'tdd-open';
    policy.dispatchEvent(new Event('change'));
    fixture.detectChanges();
    await fixture.whenStable();
    const list = el.querySelector('[data-testid="policy-explains"]')!;
    expect(list.querySelectorAll('tbody tr').length).toBe(1);
    expect(list.textContent).toContain('Afwijking');
    // The only explain of the policy is in the form.
    expect((el.querySelector('[data-testid="f-rule"]') as HTMLInputElement).value).toBe('open');
    const types = Array.from(el.querySelectorAll('[data-testid="f-type"] option')).map((o) =>
      o.textContent!.trim(),
    );
    expect(types).toEqual(['kies een soort', 'Niet van toepassing', 'Afwijking']);
  });

  it('S2 offers only existing principles and perspectives for a policy', async () => {
    const fixture = await render();
    const el: HTMLElement = fixture.nativeElement;
    (Array.from(el.querySelectorAll('.tabs button')) as HTMLButtonElement[])[1].click();
    fixture.detectChanges();
    await fixture.whenStable();
    const options = Array.from(el.querySelectorAll('[data-testid="f-principles"] input')).map((i) =>
      i.getAttribute('data-name'),
    );
    expect(options).toEqual(['automated-testing', 'tdd']);
    const perspectives = Array.from(
      el.querySelectorAll('[data-testid="f-perspectives"] input'),
    ).map((i) => i.getAttribute('data-name'));
    expect(perspectives).toEqual(['testing', 'security']);
  });
});
