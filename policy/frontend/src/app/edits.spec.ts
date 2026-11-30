import { DOCS } from './fixture';
import {
  approveOp,
  clean,
  explainFor,
  explainName,
  explainToApprove,
  gateOps,
  pipelineOp,
  placeOf,
  toName,
  upsert,
} from './edits';

describe('edits (S1: a form becomes operations)', () => {
  it('adds what does not exist and updates what does', () => {
    expect(upsert(DOCS, 'Perspective', 'testing', 'Testen', {}).op).toBe('update');
    expect(upsert(DOCS, 'Perspective', 'finance', 'Financiën', {}).op).toBe('add');
  });

  it('makes a kebab-case name from a title', () => {
    expect(toName('Geen kritieke of hoge kwetsbaarheden')).toBe(
      'geen-kritieke-of-hoge-kwetsbaarheden',
    );
    expect(toName('Vóór de merge')).toBe('voor-de-merge');
  });

  it('leaves out empty values', () => {
    expect(clean({ a: '', b: [], c: false, d: 'x', e: ['y'] })).toEqual({ d: 'x', e: ['y'] });
  });

  it('writes the gates of a policy to the gates (QualityGate.policies)', () => {
    const ops = gateOps(DOCS, 'unit-testing', ['human']);
    expect(ops.map((o) => [o.name, o.spec!['policies']])).toEqual([
      ['human', ['unit-testing']],
      ['code', []],
    ]);
  });

  it('puts a step at its place in the pipeline', () => {
    expect(placeOf(DOCS, 'unit-tests')).toEqual({ kind: 'after', step: 'static-check' });
    expect(placeOf(DOCS, 'eslint')).toEqual({ kind: 'backlog' });
    const op = pipelineOp(DOCS, 'eslint', { kind: 'after', step: 'static-check' })!;
    expect(op.spec!['steps']).toEqual(['static-check', 'eslint', 'unit-tests', 'release']);
    expect(op.spec!['backlog']).toBeUndefined();
    expect(pipelineOp(DOCS, 'unit-tests', { kind: 'after', step: 'static-check' })).toBeNull();
  });

  it('approves an explain as sim007, with a date and an end date', () => {
    const e = DOCS.find((d) => d.name === 'open-tdd')!;
    const op = approveOp(e, '2026-11-29', '2026-12-31');
    expect(op.spec).toMatchObject({
      approver: 'sim007',
      approved: '2026-11-29',
      until: '2026-12-31',
      policy: 'tdd-open',
    });
  });

  it('makes the name of a new explain from its policy and rule (an explain has no name of its own)', () => {
    expect(explainFor(DOCS, 'open', 'tdd-open')).toMatchObject({
      name: 'tdd-open-open',
      spec: { policy: 'tdd-open', rule: 'open' },
    });
    expect(
      explainName(
        [...DOCS, { kind: 'Explanation', name: 'tdd-open-open', spec: {} }],
        'tdd-open',
        'open',
      ),
    ).toBe('tdd-open-open-2');
  });

  it('finds the explain that only needs approval, for its open point and for itself', () => {
    const open = {
      rule: 'open',
      subject: 'Policy/tdd-open',
      policy: 'tdd-open',
      severity: 'error' as const,
      message: '',
    };
    expect(explainToApprove(DOCS, open)!.name).toBe('open-tdd');
    const self = {
      rule: 'explanation',
      subject: 'Explanation/open-tdd',
      severity: 'error' as const,
      message: '',
    };
    expect(explainToApprove(DOCS, self)!.name).toBe('open-tdd');
    expect(explainToApprove(DOCS, { ...open, rule: 'reference' })).toBeUndefined();
  });
});
