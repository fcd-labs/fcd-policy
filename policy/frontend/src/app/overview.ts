// The readable overview (S6): tables like the document Principles en policies FCD, built from the docs.
import { Doc, Finding, Kind, explainTypeTitle, list, stops, text } from './model';

export interface PolicyRow {
  name: string;
  title: string;
  principles: string[];
  perspectives: string[];
  gates: string[];
  decisions: string[];
  open: string;
  explains: string[];
}

export interface PrincipleRow {
  name: string;
  statement: string;
  policies: string[];
  open: string;
}

export interface PerspectiveRow {
  name: string;
  title: string;
  description: string;
  policies: string[];
}

/** How the policies are shown (S6): one list, or grouped per principle or per perspective. */
export type Grouping = 'policy' | 'principle' | 'perspective';

/** A group of policies; in the list per policy there is one group without a title. */
export interface PolicyGroup {
  name: string;
  title: string;
  rows: PolicyRow[];
}

export interface GateRow {
  name: string;
  title: string;
  policies: string[];
  afterSteps: string[];
  beforeSteps: string[];
  approver: string;
}

export interface StepRow {
  name: string;
  title: string;
  level: string;
  policy: string;
  gate: string;
  backlog: boolean;
}

export interface ExplainRow {
  name: string;
  type: string;
  typeTitle: string;
  policy: string;
  rule: string;
  subject: string;
  reason: string;
  approver: string;
  until: string;
  approved: boolean;
}

export function ofKind(docs: Doc[], kind: Kind): Doc[] {
  return docs.filter((d) => d.kind === kind);
}

export function find(docs: Doc[], kind: Kind, name: string): Doc | undefined {
  return docs.find((d) => d.kind === kind && d.name === name);
}

export function titleOf(docs: Doc[], kind: Kind, name: string): string {
  const d = find(docs, kind, name);
  if (!d) return name;
  if (kind === 'Principle') return text(d.spec, 'statement') || name;
  return d.title || name;
}

export function principles(docs: Doc[]): PrincipleRow[] {
  const policies = ofKind(docs, 'Policy');
  return ofKind(docs, 'Principle').map((p) => ({
    name: p.name,
    statement: text(p.spec, 'statement'),
    policies: policies
      .filter((x) => list(x.spec, 'principles').includes(p.name))
      .map((x) => x.title || x.name),
    open: text(p.spec, 'open'),
  }));
}

export function perspectives(docs: Doc[]): PerspectiveRow[] {
  const policies = ofKind(docs, 'Policy');
  return ofKind(docs, 'Perspective').map((p) => ({
    name: p.name,
    title: p.title || p.name,
    description: text(p.spec, 'description'),
    policies: policies
      .filter((x) => list(x.spec, 'perspectives').includes(p.name))
      .map((x) => x.title || x.name),
  }));
}

export function policies(docs: Doc[]): PolicyRow[] {
  const gates = ofKind(docs, 'QualityGate');
  const explains = ofKind(docs, 'Explanation');
  return ofKind(docs, 'Policy').map((p) => ({
    name: p.name,
    title: p.title || p.name,
    principles: list(p.spec, 'principles').map((x) => titleOf(docs, 'Principle', x)),
    perspectives: list(p.spec, 'perspectives').map((x) => titleOf(docs, 'Perspective', x)),
    gates: gates
      .filter((g) => list(g.spec, 'policies').includes(p.name))
      .map((g) => g.title || g.name),
    decisions: list(p.spec, 'decisions'),
    open: text(p.spec, 'open'),
    explains: explains
      .filter((e) => text(e.spec, 'policy') === p.name)
      .map((e) => `${e.name} (${explainTypeTitle(text(e.spec, 'type')).toLowerCase()})`),
  }));
}

/**
 * The policies per policy, or grouped per principle or per perspective (S6). Labels, no hierarchy:
 * a policy with two principles is in both groups. A policy without one is in the group "zonder".
 */
export function groups(docs: Doc[], by: Grouping): PolicyGroup[] {
  const rows = policies(docs);
  if (by === 'policy') return [{ name: '', title: '', rows }];
  const kind: Kind = by === 'principle' ? 'Principle' : 'Perspective';
  const field = by === 'principle' ? 'principles' : 'perspectives';
  const docsOf = ofKind(docs, 'Policy');
  const fieldOf = (row: PolicyRow) => list(docsOf.find((d) => d.name === row.name)!.spec, field);
  const result: PolicyGroup[] = ofKind(docs, kind).map((g) => ({
    name: g.name,
    title: titleOf(docs, kind, g.name),
    rows: rows.filter((r) => fieldOf(r).includes(g.name)),
  }));
  const known = new Set(result.map((g) => g.name));
  const without = rows.filter((r) => !fieldOf(r).some((n) => known.has(n)));
  if (without.length) {
    result.push({
      name: '',
      title: by === 'principle' ? 'Zonder principle' : 'Zonder perspectief',
      rows: without,
    });
  }
  return result;
}

/** The order of the pipeline: steps first, then backlog; steps that are in neither come last. */
export function stepOrder(docs: Doc[]): string[] {
  const pipeline = ofKind(docs, 'Pipeline')[0];
  const ordered = pipeline
    ? [...list(pipeline.spec, 'steps'), ...list(pipeline.spec, 'backlog')]
    : [];
  const rest = ofKind(docs, 'Step')
    .map((s) => s.name)
    .filter((n) => !ordered.includes(n));
  return [...ordered, ...rest];
}

export function steps(docs: Doc[]): StepRow[] {
  return stepOrder(docs)
    .map((n) => find(docs, 'Step', n))
    .filter((s): s is Doc => !!s)
    .map((s) => ({
      name: s.name,
      title: s.title || s.name,
      level: text(s.spec, 'level') === 'container' ? 'container' : 'subproduct',
      policy: text(s.spec, 'policy') ? titleOf(docs, 'Policy', text(s.spec, 'policy')) : 'geen',
      gate: text(s.spec, 'gate') ? titleOf(docs, 'QualityGate', text(s.spec, 'gate')) : '',
      backlog: text(s.spec, 'status') === 'backlog',
    }));
}

/** Gates in the order of the pipeline: by their first step (before or after). */
export function gates(docs: Doc[]): GateRow[] {
  const order = stepOrder(docs);
  const position = (g: Doc) => {
    const before = list(g.spec, 'beforeSteps').map((s) => order.indexOf(s) - 0.5);
    const after = list(g.spec, 'afterSteps').map((s) => order.indexOf(s));
    const all = [...before, ...after].filter((i) => i >= -0.5);
    return all.length ? Math.min(...all) : Number.MAX_SAFE_INTEGER;
  };
  return ofKind(docs, 'QualityGate')
    .slice()
    .sort((a, b) => position(a) - position(b))
    .map((g) => ({
      name: g.name,
      title: g.title || g.name,
      policies: list(g.spec, 'policies').map((p) => titleOf(docs, 'Policy', p)),
      afterSteps: list(g.spec, 'afterSteps').map((s) => titleOf(docs, 'Step', s)),
      beforeSteps: list(g.spec, 'beforeSteps').map((s) => titleOf(docs, 'Step', s)),
      approver: text(g.spec, 'approver'),
    }));
}

/** The explains, optionally only of one type (not-applicable or deviation). */
export function explains(docs: Doc[], type = ''): ExplainRow[] {
  return ofKind(docs, 'Explanation')
    .filter((e) => !type || text(e.spec, 'type') === type)
    .map((e) => ({
      name: e.name,
      type: text(e.spec, 'type'),
      typeTitle: explainTypeTitle(text(e.spec, 'type')),
      policy: titleOf(docs, 'Policy', text(e.spec, 'policy')),
      rule: text(e.spec, 'rule'),
      subject: text(e.spec, 'subject'),
      reason: text(e.spec, 'reason'),
      approver: text(e.spec, 'approver'),
      until: text(e.spec, 'until'),
      approved: !!text(e.spec, 'approver') && !!text(e.spec, 'approved'),
    }));
}

/** The findings that stop, for one object (Kind/name). */
export function stopping(findings: Finding[], subject: string): Finding[] {
  return findings.filter((f) => f.subject === subject && stops(f));
}
