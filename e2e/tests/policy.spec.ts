import { APIRequestContext, Page, expect, test } from '@playwright/test';

// End-to-end tests for the intent of FCD-policy (doc/intent.md): at least one per scenario S1 to S6.
// The environment starts from the test basis (e2e/fixtures/fcd.fcd.yaml). Every test cleans up after itself
// and uses its own names, so tests can run again on the same environment.

const run = Date.now().toString(36);

async function open(page: Page) {
  await page.goto('/');
  await expect(page.getByTestId('overview')).toBeVisible();
}

async function editor(page: Page, kind: string, object = '') {
  await page.getByRole('button', { name: 'Bewerken' }).click();
  await page.getByTestId('kind').selectOption(kind);
  await page.getByTestId('object').selectOption(object);
}

async function submit(page: Page) {
  await page.getByTestId('submit').click();
  await expect(page.getByTestId('pending')).toBeVisible();
  await expect(page.getByTestId('save')).toBeEnabled();
}

/** Adds to the change; the check may still stop (such as a principle without a policy yet). */
async function add(page: Page) {
  await page.getByTestId('submit').click();
  await expect(page.getByTestId('pending')).toBeVisible();
}

async function save(page: Page) {
  await page.getByTestId('save').click();
  await expect(page.getByTestId('message')).toContainText('Vastgelegd');
  await expect(page.getByTestId('pending')).toHaveCount(0);
}

async function fileText(request: APIRequestContext): Promise<string> {
  const res = await request.get('/api/v1/basis/yaml');
  expect(res.ok()).toBeTruthy();
  return res.text();
}

test('S1 add, change and delete a perspective', async ({ page, request }) => {
  const name = `finance-${run}`;
  await open(page);
  await editor(page, 'Perspective');
  await page.getByTestId('f-title').fill(`Financiën ${run}`);
  await page.getByTestId('f-name').fill(name);
  await submit(page);
  await save(page);
  expect(await fileText(request)).toContain(`name: ${name}`);

  await editor(page, 'Perspective', name);
  await page.getByTestId('f-title').fill(`Geld ${run}`);
  await submit(page);
  await save(page);
  expect(await fileText(request)).toContain(`title: Geld ${run}`);

  await editor(page, 'Perspective', name);
  await page.getByTestId('remove').click();
  await expect(page.getByTestId('save')).toBeEnabled();
  await save(page);
  expect(await fileText(request)).not.toContain(`name: ${name}`);
});

test('S1 a principle with a policy (two principles), in a gate, with a step', async ({ page, request }) => {
  const principle = `observability-${run}`;
  const policy = `logs-central-${run}`;
  const step = `log-check-${run}`;
  await open(page);

  await editor(page, 'Principle');
  await page.getByTestId('f-statement').fill(`Observability ${run}`);
  await page.getByTestId('f-name').fill(principle);
  await add(page);

  await editor(page, 'Policy');
  await page.getByTestId('f-title').fill(`Logs centraal ${run}`);
  await page.getByTestId('f-name').fill(policy);
  await page.locator(`[data-testid="f-principles"] input[data-name="${principle}"]`).check();
  await page.locator('[data-testid="f-principles"] input[data-name="tdd"]').check();
  await page.locator('[data-testid="f-perspectives"] input[data-name="operations"]').check();
  await page.locator('[data-testid="f-gates"] input[data-name="build"]').check();
  await submit(page);

  await editor(page, 'Step');
  await page.getByTestId('f-title').fill(`Logcontrole ${run}`);
  await page.getByTestId('f-name').fill(step);
  await page.getByTestId('f-level').selectOption('subProduct');
  await page.getByTestId('f-policy').selectOption(policy);
  await page.getByTestId('f-gate').selectOption('build');
  await page.getByTestId('f-place').selectOption('after:integration-tests');
  await submit(page);
  await save(page);

  const text = await fileText(request);
  expect(text).toContain(`name: ${principle}`);
  expect(text).toContain(`principles:\n    - ${principle}\n    - tdd\n`);
  expect(text).toMatch(new RegExp(`afterSteps:\\n    - build\\n    - integration-tests\\n    - ${step}`));
  await page.getByRole('button', { name: 'Overzicht' }).click();
  await expect(page.getByTestId('policies')).toContainText(`Logs centraal ${run}`);
  await expect(page.getByTestId('steps')).toContainText(`Logcontrole ${run}`);
  // S6: per principle the policy is in both groups.
  await page.getByTestId('group-principle').click();
  await expect(page.locator(`[data-group="${principle}"]`)).toContainText(`Logs centraal ${run}`);
  await expect(page.locator('[data-group="tdd"]')).toContainText(`Logs centraal ${run}`);

  // Clean up: step, policy out of the gate, policy, principle; in one change.
  await editor(page, 'Step', step);
  await page.getByTestId('remove').click();
  await editor(page, 'Policy', policy);
  await page.locator('[data-testid="f-gates"] input[data-name="build"]').uncheck();
  await submit(page);
  await editor(page, 'Policy', policy);
  await page.getByTestId('remove').click();
  await editor(page, 'Principle', principle);
  await page.getByTestId('remove').click();
  await expect(page.getByTestId('save')).toBeEnabled();
  await save(page);
  expect(await fileText(request)).not.toContain(run);
});

test('S2 a policy can only get principles and perspectives that exist', async ({ page, request }) => {
  await open(page);
  const basis = await (await request.get('/api/v1/basis')).json();
  const principles = basis.docs.filter((d: { kind: string }) => d.kind === 'Principle').length;
  const perspectives = basis.docs.filter((d: { kind: string }) => d.kind === 'Perspective').length;
  await editor(page, 'Policy');
  await expect(page.locator('[data-testid="f-principles"] input')).toHaveCount(principles);
  await expect(page.locator('[data-testid="f-perspectives"] input')).toHaveCount(perspectives);

  // Past the screen: the backend refuses it too (check: reference).
  const res = await request.post('/api/v1/preview', {
    data: {
      baseVersion: basis.version,
      operations: [
        {
          op: 'add',
          kind: 'Policy',
          name: `ghost-${run}`,
          title: 'Spook',
          spec: { principles: ['does-not-exist'], perspectives: ['nope'] },
        },
      ],
    },
  });
  expect(res.status()).toBe(200);
  const preview = await res.json();
  expect(preview.canSave).toBe(false);
  expect(preview.check.findings.filter((f: { rule: string }) => f.rule === 'reference')).toHaveLength(2);
});

test('S3a a policy without a principle or perspective stops', async ({ page }) => {
  await open(page);
  await editor(page, 'Policy');
  await page.getByTestId('f-title').fill(`Zonder waarom ${run}`);
  await page.getByTestId('f-name').fill(`no-why-${run}`);
  await page.getByTestId('submit').click();
  await expect(page.getByTestId('pending')).toContainText('Vastleggen kan niet');
  await expect(page.getByTestId('save')).toBeDisabled();
  await page.getByTestId('tab-check').click();
  const findings = page.getByTestId('findings').locator('tr', { hasText: `Policy/no-why-${run}` });
  await expect(findings.filter({ hasText: 'geen principle' })).toContainText('stopt');
  await expect(findings.filter({ hasText: 'geen perspectief' })).toContainText('stopt');
  await page.getByRole('button', { name: 'Verwerpen' }).click();
  await expect(page.getByTestId('pending')).toHaveCount(0);
});

test('S3a without an explain FCD-policy stops; S3b with an explain it goes on', async ({ page, request }) => {
  const policy = `half-${run}`;
  await open(page);
  await editor(page, 'Policy');
  await page.getByTestId('f-title').fill(`Half ${run}`);
  await page.getByTestId('f-name').fill(policy);
  await page.locator('[data-testid="f-principles"] input[data-name="tdd"]').check();
  await page.locator('[data-testid="f-perspectives"] input[data-name="testing"]').check();
  await page.getByTestId('f-open').fill('Nog in te vullen');
  await page.getByTestId('submit').click();

  // S3a: the change stops; saving is not possible.
  await expect(page.getByTestId('pending')).toContainText('Vastleggen kan niet');
  await expect(page.getByTestId('save')).toBeDisabled();
  await page.getByTestId('tab-check').click();
  const finding = page.getByTestId('findings').locator('tr', { hasText: `Policy/${policy}` });
  await expect(finding).toContainText('stopt');

  // S3b: an explain, approved by sim007, lets it go on; it goes along in the output.
  await finding.getByRole('button', { name: 'Explain toevoegen' }).click();
  await expect(page.getByTestId('f-rule')).toHaveValue('open');
  // An explain refers to its policy only: there is no object field.
  await expect(page.getByTestId('f-subject')).toHaveCount(0);
  await page.getByTestId('f-type').selectOption('deviation');
  await page.getByTestId('f-reason').fill('Volgende iteratie');
  await page.getByTestId('f-approve').check();
  await submit(page);
  await page.getByTestId('tab-check').click();
  await expect(page.getByTestId('findings').locator('tr', { hasText: `Policy/${policy}` })).toContainText('explain');
  await save(page);
  const text = await fileText(request);
  expect(text).toContain(`policy: ${policy}`);
  expect(text).toContain('reason: Volgende iteratie');
  expect(text).toMatch(new RegExp(`policy: ${policy}\\n  type: deviation\\n`));
  expect(text).toContain('approver: sim007');

  // Clean up: the explain and the policy, in one change.
  await page.getByRole('button', { name: 'Bewerken' }).click();
  await page.getByTestId('kind').selectOption('Explanation');
  await page.getByTestId('explain-policy').selectOption(policy);
  // One choice, the policy: its only explain opens in the form.
  await expect(page.getByTestId('policy-explains').locator('tbody tr')).toHaveCount(1);
  await page.getByTestId('remove').click();
  await editor(page, 'Policy', policy);
  await page.getByTestId('remove').click();
  await expect(page.getByTestId('save')).toBeEnabled();
  await save(page);
  expect(await fileText(request)).not.toContain(policy);
});

test('S4 the output has what FCD-pipeline and FCD-dashboard read', async ({ request }) => {
  const text = await fileText(request);
  expect(text).toContain('apiVersion: fcd/v0');
  expect(text).toMatch(/kind: Pipeline\nmetadata:\n  name: pipeline\n  title: Pipeline\nspec:\n  steps:\n/);
  for (const step of ['vulnerabilities', 'secrets', 'configuration', 'freshness']) {
    expect(text).toContain(`  name: ${step}\n`);
  }
  expect(text).toMatch(/name: human\n  title: Goedkeuring\nspec:\n  policies:\n(    - .*\n)+  beforeSteps:\n    - static-check\n    - release/);
  expect(text).toMatch(/name: code\n  title: Codegate\nspec:\n  policies:\n(    - .*\n)+  afterSteps:\n    - static-check\n    - unit-tests\n    - contract-test/);
  const check = await (await request.get('/api/v1/check')).json();
  expect(check.ok).toBe(true);
});

test('S5 a fault seen in the pipeline is fixed in FCD-policy, and all runs again', async ({ page, request }) => {
  await open(page);
  // The fault (as the pipeline would show it): Unittests on the level of the subproduct, not per container.
  await editor(page, 'Step', 'unit-tests');
  await page.getByTestId('f-level').selectOption('subProduct');
  await submit(page);
  await save(page);
  expect(await fileText(request)).toMatch(/name: unit-tests\n  title: Unittests\nspec:\n  level: subProduct/);

  // Back to the source: fixed in FCD-policy; the output is right again.
  await editor(page, 'Step', 'unit-tests');
  await page.getByTestId('f-level').selectOption('container');
  await submit(page);
  await save(page);
  expect(await fileText(request)).toMatch(/name: unit-tests\n  title: Unittests\nspec:\n  level: container/);
  await expect(page.getByTestId('status')).toContainText('Juist en volledig');
});

test('S6 a preview shows the change before saving, and the overview is readable', async ({ page, request }) => {
  await open(page);
  const before = await fileText(request);
  await editor(page, 'Perspective', 'ai');
  await page.getByTestId('f-title').fill(`AI ${run}`);
  await page.getByTestId('submit').click();
  const diff = page.getByTestId('diff');
  await expect(diff.locator('.del', { hasText: '  title: AI' }).first()).toBeVisible();
  await expect(diff.locator('.add', { hasText: `  title: AI ${run}` })).toBeVisible();
  // Nothing is written until Vastleggen.
  expect(await fileText(request)).toBe(before);
  await page.getByRole('button', { name: 'Verwerpen' }).click();
  await expect(page.getByTestId('pending')).toHaveCount(0);
  expect(await fileText(request)).toBe(before);

  // The readable overview: tables like the document.
  await page.getByRole('button', { name: 'Overzicht' }).click();
  await expect(page.getByTestId('policies')).toContainText('Unittesten');
  await expect(page.getByTestId('principles')).toContainText('Contract first');
  await expect(page.getByTestId('perspectives')).toContainText('Testen');
  await page.getByTestId('group-perspective').click();
  await expect(page.locator('[data-group="testing"]')).toContainText('Unittesten');
  await page.getByTestId('group-policy').click();
  await page.getByTestId('explain-filter-not-applicable').click();
  await expect(page.getByTestId('explains').locator('tbody tr')).toHaveCount(0);
  await page.getByTestId('explain-filter-deviation').click();
  await expect(page.getByTestId('explains')).toContainText('Afwijking');
  await expect(page.getByTestId('gates').locator('tbody tr').first()).toContainText('Goedkeuring');
  await expect(page.getByTestId('steps')).toContainText('Kwetsbaarheden');
  await page.getByRole('button', { name: 'YAML' }).click();
  await expect(page.getByTestId('yaml')).toContainText('kind: Policy');
});
