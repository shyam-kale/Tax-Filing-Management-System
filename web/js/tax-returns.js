/* tax-returns.js */
buildSidebar('tax-returns');
let allReturns = [], periods = [];

async function init() {
  const [retRes, perRes] = await Promise.all([
    API.get('/api/tax-returns'),
    API.get('/api/tax-periods')
  ]);
  periods    = (perRes && perRes.data) ? perRes.data : [];
  allReturns = (retRes && retRes.data) ? retRes.data : [];

  const sel = document.getElementById('ret_period');
  sel.innerHTML = '<option value="">— Select Period —</option>' +
    periods.map(p => `<option value="${p.id}">${escHtml(p.periodName)} (Deadline: ${Fmt.date(p.filingDeadline)})</option>`).join('');

  renderTable(allReturns);
  updateSummary(allReturns);
}

function updateSummary(data) {
  document.getElementById('totalReturns').textContent     = data.length;
  document.getElementById('draftReturns').textContent     = data.filter(r => r.status === 'DRAFT').length;
  document.getElementById('submittedReturns').textContent = data.filter(r => r.status === 'SUBMITTED' || r.status === 'ACCEPTED').length;
  const totalDue = data.reduce((s,r) => s + parseFloat(r.taxDue||0), 0);
  document.getElementById('totalDue').textContent = Fmt.currency(totalDue);
}

function renderTable(data) {
  const tbody = document.getElementById('returnTable');
  if (!data.length) {
    tbody.innerHTML = `<tr><td colspan="10"><div class="empty-state"><div class="empty-icon">📝</div><h3>No tax returns yet</h3><p>File your first tax return</p></div></td></tr>`;
    return;
  }
  tbody.innerHTML = data.map(r => `
    <tr>
      <td><a href="#" onclick="viewReturn(${r.id});return false" style="font-weight:600;color:var(--primary)">${escHtml(r.returnNumber)}</a></td>
      <td>${escHtml(r.periodName||'—')}</td>
      <td>${Fmt.currency(r.totalIncome)}</td>
      <td>${Fmt.currency(r.totalExpenses)}</td>
      <td><strong>${Fmt.currency(r.taxableIncome)}</strong></td>
      <td>${Fmt.currency(r.taxLiability)}</td>
      <td>${Fmt.currency(r.taxPaid)}</td>
      <td style="${parseFloat(r.taxDue)>0?'color:var(--danger);font-weight:700':'color:var(--success);font-weight:700'}">${Fmt.currency(r.taxDue)}</td>
      <td>${Fmt.statusBadge(r.status)}</td>
      <td>
        <div class="flex gap-2">
          <button class="btn btn-secondary btn-sm" onclick="viewReturn(${r.id})">👁</button>
          ${r.status === 'DRAFT' ? `<button class="btn btn-warning btn-sm" onclick="editReturn(${r.id})">✏️</button>
          <button class="btn btn-success btn-sm" onclick="submitReturn(${r.id})">📤 Submit</button>` : ''}
        </div>
      </td>
    </tr>`).join('');
}

function calcReturnTotals() {
  const income   = parseFloat(document.getElementById('ret_income').value||0);
  const expenses = parseFloat(document.getElementById('ret_expenses').value||0);
  const paid     = parseFloat(document.getElementById('ret_paid').value||0);
  const taxable  = Math.max(0, income - expenses);
  const liability = parseFloat((taxable * 0.18).toFixed(2));
  const due       = parseFloat((liability - paid).toFixed(2));
  document.getElementById('calc_income').textContent    = Fmt.currency(income);
  document.getElementById('calc_expenses').textContent  = Fmt.currency(expenses);
  document.getElementById('calc_taxable').textContent   = Fmt.currency(taxable);
  document.getElementById('calc_liability').textContent = Fmt.currency(liability);
  document.getElementById('calc_paid').textContent      = Fmt.currency(paid);
  document.getElementById('calc_due').textContent       = Fmt.currency(due);
  document.getElementById('calc_due').style.color = due > 0 ? 'var(--danger)' : 'var(--success)';
}

async function saveReturn() {
  const periodId = document.getElementById('ret_period').value;
  if (!periodId) { Toast.error('Please select a tax period'); return; }

  const body = {
    periodId,
    totalIncome:   document.getElementById('ret_income').value   || '0',
    totalExpenses: document.getElementById('ret_expenses').value || '0',
    taxPaid:       document.getElementById('ret_paid').value     || '0',
    notes:         document.getElementById('ret_notes').value
  };

  const id  = document.getElementById('returnId').value;
  const res = id
    ? await API.put(`/api/tax-returns/${id}`, body)
    : await API.post('/api/tax-returns', body);

  if (res && res.success) {
    Toast.success(id ? 'Tax return updated!' : `Return ${res.returnNumber} saved!`);
    closeModal('returnModal');
    await init();
  } else {
    Toast.error(res?.message || 'Save failed');
  }
}

async function editReturn(id) {
  const res = await API.get(`/api/tax-returns/${id}`);
  if (!res || !res.success) return;
  const r = res.data;
  document.getElementById('returnModalTitle').textContent = 'Edit Tax Return';
  document.getElementById('returnId').value        = r.id;
  document.getElementById('ret_period').value      = r.periodId;
  document.getElementById('ret_income').value      = r.totalIncome;
  document.getElementById('ret_expenses').value    = r.totalExpenses;
  document.getElementById('ret_paid').value        = r.taxPaid;
  document.getElementById('ret_notes').value       = r.notes||'';
  calcReturnTotals();
  openModal('returnModal');
}

async function submitReturn(id) {
  if (!confirm('Submit this tax return for filing? This cannot be undone.')) return;
  const res = await API.post(`/api/tax-returns/${id}/submit`, {});
  if (res && res.success) {
    Toast.success('Tax return submitted successfully!');
    await init();
  } else {
    Toast.error(res?.message || 'Submission failed');
  }
}

async function viewReturn(id) {
  const res = await API.get(`/api/tax-returns/${id}`);
  if (!res || !res.success) return;
  const r = res.data;
  document.getElementById('viewReturnTitle').textContent = `Tax Return — ${r.returnNumber}`;
  document.getElementById('viewReturnBody').innerHTML = `
    <div class="grid-2" style="margin-bottom:20px">
      ${field('Return Number', r.returnNumber)} ${field('Period', r.periodName)}
      ${field('Status', Fmt.statusBadge(r.status))} ${field('Filed On', r.submissionDate ? Fmt.date(r.submissionDate) : '—')}
    </div>
    <div class="card" style="background:var(--surface2);padding:16px;margin-bottom:16px">
      <div class="card-title" style="margin-bottom:12px">Financial Summary</div>
      <div class="summary-row"><span>Total Income</span><span>${Fmt.currency(r.totalIncome)}</span></div>
      <div class="summary-row"><span>Total Expenses</span><span>${Fmt.currency(r.totalExpenses)}</span></div>
      <div class="summary-row"><span>Taxable Income</span><span><strong>${Fmt.currency(r.taxableIncome)}</strong></span></div>
      <div class="summary-row"><span>Tax Liability (18%)</span><span>${Fmt.currency(r.taxLiability)}</span></div>
      <div class="summary-row"><span>Tax Paid</span><span>${Fmt.currency(r.taxPaid)}</span></div>
      <div class="summary-row total"><span>Tax Due</span>
        <span style="color:${parseFloat(r.taxDue)>0?'var(--danger)':'var(--success)'}">${Fmt.currency(r.taxDue)}</span>
      </div>
    </div>
    ${r.notes ? `<p style="font-size:.82rem;color:var(--text-muted)">📝 ${escHtml(r.notes)}</p>` : ''}`;

  const footer = document.getElementById('viewReturnFooter');
  footer.innerHTML = `<button class="btn btn-secondary" onclick="closeModal('viewReturnModal')">Close</button>
    ${r.status === 'DRAFT' ? `<button class="btn btn-success" onclick="closeModal('viewReturnModal');submitReturn(${r.id})">📤 Submit Return</button>` : ''}`;
  openModal('viewReturnModal');
}

function field(label, value) {
  return `<div style="margin-bottom:12px">
    <p style="font-size:.75rem;color:var(--text-muted);font-weight:600;margin-bottom:2px;text-transform:uppercase">${label}</p>
    <p style="font-weight:500">${value||'—'}</p>
  </div>`;
}

function escHtml(s) { return String(s||'').replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;'); }
init();
