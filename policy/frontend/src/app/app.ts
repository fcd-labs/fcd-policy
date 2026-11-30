import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  NAME,
  Place,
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
import {
  Basis,
  Doc,
  EXPLAIN_TYPES,
  Finding,
  explainTypeTitle,
  KIND_TITLES,
  Kind,
  Operation,
  Preview,
  Problem,
  list,
  stops,
  text,
} from './model';
import * as overview from './overview';
import { PolicyApi } from './policy-api';

type Tab = 'overview' | 'edit' | 'check' | 'yaml';
const EDITABLE: Kind[] = [
  'Policy',
  'Principle',
  'Perspective',
  'QualityGate',
  'Step',
  'Explanation',
];

/** The fields of the form; which ones are used depends on the kind. */
interface Form {
  name: string;
  title: string;
  statement: string;
  description: string;
  placeholder: boolean;
  principles: string[];
  perspectives: string[];
  gates: string[];
  decisions: string;
  open: string;
  policies: string[];
  beforeSteps: string[];
  approver: string;
  level: string;
  policy: string;
  gate: string;
  place: string;
  type: string;
  rule: string;
  reason: string;
  approve: boolean;
  until: string;
}

function today(): string {
  return new Date().toISOString().slice(0, 10);
}

function endOfYear(): string {
  return `${new Date().getFullYear()}-12-31`;
}

function emptyForm(): Form {
  return {
    name: '',
    title: '',
    statement: '',
    description: '',
    placeholder: false,
    principles: [],
    perspectives: [],
    gates: [],
    decisions: '',
    open: '',
    policies: [],
    beforeSteps: [],
    approver: '',
    level: 'container',
    policy: '',
    gate: '',
    place: 'backlog',
    type: '',
    rule: '',
    reason: '',
    approve: false,
    until: endOfYear(),
  };
}

@Component({
  selector: 'app-root',
  imports: [FormsModule],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  private readonly api = inject(PolicyApi);

  protected readonly kinds = EDITABLE;
  protected readonly kindTitles = KIND_TITLES;
  protected readonly tab = signal<Tab>('overview');
  protected readonly basis = signal<Basis | null>(null);
  protected readonly loadError = signal('');
  protected readonly ops = signal<Operation[]>([]);
  protected readonly preview = signal<Preview | null>(null);
  protected readonly message = signal('');
  protected readonly problem = signal<Problem | null>(null);
  protected readonly busy = signal(false);
  protected readonly yaml = signal('');
  protected readonly grouping = signal<overview.Grouping>('policy');
  protected readonly approveUntil = signal(endOfYear());
  protected readonly explainTypeFilter = signal('');
  /** The editor of an explain: you choose the policy; then you see all its explains. */
  protected readonly explainPolicy = signal('');
  protected readonly policyExplains = computed(() =>
    overview
      .ofKind(this.docs(), 'Explanation')
      .filter((e) => text(e.spec, 'policy') === this.explainPolicy()),
  );
  protected readonly explainTypes = EXPLAIN_TYPES;

  // The editor.
  protected readonly kind = signal<Kind>('Policy');
  protected readonly selected = signal('');
  protected form: Form = emptyForm();
  protected renameTo = '';

  /** What the screen shows: the basis after the pending changes (from the last preview), else the file. */
  protected readonly docs = computed(() => this.preview()?.docs ?? this.basis()?.docs ?? []);
  protected readonly check = computed(() => this.preview()?.check ?? this.basis()?.check ?? null);
  protected readonly stoppingCount = computed(
    () => this.check()?.findings.filter(stops).length ?? 0,
  );

  protected readonly perspectiveDocs = computed(() => overview.ofKind(this.docs(), 'Perspective'));
  protected readonly principleDocs = computed(() => overview.ofKind(this.docs(), 'Principle'));
  protected readonly policyDocs = computed(() => overview.ofKind(this.docs(), 'Policy'));
  protected readonly gateDocs = computed(() => overview.ofKind(this.docs(), 'QualityGate'));
  protected readonly stepNames = computed(() => overview.stepOrder(this.docs()));
  protected readonly objects = computed(() => overview.ofKind(this.docs(), this.kind()));

  protected readonly principleRows = computed(() => overview.principles(this.docs()));
  protected readonly perspectiveRows = computed(() => overview.perspectives(this.docs()));
  protected readonly policyGroups = computed(() => overview.groups(this.docs(), this.grouping()));
  protected readonly gateRows = computed(() => overview.gates(this.docs()));
  protected readonly stepRows = computed(() => overview.steps(this.docs()));
  protected readonly explainRows = computed(() =>
    overview.explains(this.docs(), this.explainTypeFilter()),
  );

  protected readonly diffLines = computed(() =>
    (this.preview()?.diff ?? '').split('\n').filter((l) => l.length > 0),
  );

  constructor() {
    this.load();
  }

  protected title(kind: Kind, name: string): string {
    return overview.titleOf(this.docs(), kind, name);
  }

  protected specText(d: Doc, field: string): string {
    return text(d.spec, field);
  }

  protected stops(f: Finding): boolean {
    return stops(f);
  }

  load(): void {
    this.api.getBasis().subscribe({
      next: (b) => {
        this.basis.set(b);
        this.loadError.set('');
      },
      error: (e: HttpErrorResponse) => this.loadError.set(this.problemOf(e).message),
    });
    this.api.getYaml().subscribe({ next: (y) => this.yaml.set(y), error: () => this.yaml.set('') });
  }

  protected showTab(tab: Tab): void {
    this.tab.set(tab);
  }

  // ---------------------------------------------------------------- pending changes

  private addOps(newOps: Operation[]): void {
    if (newOps.length === 0) return;
    const before = this.ops();
    this.ops.set([...before, ...newOps]);
    this.runPreview(before);
  }

  private runPreview(fallback: Operation[]): void {
    const b = this.basis();
    if (!b) return;
    this.busy.set(true);
    this.problem.set(null);
    this.message.set('');
    this.api.preview({ baseVersion: b.version, operations: this.ops() }).subscribe({
      next: (p) => {
        this.preview.set(p);
        this.busy.set(false);
      },
      error: (e: HttpErrorResponse) => {
        this.busy.set(false);
        this.ops.set(fallback);
        this.problem.set(this.problemOf(e));
        if (e.status === 409) this.discard();
      },
    });
  }

  protected save(): void {
    const b = this.basis();
    if (!b || this.ops().length === 0) return;
    this.busy.set(true);
    this.api.save({ baseVersion: b.version, operations: this.ops() }).subscribe({
      next: () => {
        this.busy.set(false);
        this.ops.set([]);
        this.preview.set(null);
        this.problem.set(null);
        this.message.set('Vastgelegd in basis/fcd.fcd.yaml. Commit en push zelf.');
        this.load();
      },
      error: (e: HttpErrorResponse) => {
        this.busy.set(false);
        this.problem.set(this.problemOf(e));
        if (e.status === 409) this.discard();
      },
    });
  }

  protected discard(): void {
    this.ops.set([]);
    this.preview.set(null);
    this.load();
  }

  protected undoLast(): void {
    const before = this.ops().slice(0, -1);
    this.ops.set(before);
    if (before.length === 0) this.preview.set(null);
    else this.runPreview(before);
  }

  protected describe(op: Operation): string {
    const what = `${KIND_TITLES[op.kind]} ${op.name}`;
    switch (op.op) {
      case 'add':
        return `toevoegen: ${what}`;
      case 'update':
        return `wijzigen: ${what}`;
      case 'delete':
        return `verwijderen: ${what}`;
      case 'rename':
        return `hernoemen: ${what} → ${op.newName}`;
    }
  }

  private problemOf(e: HttpErrorResponse): Problem {
    const body = e.error as Problem | string | null;
    if (body && typeof body === 'object' && 'message' in body) return body;
    if (e.status === 0) return { message: 'De backend is niet bereikbaar.' };
    return { message: `Fout ${e.status}` };
  }

  // ---------------------------------------------------------------- overview actions

  protected approve(name: string): void {
    const e = overview.find(this.docs(), 'Explanation', name);
    if (e) this.addOps([approveOp(e, today(), this.approveUntil())]);
  }

  /** The explain a stopping finding only needs to approve; undefined when there is none yet. */
  protected toApprove(f: Finding): string {
    return explainToApprove(this.docs(), f)?.name ?? '';
  }

  protected explainFinding(f: Finding): void {
    const d = explainFor(this.docs(), f.rule, f.policy ?? '');
    this.kind.set('Explanation');
    this.explainPolicy.set(f.policy ?? '');
    this.selected.set('');
    this.form = {
      ...emptyForm(),
      name: d.name,
      policy: f.policy ?? '',
      rule: f.rule,
    };
    this.tab.set('edit');
  }

  /** The explains of a policy, for the choice: how many there are. */
  protected explainCount(policy: string): number {
    return overview
      .ofKind(this.docs(), 'Explanation')
      .filter((e) => text(e.spec, 'policy') === policy).length;
  }

  /** You choose the policy of an explain; with exactly one explain it opens, otherwise a new one. */
  protected choosePolicy(policy: string): void {
    this.explainPolicy.set(policy);
    const own = this.policyExplains();
    if (own.length === 1) this.select(own[0].name);
    else this.newExplain();
  }

  protected newExplain(): void {
    this.selected.set('');
    this.renameTo = '';
    this.form = { ...emptyForm(), policy: this.explainPolicy() };
  }

  protected typeTitle(d: Doc): string {
    return explainTypeTitle(text(d.spec, 'type'));
  }

  protected edit(kind: Kind, name: string): void {
    this.kind.set(kind);
    this.select(name);
    this.tab.set('edit');
  }

  // ---------------------------------------------------------------- the editor

  protected chooseKind(kind: Kind): void {
    this.kind.set(kind);
    this.explainPolicy.set('');
    this.select('');
  }

  protected select(name: string): void {
    this.selected.set(name);
    this.renameTo = name;
    const d = name ? overview.find(this.docs(), this.kind(), name) : undefined;
    if (d?.kind === 'Explanation') this.explainPolicy.set(text(d.spec, 'policy'));
    this.form = d ? this.formOf(d) : { ...emptyForm(), policy: this.explainPolicy() };
  }

  private formOf(d: Doc): Form {
    const s = d.spec;
    const place = placeOf(this.docs(), d.name);
    return {
      ...emptyForm(),
      name: d.name,
      title: d.title ?? '',
      statement: text(s, 'statement'),
      description: text(s, 'description'),
      placeholder: s['placeholder'] === true,
      principles: list(s, 'principles'),
      perspectives: list(s, 'perspectives'),
      gates: this.gateDocs()
        .filter((g) => list(g.spec, 'policies').includes(d.name))
        .map((g) => g.name),
      decisions: list(s, 'decisions').join(', '),
      open: text(s, 'open'),
      policies: list(s, 'policies'),
      beforeSteps: list(s, 'beforeSteps'),
      approver: text(s, 'approver'),
      level: text(s, 'level') || 'container',
      policy: text(s, 'policy'),
      gate: text(s, 'gate'),
      place: !place ? 'none' : place.kind === 'after' ? `after:${place.step}` : place.kind,
      type: text(s, 'type'),
      rule: text(s, 'rule'),
      reason: text(s, 'reason'),
      approve: !!text(s, 'approver') && !!text(s, 'approved'),
      until: text(s, 'until') || endOfYear(),
    };
  }

  protected toggle(
    field: 'principles' | 'perspectives' | 'gates' | 'policies' | 'beforeSteps',
    value: string,
  ): void {
    const current = this.form[field];
    this.form[field] = current.includes(value)
      ? current.filter((v) => v !== value)
      : [...current, value];
  }

  protected nameValid(): boolean {
    return NAME.test(this.form.name);
  }

  private suggested = '';

  /** While typing a title of a new object: a name in code, until the user types a name of their own. */
  protected suggestName(): void {
    if (this.selected() || (this.form.name && this.form.name !== this.suggested)) return;
    this.suggested = toName(this.form.title || this.form.statement);
    this.form.name = this.suggested;
  }

  protected submit(): void {
    const f = this.form;
    const docs = this.docs();
    const kind = this.kind();
    if (kind === 'Explanation') {
      f.policy = this.explainPolicy();
      if (!f.policy) {
        this.problem.set({ message: 'Kies de policy van de explain.' });
        return;
      }
      if (!this.selected()) f.name = explainName(docs, f.policy, f.rule);
    }
    if (!NAME.test(f.name)) {
      this.problem.set({ message: 'De naam (in code) moet kebab-case zijn, zoals unit-testing.' });
      return;
    }
    const ops: Operation[] = [];
    switch (kind) {
      case 'Perspective':
        ops.push(
          upsert(
            docs,
            kind,
            f.name,
            f.title,
            clean({ description: f.description, placeholder: f.placeholder }),
          ),
        );
        break;
      case 'Principle': {
        const old = overview.find(docs, kind, f.name);
        ops.push(
          upsert(
            docs,
            kind,
            f.name,
            '',
            clean({ ...(old?.spec ?? {}), statement: f.statement, open: f.open }),
          ),
        );
        break;
      }
      case 'Policy': {
        const old = overview.find(docs, kind, f.name);
        const decisions = f.decisions
          .split(',')
          .map((x) => x.trim())
          .filter((x) => x);
        ops.push(
          upsert(docs, kind, f.name, f.title, {
            ...clean({ ...(old?.spec ?? {}), decisions, open: f.open }),
            // Always written, also empty: the check then says it stops (comply or explain).
            principles: f.principles,
            perspectives: f.perspectives,
          }),
        );
        ops.push(...gateOps(docs, f.name, f.gates));
        break;
      }
      case 'QualityGate':
        ops.push(
          upsert(
            docs,
            kind,
            f.name,
            f.title,
            clean({ policies: f.policies, beforeSteps: f.beforeSteps, approver: f.approver }),
          ),
        );
        break;
      case 'Step': {
        const backlog = f.place === 'backlog';
        ops.push(
          upsert(
            docs,
            kind,
            f.name,
            f.title,
            clean({
              level: f.level,
              policy: f.policy,
              gate: f.gate,
              status: backlog ? 'backlog' : '',
            }),
          ),
        );
        const place: Place | null =
          f.place === 'backlog'
            ? { kind: 'backlog' }
            : f.place === 'first'
              ? { kind: 'first' }
              : f.place.startsWith('after:')
                ? { kind: 'after', step: f.place.slice(6) }
                : null;
        if (place) {
          const p = pipelineOp(docs, f.name, place);
          if (p) ops.push(p);
        }
        break;
      }
      case 'Explanation': {
        const old = overview.find(docs, kind, f.name);
        const wasApproved = !!old && !!text(old.spec, 'approver');
        const approval = f.approve
          ? {
              approver: wasApproved ? text(old!.spec, 'approver') : 'sim007',
              approved: wasApproved ? text(old!.spec, 'approved') : today(),
              until: f.until,
            }
          : {};
        ops.push(
          upsert(
            docs,
            kind,
            f.name,
            '',
            clean({
              policy: f.policy,
              type: f.type,
              rule: f.rule,
              reason: f.reason,
              ...approval,
            }),
          ),
        );
        break;
      }
      default:
        return;
    }
    this.addOps(ops);
    this.selected.set(f.name);
  }

  protected remove(): void {
    const name = this.selected();
    if (!name) return;
    const ops: Operation[] = [];
    if (this.kind() === 'Step') {
      // A step leaves the pipeline first, so the pipeline no longer refers to it.
      const p = overview.ofKind(this.docs(), 'Pipeline')[0];
      if (p) {
        ops.push({
          op: 'update',
          kind: 'Pipeline',
          name: p.name,
          spec: clean({
            ...p.spec,
            steps: list(p.spec, 'steps').filter((s) => s !== name),
            backlog: list(p.spec, 'backlog').filter((s) => s !== name),
          }),
        });
      }
    }
    ops.push({ op: 'delete', kind: this.kind(), name });
    this.addOps(ops);
    this.select('');
  }

  protected rename(): void {
    const name = this.selected();
    if (!name || this.renameTo === name) return;
    if (!NAME.test(this.renameTo)) {
      this.problem.set({ message: 'De nieuwe naam moet kebab-case zijn.' });
      return;
    }
    this.addOps([{ op: 'rename', kind: this.kind(), name, newName: this.renameTo }]);
    this.selected.set(this.renameTo);
  }
}
