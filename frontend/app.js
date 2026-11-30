import { api } from './api.mjs';
const $ = selector => document.querySelector(selector);
const state = { users: [], items: [], rentals: [] };
let page = 'users';
let loaded = false;
const escape = value => String(value ?? '').replace(/[&<>"']/g, char => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[char]));
const amount = value => Number(value).toFixed(2);
const names = { items: 'Items', rentals: 'Rentals', users: 'Users' };
const singular = { items: 'item', rentals: 'rental', users: 'user' };
const symbols = { BOOK: '▤', ELECTRONICS: '▣', TOOLS: '⚒', SPORTS: '◉', OTHER: '◇' };
const day = offset => {
  const value = new Date();
  value.setDate(value.getDate() + offset);
  return `${value.getFullYear()}-${String(value.getMonth() + 1).padStart(2, '0')}-${String(value.getDate()).padStart(2, '0')}`;
};
function notify(message, error = false) {
  $('#notice').hidden = false;
  $('#notice').textContent = message;
  $('#notice').dataset.error = String(error);
}

async function load() {
  $('#refresh').disabled = true;
  $('#records').setAttribute('aria-busy', 'true');
  try {
    const results = await Promise.all(['users', 'items', 'rentals'].map(resource => api(resource)));
    if (results.some(result => !Array.isArray(result))) throw new Error('Unexpected response from the backend.');
    [state.users, state.items, state.rentals] = results;
    loaded = true;
    $('#connection').textContent = 'Connected';
    $('#connection').dataset.offline = 'false';
    render();
    return true;
  } catch (error) {
    $('#connection').textContent = 'Backend unavailable';
    $('#connection').dataset.offline = 'true';
    notify(`${error.message} Start the backend and select Refresh.`, true);
    if (!loaded) $('#records').innerHTML = '<div class="empty"><strong>Not connected</strong>Start the backend to load your users, items, and rentals.</div>';
    return false;
  } finally {
    $('#refresh').disabled = false;
    $('#records').setAttribute('aria-busy', 'false');
  }
}
function badge(text, muted = false) { return `<span class="pill ${muted ? 'muted' : ''}">${escape(text)}</span>`; }
function render() {
  const resource = page;
  const query = $('#search').value.toLowerCase().trim();
  const filter = $('#filter').value;
  let rows = state[resource].filter(record => {
    const user = state.users.find(user => user.id === record.userId);
    const item = state.items.find(item => item.id === record.itemId);
    const matches = JSON.stringify([record, user?.name, item?.title]).toLowerCase().includes(query);
    const status = resource === 'items' ? (record.available ? 'available' : 'unavailable') : record.status;
    return matches && (filter === 'all' || status === filter);
  });
  $('#record-count').textContent = `${rows.length} ${resource}`;
  if (!rows.length) {
    $('#records').innerHTML = `<div class="empty"><strong>${query || filter !== 'all' ? 'No matching records' : `No ${resource} yet`}</strong>${query || filter !== 'all' ? 'Try another search or filter.' : 'Use the button above to add your first record.'}</div>`;
    return;
  }
  let headers, body;
  if (resource === 'items') {
    headers = ['Item', 'Category', 'Daily rate', 'Availability', 'Action'];
    body = rows.map(item => `<tr><td><strong>${escape(item.title)}</strong><small>${escape(item.description || '')}</small></td><td>${escape(item.category)}</td><td>${amount(item.dailyRate)}</td><td>${badge(item.available ? 'Available' : 'Rented out', !item.available)}</td><td><button class="row-action" data-rent="${item.id}" ${item.available ? '' : 'disabled'}>Rent item</button></td></tr>`).join('');
  } else if (resource === 'users') {
    headers = ['User', 'Email', 'User ID'];
    body = rows.map(user => `<tr><td><div class="person"><span class="avatar" aria-hidden="true">${escape(user.name.slice(0, 2).toUpperCase())}</span><strong>${escape(user.name)}</strong></div></td><td>${escape(user.email)}</td><td>#${escape(user.id)}</td></tr>`).join('');
  } else {
    headers = ['Item', 'User', 'Rental dates', 'Total cost', 'Status', 'Action'];
    body = rows.map(rental => {
      const item = state.items.find(item => item.id === rental.itemId);
      const user = state.users.find(user => user.id === rental.userId);
      return `<tr><td><strong>${escape(item?.title || `Item #${rental.itemId}`)}</strong><small>Rental #${escape(rental.id)}</small></td><td>${escape(user?.name || `User #${rental.userId}`)}</td><td>${escape(rental.startDate)}<small>to ${escape(rental.dueDate)}</small></td><td>${amount(rental.totalCost)}</td><td>${badge(rental.status, rental.status !== 'ACTIVE')}</td><td>${rental.status === 'ACTIVE' ? `<button class="row-action" data-return="${rental.id}">Return item</button>` : '—'}</td></tr>`;
    }).join('');
  }
  $('#records').innerHTML = `<div class="table-wrap"><table><caption class="sr-only">${names[resource]}</caption><thead><tr>${headers.map(title => `<th scope="col">${title}</th>`).join('')}</tr></thead><tbody>${body}</tbody></table></div>`;
}
function navigate() {
  const route = location.hash.slice(1);
  page = Object.hasOwn(names, route) ? route : 'users';
  $('#page-title').textContent = names[page];
  $('#page-subtitle').textContent = { items: 'See what is available and add items to your inventory.', users: 'The people who rent from you.', rentals: 'Keep track of checkouts and returns.' }[page];
  document.querySelectorAll('nav a').forEach(link => {
    if (link.hash === `#${page}`) link.setAttribute('aria-current', 'page');
    else link.removeAttribute('aria-current');
  });
  $('#editor').hidden = true;
  $('#new-record').textContent = page === 'rentals' ? 'New rental' : `Add ${singular[page]}`;
  $('#search').value = '';
  $('#search').placeholder = `Search ${page}…`;
  const options = page === 'items' ? [['available', 'Available'], ['unavailable', 'Rented out']] : [['ACTIVE', 'Active'], ['RETURNED', 'Returned'], ['CANCELLED', 'Cancelled']];
  $('#filter').innerHTML = '<option value="all">All statuses</option>' + options.map(([value, label]) => `<option value="${value}">${label}</option>`).join('');
  $('#filter-field').hidden = page === 'users';
  render();
  $('#page-title').focus({ preventScroll: true });
}
function field(name, label, control) { return `<div class="field"><label for="${name}">${label}</label>${control}</div>`; }
function openForm(resource, itemId = '') {
  if (!loaded) { notify('Connect to the backend before adding records.', true); return; }
  if (resource === 'rentals' && (!state.users.length || !state.items.some(item => item.available))) {
    notify('Add a user and an available item before creating a rental.', true); return;
  }
  let fields;
  if (resource === 'users') fields = field('name', 'Name (required)', '<input id="name" name="name" autocomplete="name" maxlength="120" required>') + field('email', 'Email (required)', '<input id="email" name="email" type="email" autocomplete="email" maxlength="255" required>');
  if (resource === 'items') fields = field('title', 'Item name (required)', '<input id="title" name="title" maxlength="200" required>') + field('category', 'Category (required)', '<select id="category" name="category">' + Object.keys(symbols).map(category => `<option>${category}</option>`).join('') + '</select>') + field('dailyRate', 'Daily rate (required)', '<input id="dailyRate" name="dailyRate" type="number" min="0" max="99999999.99" step="0.01" required>') + field('description', 'Description', '<textarea id="description" name="description" maxlength="10000"></textarea>');
  if (resource === 'rentals') fields = field('userId', 'User (required)', `<select id="userId" name="userId" required><option value="">Choose a user</option>${state.users.map(user => `<option value="${user.id}">${escape(user.name)} · ${escape(user.email)}</option>`).join('')}</select>`) + field('itemId', 'Available item (required)', `<select id="itemId" name="itemId" required><option value="">Choose an item</option>${state.items.filter(item => item.available).map(item => `<option value="${item.id}" ${String(item.id) === String(itemId) ? 'selected' : ''}>${escape(item.title)} · ${amount(item.dailyRate)} / day</option>`).join('')}</select>`) + field('startDate', 'Start date (required)', `<input id="startDate" name="startDate" type="date" min="1000-01-01" max="9999-12-30" value="${day(0)}" required>`) + field('dueDate', 'Due date (required)', `<input id="dueDate" name="dueDate" type="date" min="1000-01-02" max="9999-12-31" value="${day(1)}" required aria-describedby="date-help">`);
  const editor = $('#editor');
  editor.innerHTML = `<div class="editor-header"><h2 id="editor-title">Add ${singular[resource]}</h2><button class="secondary" type="button" id="close-editor">Close</button></div><form id="record-form" aria-labelledby="editor-title"><div class="form-grid">${fields}</div>${resource === 'rentals' ? '<p class="form-hint" id="date-help">The due date is exclusive. An item becomes unavailable as soon as a rental is created.</p><p class="estimate" id="estimate"></p>' : ''}<p id="form-error" class="form-error" role="alert"></p><div class="form-actions"><button type="submit">${resource === 'rentals' ? 'Create rental' : `Save ${singular[resource]}`}</button></div></form>`;
  editor.hidden = false;
  $('#close-editor').onclick = () => { editor.hidden = true; $('#new-record').focus(); };
  const form = $('#record-form');
  form.querySelector('input,select').focus();
  editor.scrollIntoView({ block: 'nearest', behavior: 'smooth' });
  function estimate() {
    const start = form.elements.startDate;
    const due = form.elements.dueDate;
    due.setCustomValidity('');
    const days = (Date.parse(due.value) - Date.parse(start.value)) / 86400000;
    const item = state.items.find(item => String(item.id) === form.elements.itemId.value);
    $('#estimate').textContent = item && days > 0 ? `Estimated cost: ${amount(days * Number(item.dailyRate))} for ${days} day${days === 1 ? '' : 's'}` : 'Choose an item and valid dates to see the estimated cost.';
  }
  if (resource === 'rentals') { form.addEventListener('input', estimate); estimate(); }
  form.addEventListener('submit', async event => {
    event.preventDefault();
    $('#form-error').textContent = '';
    const data = Object.fromEntries(new FormData(form));
    if (resource === 'rentals') {
      if (data.dueDate <= data.startDate) { form.elements.dueDate.setCustomValidity('Choose a due date after the start date.'); form.elements.dueDate.reportValidity(); return; }
      data.userId = Number(data.userId); data.itemId = Number(data.itemId);
    }
    if (resource === 'items') data.dailyRate = Number(data.dailyRate);
    const button = form.querySelector('[type="submit"]');
    button.disabled = true;
    try {
      await api(resource, 'POST', data);
      editor.hidden = true;
      notify(`${singular[resource][0].toUpperCase() + singular[resource].slice(1)} saved.`);
      await load();
      $('#new-record').focus();
    } catch (error) { $('#form-error').textContent = error.message; }
    finally { button.disabled = false; }
  });
}
$('#new-record').onclick = () => openForm(page);
$('#refresh').onclick = async () => { $('#notice').hidden = true; await load(); };
$('#search').addEventListener('input', render);
$('#filter').addEventListener('change', render);
$('#records').addEventListener('click', async event => {
  const button = event.target.closest('button');
  if (!button) return;
  if (button.dataset.rent) { openForm('rentals', button.dataset.rent); return; }
  if (button.dataset.return) {
    button.disabled = true;
    try { await api(`rentals/${button.dataset.return}/return`, 'PATCH'); notify('Rental returned. The item is available again.'); await load(); }
    catch (error) { notify(error.message, true); button.disabled = false; }
  }
});
window.addEventListener('hashchange', navigate);
navigate();
load();
