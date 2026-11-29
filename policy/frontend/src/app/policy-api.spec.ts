import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { firstValueFrom } from 'rxjs';
import { BASIS } from './fixture';
import { PolicyApi } from './policy-api';

describe('PolicyApi (contract policy-api)', () => {
  let api: PolicyApi;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(PolicyApi);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('gets the basis from /api/v1/basis', async () => {
    const result = firstValueFrom(api.getBasis());
    http.expectOne({ method: 'GET', url: '/api/v1/basis' }).flush(BASIS);
    expect((await result).version).toBe('abc');
  });

  it('asks a preview with POST /api/v1/preview and saves with POST /api/v1/changes', async () => {
    const cs = { baseVersion: 'abc', operations: [] };
    const p = firstValueFrom(api.preview(cs));
    const r1 = http.expectOne('/api/v1/preview');
    expect(r1.request.method).toBe('POST');
    expect(r1.request.body).toEqual(cs);
    r1.flush({ docs: [], yaml: '', diff: '', check: { ok: true, findings: [] }, canSave: true });
    expect((await p).canSave).toBe(true);

    const s = firstValueFrom(api.save(cs));
    http
      .expectOne({ method: 'POST', url: '/api/v1/changes' })
      .flush({ version: 'def', check: { ok: true, findings: [] } });
    expect((await s).version).toBe('def');
  });

  it('gets the file as text', async () => {
    const y = firstValueFrom(api.getYaml());
    http.expectOne('/api/v1/basis/yaml').flush('apiVersion: fcd/v0\n');
    expect(await y).toContain('fcd/v0');
  });
});
