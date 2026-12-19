import fs from 'node:fs';
import path from 'node:path';

const base = process.env.BASE_URL || 'http://localhost:8080';
const root = process.cwd();
const runId = Date.now().toString().slice(-8);

async function request(method, url, { token, json, form, headers = {} } = {}) {
  const h = { ...headers };
  if (token) h.Authorization = `Bearer ${token}`;
  let body;
  if (json !== undefined) {
    h['Content-Type'] = 'application/json';
    body = JSON.stringify(json);
  } else if (form) {
    body = form;
  }
  const response = await fetch(base + url, { method, headers: h, body });
  const text = await response.text();
  let data;
  try { data = JSON.parse(text); } catch { data = text; }
  if (!response.ok) {
    throw new Error(`${method} ${url} -> ${response.status}: ${text}`);
  }
  return data;
}

const login = await request('POST', '/api/auth/login', {
  json: { username: 'admin', password: 'admin123' },
});
const token = login.data.token;
console.log('login ok, roles=', login.data.roles.join(','));

const tree = await request('GET', '/api/departments/tree', { token });
console.log('department tree roots=', tree.data.length);

const employeeNo = `E2${runId}`;
const created = await request('POST', '/api/employees', {
  token,
  json: {
    employeeNo,
    name: '冒烟测试员工',
    deptId: 5,
    position: 'Java 开发工程师',
    email: 'smoke@example.com',
    mobile: '13900000009',
    hireDate: '2026-12-19',
  },
});
const employeeId = created.data.id;
console.log('onboard ok', employeeNo, 'id=', employeeId, 'status=', created.data.status);

const confirmed = await request('POST', `/api/employees/${employeeId}/confirm`, {
  token,
  json: {},
});
console.log('confirm ok, status=', confirmed.data.status);

const transferred = await request('POST', `/api/employees/${employeeId}/transfer`, {
  token,
  json: {
    deptId: 6,
    position: '后端开发工程师',
    effectiveDate: '2026-12-19',
    remark: 'smoke test',
  },
});
console.log('transfer ok, deptId=', transferred.data.deptId, 'deptName=', transferred.data.deptName);

const changes = await request('GET', `/api/employees/${employeeId}/changes`, { token });
console.log('changes=', changes.data.map(c => c.changeType).join(','));

const csv = fs.readFileSync(path.join(root, 'samples', 'employees-with-errors.csv'));
const migrationKey = `smoke-mig-${Date.now()}`;
async function migrate() {
  const form = new FormData();
  form.append('file', new Blob([csv], { type: 'text/csv' }), 'employees-with-errors.csv');
  return request('POST', '/api/migrations/employees', {
    token,
    form,
    headers: { 'Idempotency-Key': migrationKey },
  });
}
const migration = await migrate();
console.log('migration batch=', migration.data.batch.batchNo,
  'status=', migration.data.batch.status,
  'success=', migration.data.batch.successCount,
  'failed=', migration.data.batch.failedCount);
const migrationReplay = await migrate();
if (migrationReplay.data.batch.batchNo !== migration.data.batch.batchNo) {
  throw new Error('migration idempotency replay returned a different batch');
}
console.log('migration replay ok (same batch)');

const integrationKey = `smoke-int-${Date.now()}`;
async function sync() {
  return request('POST', '/api/integrations/FEISHU/sync', {
    token,
    json: { employeeIds: [1, 2] },
    headers: { 'Idempotency-Key': integrationKey },
  });
}
const integration = await sync();
console.log('integration task=', integration.data.taskNo,
  'status=', integration.data.status,
  'success=', integration.data.successCount);
const integrationReplay = await sync();
if (integrationReplay.data.taskNo !== integration.data.taskNo) {
  throw new Error('integration idempotency replay returned a different task');
}
console.log('integration replay ok (same task)');

const audits = await request('GET', '/api/audit-logs?page=1&size=20', { token });
console.log('audit total=', audits.data.total);

console.log('SMOKE TEST PASSED');
