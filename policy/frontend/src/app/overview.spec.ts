import { DOCS } from './fixture';
import { Doc } from './model';
import {
  explains,
  gates,
  groups,
  perspectives,
  policies,
  principles,
  stepOrder,
  steps,
} from './overview';

describe('overview (S6: readable overview)', () => {
  it('shows a policy with its principles, perspectives and gates by title', () => {
    const row = policies(DOCS).find((r) => r.name === 'unit-testing')!;
    expect(row.principles).toEqual(['Geautomatiseerd testen']);
    expect(row.perspectives).toEqual(['Testen']);
    expect(row.gates).toEqual(['Codegate']);
  });

  it('marks an open policy and lists its explain', () => {
    const row = policies(DOCS).find((r) => r.name === 'tdd-open')!;
    expect(row.open).toBe('Invulling open');
    expect(row.explains).toEqual(['open-tdd (afwijking)']);
  });

  it('per policy: one group without a title, with all policies', () => {
    const g = groups(DOCS, 'policy');
    expect(g.length).toBe(1);
    expect(g[0].title).toBe('');
    expect(g[0].rows.length).toBe(2);
  });

  it('per perspective: a group per perspective, also an empty one', () => {
    const g = groups(DOCS, 'perspective');
    expect(g.find((x) => x.name === 'testing')!.rows.length).toBe(2);
    expect(g.find((x) => x.name === 'security')!.rows).toEqual([]);
    expect(perspectives(DOCS).find((p) => p.name === 'testing')!.policies.length).toBe(2);
  });

  it('a policy with two principles is in both groups (labels, no hierarchy)', () => {
    const docs: Doc[] = DOCS.map((d) =>
      d.kind === 'Policy' && d.name === 'unit-testing'
        ? { ...d, spec: { ...d.spec, principles: ['automated-testing', 'tdd'] } }
        : d,
    );
    const g = groups(docs, 'principle');
    expect(g.find((x) => x.name === 'automated-testing')!.rows.map((r) => r.name)).toEqual([
      'unit-testing',
    ]);
    expect(g.find((x) => x.name === 'tdd')!.rows.map((r) => r.name)).toEqual([
      'unit-testing',
      'tdd-open',
    ]);
    expect(principles(docs).find((p) => p.name === 'tdd')!.policies).toEqual(['Unittesten', '?']);
  });

  it('a policy without a principle or perspective is in the group "zonder"', () => {
    const docs: Doc[] = DOCS.map((d) =>
      d.kind === 'Policy' && d.name === 'unit-testing'
        ? { ...d, spec: { ...d.spec, principles: [], perspectives: [] } }
        : d,
    );
    expect(groups(docs, 'principle').at(-1)).toMatchObject({ title: 'Zonder principle' });
    expect(
      groups(docs, 'perspective')
        .at(-1)!
        .rows.map((r) => r.name),
    ).toEqual(['unit-testing']);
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

  it('shows the type of an explain and filters on it', () => {
    expect(explains(DOCS)[0]).toMatchObject({
      name: 'open-tdd',
      type: 'deviation',
      typeTitle: 'Afwijking',
    });
    expect(explains(DOCS, 'deviation').length).toBe(1);
    expect(explains(DOCS, 'not-applicable')).toEqual([]);
  });
});
