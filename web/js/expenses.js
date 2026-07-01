/* expenses.js */
buildSidebar('expenses');
let allExpenses = [], categories = [];

async function init() {
  document.getElementById('exp_date').value = new Date().toISOString().split('T')[0];
  const [expRes, catRes] = await Promise.all([
    API.get('/api/expenses'),
    API.get('/api/expense-categories')
  ]);
  categories = (catRes && catRes.data) ? catRes.data : [];
  allExpenses = (expRes && expRes.data) ? expRes.data : [];

  const catSel = document.getElementById('exp_cat');
  catSel.innerHTML = categories.map(c => `<option value="${c.id}">${escHtml(c.name)}</option>`).join('');

  const catFilter = document.getElementById('catFilter');
  catFilter.innerHTML = '<option value="">All Categories</option>' +
    categories.map(c => `<option value="${c.id}">${escHtml(c.name)}</option>`).join('');

  renderTable(allExpenses);
  updateSummary(allExpenses);
}

function updateSummary(data) {
  const total    = data.reduce((s,e) => s + parseFloat(e.amount||0), 0);
  const approved = data.filter(e => e.isApproved).reduce((s,e) => s + parseFloat(e.amount||0), 0);
  const pending  = data.filter(e => !e.isApproved).reduce((s,e) => s + parseFloat(e.amount||0), 0);
  const tax      = data.reduce((s,e) => s + parseFloat(e.taxAmount||0), 0);
  document.getElementById('totalAmt').textContent    = Fmt.currency(total);
  document.getElementById('approvedAmt').textContent = Fmt.currency(approved);
  document.getElementById('pendingAmt').textContent  = Fmt.currency(pending);
  document.getElementById('taxAmt').textContent      = Fmt.currency(tax);
}

function renderTable(data) {
  document.getElementById('expCount').textContent = `${data.length} expense(s)`;
  const tbody = document.getElementById('expTable');
  if (!data.length) {
    tbody.innerHTML = `<tr><td colspan="8"><div class="empty-state"><div class="empty-icon">📋</div><h3>No expenses found</h3></div></td></tr>`;
    return;
  }
  tbody.innerHTML = data.map(e => `
    <tr>
      <td>${Fmt.date(e.expenseDate)}</td>
      <td><span class="badge badge-secondary">${escHtml(e.categoryName||'')}</span></td>
      <td>${escHtml(e.description)}</td>
      <td><strong>${Fmt.currency(e.amount)}</strong></td>
      <td style="color:var(--text-muted)">${Fmt.currency(e.taxAmount)}</td>
      <td style="font-size:.78rem;color:var(--text-muted)">${escHtml(e.referenceNumber||'—')}</td>
      <td>${e.isApproved
        ? '<span class="badge badge-success">✅ Approved</span>'
        : '<span class="badge badge-warning">⏳ Pending</span>'}</td>
      <td>
        <div class="flex gap-2">
          <button class="btn btn-secondary btn-sm" onclick="editExpense(${e.id})">✏️</button>
          ${!e.isApproved && Auth.isManager()
            ? `<button class="btn btn-success btn-sm" onclick="approveExpense(${e.id})">✅</button>` : ''}
          <button class="btn btn-danger btn-sm" onclick="deleteExpense(${e.id})">🗑</button>
        </div>
      </td>
    </tr>`).join('');
}

function filterExpenses() {
  const q        = document.getElementById('searchInput').value.toLowerCase();
  const catId    = document.getElementById('catFilter').value;
  const approved = document.getElementById('approvedFilter').value;
  const filtered = allExpenses.filter(e =>
    (!q || (e.description||'').toLowerCase().includes(q) || (e.categoryName||'').toLowerCase().includes(q)) &&
    (!catId || String(e.categoryId) === catId) &&
    (approved === '' || String(e.isApproved ? 1 : 0) === approved)
  );
  renderTable(filtered);
  updateSummary(filtered);
}

function openExpenseModal(exp) {
  document.getElementById('expModalTitle').textContent = exp ? 'Edit Expense' : 'Add Expense';
  document.getElementById('expId').value       = exp ? exp.id : '';
  document.getElementById('exp_cat').value     = exp ? exp.categoryId : (categories[0]?.id || '');
  document.getElementById('exp_date').value    = exp ? exp.expenseDate : new Date().toISOString().split('T')[0];
  document.getElementById('exp_desc').value    = exp ? exp.description : '';
  document.getElementById('exp_amount').value  = exp ? exp.amount : '';
  document.getElementById('exp_tax').value     = exp ? exp.taxAmount : '0';
  document.getElementById('exp_ref').value     = exp ? (exp.referenceNumber||'') : '';
  openModal('expModal');
}

async function editExpense(id) {
  const res = await API.get(`/api/expenses/${id}`);
  if (res && res.success) openExpenseModal(res.data);
}

async function saveExpense() {
  const id   = document.getElementById('expId').value;
  const desc = document.getElementById('exp_desc').value.trim();
  const amt  = document.getElementById('exp_amount').value;
  const date = document.getElementById('exp_date').value;
  const cat  = document.getElementById('exp_cat').value;
  if (!desc || !amt || !date || !cat) { Toast.error('Category, date, description and amount are required'); return; }

  const body = {
    categoryId:      cat,
    description:     desc,
    amount:          amt,
    taxAmount:       document.getElementById('exp_tax').value || '0',
    expenseDate:     date,
    referenceNumber: document.getElementById('exp_ref').value
  };

  const res = id
    ? await API.put(`/api/expenses/${id}`, body)
    : await API.post('/api/expenses', body);

  if (res && res.success) {
    Toast.success(id ? 'Expense updated!' : 'Expense added!');
    closeModal('expModal');
    await init();
  } else {
    Toast.error(res?.message || 'Save failed');
  }
}

async function approveExpense(id) {
  const res = await API.post(`/api/expenses/${id}/approve`, {});
  if (res && res.success) { Toast.success('Expense approved!'); await init(); }
  else Toast.error(res?.message || 'Approval failed');
}

async function deleteExpense(id) {
  if (!confirm('Delete this expense?')) return;
  const res = await API.delete(`/api/expenses/${id}`);
  if (res && res.success) { Toast.success('Deleted'); await init(); }
  else Toast.error(res?.message || 'Delete failed');
}

function escHtml(s) { return String(s||'').replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;'); }
init();
