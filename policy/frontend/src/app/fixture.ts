// A small basis for the unit tests (the same kinds and fields as basis/fcd.fcd.yaml).
import { Basis, Doc } from './model';

export const DOCS: Doc[] = [
  { kind: 'Perspective', name: 'testing', title: 'Testen' },
  { kind: 'Perspective', name: 'security', title: 'Security' },
  { kind: 'Principle', name: 'automated-testing', spec: { statement: 'Geautomatiseerd testen' } },
  { kind: 'Principle', name: 'tdd', spec: { statement: 'TDD' } },
  {
    kind: 'Policy',
    name: 'unit-testing',
    title: 'Unittesten',
    spec: { principles: ['automated-testing'], perspectives: ['testing'] },
  },
  {
    kind: 'Policy',
    name: 'tdd-open',
    title: '?',
    spec: { principles: ['tdd'], perspectives: ['testing'], open: 'Invulling open' },
  },
  {
    kind: 'QualityGate',
    name: 'human',
    title: 'Goedkeuring',
    spec: { policies: [], beforeSteps: ['static-check', 'release'], approver: 'product owner' },
  },
  {
    kind: 'QualityGate',
    name: 'code',
    title: 'Codegate',
    spec: { policies: ['unit-testing'], afterSteps: ['static-check', 'unit-tests'] },
  },
  {
    kind: 'Pipeline',
    name: 'pipeline',
    spec: { steps: ['static-check', 'unit-tests', 'release'], backlog: ['eslint'] },
  },
  {
    kind: 'Step',
    name: 'static-check',
    title: 'Statische controle',
    spec: { level: 'container', gate: 'code' },
  },
  {
    kind: 'Step',
    name: 'unit-tests',
    title: 'Unittests',
    spec: { level: 'container', policy: 'unit-testing', gate: 'code' },
  },
  {
    kind: 'Step',
    name: 'release',
    title: 'Releasen',
    spec: { level: 'subProduct', gate: 'human' },
  },
  {
    kind: 'Step',
    name: 'eslint',
    title: 'ESLint',
    spec: { level: 'container', status: 'backlog' },
  },
  {
    kind: 'Explanation',
    name: 'open-tdd',
    spec: {
      policy: 'tdd-open',
      type: 'deviation',
      rule: 'open',
      subject: 'Policy/tdd-open',
      reason: 'Open punt',
    },
  },
].map((d) => ({ spec: {}, ...d }) as Doc);

export const BASIS: Basis = {
  version: 'abc',
  docs: DOCS,
  check: {
    ok: false,
    findings: [
      {
        rule: 'open',
        subject: 'Policy/tdd-open',
        policy: 'tdd-open',
        severity: 'error',
        message: 'open punt: Invulling open',
        explainable: true,
      },
      {
        rule: 'explanation',
        subject: 'Explanation/open-tdd',
        severity: 'error',
        message: "explain 'open-tdd' is niet goedgekeurd",
      },
      {
        rule: 'perspective-unused',
        subject: 'Perspective/security',
        severity: 'warning',
        message: 'nog geen policy',
      },
    ],
  },
};
