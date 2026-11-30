const operations = [];
const user = { name: 'Test renter', email: 'renter@example.com' };
const item = { title: 'Camera', description: 'Test rental item', category: 'ELECTRONICS', dailyRate: 12.50 };
const today = new Date();
const tomorrow = new Date(today);
tomorrow.setDate(today.getDate() + 1);
const date = value => `${value.getFullYear()}-${String(value.getMonth() + 1).padStart(2, '0')}-${String(value.getDate()).padStart(2, '0')}`;
for (const [resource, sample] of [['users', user], ['items', item], ['rentals', { userId: 1, itemId: 1, startDate: date(today), dueDate: date(tomorrow) }]]) {
  operations.push(
    { label: `List ${resource}`, method: 'GET', path: resource },
    { label: `Get ${resource} by ID`, method: 'GET', path: `${resource}/{id}` },
    { label: `Create ${resource}`, method: 'POST', path: resource, body: sample }
  );
  if (resource !== 'rentals') operations.push(
    { label: `Update ${resource}`, method: 'PUT', path: `${resource}/{id}`, body: sample },
    { label: `Delete ${resource}`, method: 'DELETE', path: `${resource}/{id}` }
  );
}
operations.push({ label: 'Return rental', method: 'PATCH', path: 'rentals/{id}/return' });
const form = document.querySelector('#request-form');
const select = document.querySelector('#operation');
const recordId = document.querySelector('#record-id');
const body = document.querySelector('#request-body');
const status = document.querySelector('#status');
const output = document.querySelector('#response');
const send = document.querySelector('#send');
for (const [index, operation] of operations.entries()) select.add(new Option(operation.label, index));
const current = () => operations[Number(select.value)];
const path = () => `/api/v1/${current().path.replace('{id}', encodeURIComponent(recordId.value))}`;
function showOperation() {
  const operation = current();
  const needsId = operation.path.includes('{id}');
  document.querySelector('#id-field').hidden = !needsId;
  recordId.disabled = !needsId;
  recordId.required = needsId;
  document.querySelector('#body-field').hidden = !operation.body;
  body.disabled = !operation.body;
  body.value = operation.body ? JSON.stringify(operation.body, null, 2) : '';
  document.querySelector('#endpoint').textContent = `${operation.method} ${path()}`;
}
select.addEventListener('change', showOperation);
recordId.addEventListener('input', () => { document.querySelector('#endpoint').textContent = `${current().method} ${path()}`; });
form.addEventListener('submit', async event => {
  event.preventDefault();
  const operation = current();
  status.dataset.error = 'false';
  try {
    const payload = operation.body ? JSON.stringify(JSON.parse(body.value)) : undefined;
    send.disabled = true;
    status.textContent = 'Sending request…';
    output.textContent = '';
    const start = performance.now();
    const response = await fetch(path(), {
      method: operation.method,
      headers: { Accept: 'application/json', ...(payload ? { 'Content-Type': 'application/json' } : {}) },
      body: payload,
      signal: AbortSignal.timeout(15000)
    });
    const text = await response.text();
    status.textContent = `${response.status} ${response.statusText} · ${Math.round(performance.now() - start)} ms`;
    status.dataset.error = String(!response.ok);
    try { output.textContent = JSON.stringify(JSON.parse(text), null, 2); }
    catch { output.textContent = text || '(Empty response body)'; }
  } catch (error) {
    status.dataset.error = 'true';
    if (error instanceof SyntaxError) { body.setAttribute('aria-invalid', 'true'); body.focus(); }
    status.textContent = error instanceof SyntaxError ? 'Invalid JSON: correct the request body.' : `Request failed: ${error.message}. Check that the API is running.`;
  } finally { send.disabled = false; }
});
showOperation();
body.addEventListener('input', () => body.removeAttribute('aria-invalid'));
