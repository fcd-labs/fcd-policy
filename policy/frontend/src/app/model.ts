// The data of the contract (contracts/policy-api.openapi.yaml); spec as in contracts/fcd.schema.json.

export type Kind =
  | 'Perspective'
  | 'Principle'
  | 'Policy'
  | 'QualityGate'
  | 'Pipeline'
  | 'Step'
  | 'Explanation';

export const KINDS: Kind[] = [
  'Perspective',
  'Principle',
  'Policy',
  'QualityGate',
  'Pipeline',
  'Step',
  'Explanation',
];

export const KIND_TITLES: Record<Kind, string> = {
  Perspective: 'Perspectief',
  Principle: 'Principle',
  Policy: 'Policy',
  QualityGate: 'Quality gate',
  Pipeline: 'Pipeline',
  Step: 'Stap',
  Explanation: 'Explain',
};

export type Spec = Record<string, unknown>;

export interface Doc {
  kind: Kind;
  name: string;
  title?: string;
  spec: Spec;
}

export interface Finding {
  rule: string;
  subject: string;
  policy?: string;
  severity: 'error' | 'warning';
  message: string;
  explainable?: boolean;
  explainedBy?: string;
}

export interface Check {
  ok: boolean;
  findings: Finding[];
}

export interface Basis {
  version: string;
  docs: Doc[];
  check: Check;
}

export type Op = 'add' | 'update' | 'delete' | 'rename';

export interface Operation {
  op: Op;
  kind: Kind;
  name: string;
  newName?: string;
  title?: string;
  spec?: Spec;
}

export interface ChangeSet {
  baseVersion: string;
  operations: Operation[];
}

export interface Preview {
  docs: Doc[];
  yaml: string;
  diff: string;
  check: Check;
  canSave: boolean;
}

export interface Saved {
  version: string;
  check: Check;
}

export interface Problem {
  message: string;
  findings?: Finding[];
}

/** A finding stops when it is an error without an explain. */
/** The type of an explain: not applicable (does not fit this FCD) or a deviation (fits, deliberately not followed). */
export type ExplainType = 'not-applicable' | 'deviation';
export const EXPLAIN_TYPES: { value: ExplainType; title: string }[] = [
  { value: 'not-applicable', title: 'Niet van toepassing' },
  { value: 'deviation', title: 'Afwijking' },
];
export function explainTypeTitle(type: string): string {
  return EXPLAIN_TYPES.find((t) => t.value === type)?.title ?? 'geen soort';
}

export function stops(f: Finding): boolean {
  return f.severity === 'error' && !f.explainedBy;
}

export function text(spec: Spec, field: string): string {
  const v = spec[field];
  return typeof v === 'string' ? v : '';
}

export function list(spec: Spec, field: string): string[] {
  const v = spec[field];
  return Array.isArray(v) ? v.map((x) => String(x)) : [];
}
