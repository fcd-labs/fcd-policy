import { DOCS } from './fixture';
import { gates, policies, principles, stepOrder, steps } from './overview';

describe('overview (S6: readable overview)', () => {
  it('shows a policy with its principle, perspectives and gates by title', () => {
    const row = policies(DOCS).find((r) => r.name === 'unit-testing')!;
    expect(row.principle).toBe('Geautomatiseerd testen');
    expect(row.perspectives).toEqual(['Testen']);
    expect(row.gates).toEqual(['Codegate']);
  });

  it('marks an open policy and lists its explain', () => {
    const row = policies(DOCS).find((r) => r.name === 'tdd-open')!;
    expect(row.open).toBe('Invulling open');
    expect(row.explains).toEqual(['open-tdd']);
  });

  it('filters policies by perspective', () => {
    expect(policies(DOCS, 'security')).toEqual([]);
    expect(policies(DOCS, 'testing').length).toBe(2);
  });

  it('lists each principle with its policies', () => {
    expect(principles(DOCS).find((p) => p.name === 'tdd')!.policies).toEqual(['?']);
  });

  it('orders steps as in the pipeline, backlog last', () => {
    expect(stepOrder(DOCS)).toEqual(['static-check', 'unit-tests', 'release', 'eslint']);
    expect(steps(DOCS).find((s) => s.name === 'eslint')!.backlog).toBe(true);
    expect(steps(DOCS).find((s) => s.name === 'release')!.level).toBe('subproduct');
  });

  it('orders gates by their place in the pipeline: the gate before the first step comes first', () => {
    expect(gates(DOCS).map((g) => g.name)).toEqual(['human', 'code']);
  });
});
