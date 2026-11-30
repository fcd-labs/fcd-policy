// Turning a form into operations of a ChangeSet (S1). The backend applies them; the check decides (S3).
import { Doc, Finding, Kind, Operation, Spec, list, text } from './model';
import { find, ofKind } from './overview';

export const NAME = /^[a-z0-9]+(-[a-z0-9]+)*$/;

/** A name in code from a title: English is up to the user, this only makes it kebab-case. */
export function toName(title: string): string {
  return title
    .normalize('NFD')
    .replace(/[̀-ͯ]/g, '')
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-+|-+$/g, '')
    .slice(0, 80);
}

/** Leaves out empty values, so the file stays small. */
export function clean(spec: Spec): Spec {
  const out: Spec = {};
  for (const [k, v] of Object.entries(spec)) {
    if (v === undefined || v === null || v === '' || v === false) continue;
    if (Array.isArray(v) && v.length === 0) continue;
    out[k] = v;
  }
  return out;
}

export function upsert(
  docs: Doc[],
  kind: Kind,
  name: string,
  title: string,
  spec: Spec,
): Operation {
  const exists = !!find(docs, kind, name);
  return { op: exists ? 'update' : 'add', kind, name, title, spec };
}

/**
 * The gates of a policy are stored on the gate (QualityGate.policies, as in the ERD); the form of the policy
 * shows them per policy. This gives the operations for the gates whose list changes.
 */
export function gateOps(docs: Doc[], policy: string, chosen: string[]): Operation[] {
  return ofKind(docs, 'QualityGate')
    .map((g): Operation | null => {
      const current = list(g.spec, 'policies');
      const has = current.includes(policy);
      const wants = chosen.includes(g.name);
      if (has === wants) return null;
      const policies = wants ? [...current, policy] : current.filter((p) => p !== policy);
      return { op: 'update', kind: 'QualityGate', name: g.name, spec: { ...g.spec, policies } };
    })
    .filter((o): o is Operation => o !== null);
}

/** Where a step is in the pipeline: after another step, first, or in the backlog. */
export type Place = { kind: 'after'; step: string } | { kind: 'first' } | { kind: 'backlog' };

export function placeOf(docs: Doc[], step: string): Place | null {
  const p = ofKind(docs, 'Pipeline')[0];
  if (!p) return null;
  if (list(p.spec, 'backlog').includes(step)) return { kind: 'backlog' };
  const steps = list(p.spec, 'steps');
  const i = steps.indexOf(step);
  if (i < 0) return null;
  return i === 0 ? { kind: 'first' } : { kind: 'after', step: steps[i - 1] };
}

/** The operation on the Pipeline that puts a step at its place (none when nothing changes). */
export function pipelineOp(docs: Doc[], step: string, place: Place): Operation | null {
  const p = ofKind(docs, 'Pipeline')[0];
  if (!p) return null;
  const steps = list(p.spec, 'steps').filter((s) => s !== step);
  const backlog = list(p.spec, 'backlog').filter((s) => s !== step);
  if (place.kind === 'backlog') backlog.push(step);
  else if (place.kind === 'first') steps.unshift(step);
  else {
    const i = steps.indexOf(place.step);
    steps.splice(i < 0 ? steps.length : i + 1, 0, step);
  }
  const spec = { ...p.spec, steps, backlog };
  if (
    JSON.stringify(spec.steps) === JSON.stringify(list(p.spec, 'steps')) &&
    JSON.stringify(spec.backlog) === JSON.stringify(list(p.spec, 'backlog'))
  ) {
    return null;
  }
  return { op: 'update', kind: 'Pipeline', name: p.name, spec: clean(spec) };
}

/** sim007 approves an explain: approver, today, and an end date. */
export function approveOp(explain: Doc, today: string, until: string): Operation {
  return {
    op: 'update',
    kind: 'Explanation',
    name: explain.name,
    spec: { ...explain.spec, approver: 'sim007', approved: today, until },
  };
}

/** The name of a new explain: made by FCD-policy from its policy and rule (an explain has no name of its own). */
export function explainName(docs: Doc[], policy: string, rule: string): string {
  const base = toName(`${policy}-${rule || 'explain'}`) || 'explain';
  let name = base;
  let i = 2;
  while (find(docs, 'Explanation', name)) name = `${base}-${i++}`;
  return name;
}

/** A new explain for a finding: on its policy, for its rule. */
export function explainFor(docs: Doc[], rule: string, policy: string): Doc {
  return { kind: 'Explanation', name: explainName(docs, policy, rule), spec: { policy, rule } };
}

/**
 * The explain that is already there for a finding that still stops, so it only needs approval (again):
 * the explain itself (rule explanation), or the explain on the same policy and rule (as the backend matches it).
 */
export function explainToApprove(docs: Doc[], f: Finding): Doc | undefined {
  const explains = ofKind(docs, 'Explanation');
  if (f.rule === 'explanation') return explains.find((e) => `Explanation/${e.name}` === f.subject);
  if (!f.policy) return undefined;
  return explains.find(
    (e) => text(e.spec, 'policy') === f.policy && text(e.spec, 'rule') === f.rule,
  );
}

export function isApproved(e: Doc): boolean {
  return !!text(e.spec, 'approver') && !!text(e.spec, 'approved');
}
