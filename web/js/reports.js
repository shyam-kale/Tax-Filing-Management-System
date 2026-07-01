/* reports.js */
buildSidebar('reports');

// Set defaults
const now   = new Date();
const y     = now.getFullYear();
const m     = String(now.getMonth()+1).padStart(2,'0');
document.getElementById('fin_start').value = `${y}-01-01`;
document.getElementById('fin_end').value   = `${y}-${m}-${String(now.getDate()).padStart(2,'0')}`;

// Populate year dropdown
const taxYearSel = document.getElementById('tax_year');
for (let yr = y; yr >= y-5; yr--) {
  taxYearSel.innerHTML += `<option value="${yr}" ${yr===y?'selected':''}>${yr}</option>`;
}

function switchTab(name, el) {
  ['financial','tax','aging'].forEach(t => {
    document.getElementById(`tab-${t}`).style.display = 'none';
  });
  document.querySelectorAll('.tab').forEach(t => t.classList.remove('active'));
  document.getElementById(`tab-${name}`).style.display = '';
  el.classList.add('active');
}

async function loadFinancial() {
  const start = document.getElementById('fin_start').value;
  const end   = document.getElementById('fin_end').value;
  if (!start || !end) { Toast.error('Select start and end dates'); return; }

  const res = await API.get(`/api/reports/financial?startDate=${start}&endDate=${end}`);
  if (!res || !res.success) { Toast.error('Failed to load report'); return; }

  const data = {};
  (res.data||[]).forEach(row => { data[row.category] = row.amount; });

  const income   = data['INCOME']         || 0;
  const expenses = data['EXPENSES']       || 0;
  const taxColl  = data['TAX_COLLECTED']  || 0;
  const payments = data['PAYMENTS_MADE']  || 0;
  const net      = income - expenses;

  document.getElementById('rep_income').textContent        = Fmt.currency(income);
  document.getElementById('rep_expenses').textContent      = Fmt.currency(expenses);
  document.getElementById('rep_tax_collected').textContent = Fmt.currency(taxColl);
  document.getElementById('rep_payments').textContent      = Fmt.currency(payments);
  document.getElementById('rep_net').textContent           = Fmt.currency(net);
  document.getElementById('rep_net').style.color           = net >= 0 ? 'var(--success)' : 'var(--danger)';

  document.getElementById('financialResult').style.display = '';

  // P&L statement
  document.getElementById('plStatement').innerHTML = `
    <table style="width:100%;border-collapse:collapse">
      <tbody>
        ${plRow('Revenue (Paid Invoices)', income, false, true)}
        ${plRow('Less: Total Expenses', expenses, true)}
        <tr><td colspan="3" style="padding:4px 0;border-top:2px solid var(--border)"></td></tr>
        ${plRow('Gross Profit', net, false, true, net<0)}
        ${plRow('Tax Collected (Output)', taxColl)}
        ${plRow('Payments Made', payments, true)}
        <tr><td colspan="3" style="padding:4px 0;border-top:2px solid var(--border)"></td></tr>
        ${plRow('Period: ' + Fmt.date(start) + ' → ' + Fmt.date(end), null)}
      </tbody>
    </table>`;
}

function plRow(label, amount, isDeduction, isBold, isRed) {
  if (amount === null) {
    return `<tr><td colspan="3" style="padding:8px 4px;font-size:.78rem;color:var(--text-muted)">${escHtml(label)}</td></tr>`;
  }
  const val = isDeduction ? `(${Fmt.currency(amount)})` : Fmt.currency(amount);
  const color = isRed ? 'var(--danger)' : (isBold ? 'var(--secondary)' : 'var(--text)');
  return `<tr>
    <td style="padding:8px 4px;${isBold?'font-weight:700':''}">${escHtml(label)}</td>
    <td style="width:40px;text-align:center;color:${isDeduction?'var(--danger)':'var(--success)'}">${isDeduction?'▼':'▲'}</td>
    <td style="padding:8px 4px;text-align:right;font-weight:${isBold?700:400};color:${color}">${val}</td>
  </tr>`;
}

async function loadTaxReport() {
  const year = document.getElementById('tax_year').value;
  const res  = await API.get(`/api/reports/tax?year=${year}`);
  if (!res || !res.success) { Toast.error('Failed to load tax report'); return; }

  const catBody = document.getElementById('taxCatTable');
  if (!res.taxByCategory || res.taxByCategory.length === 0) {
    catBody.innerHTML = `<tr><td colspan="3"><div class="empty-state"><div class="empty-icon">📊</div><h3>No tax data for ${year}</h3></div></td></tr>`;
  } else {
    catBody.innerHTML = res.taxByCategory.map(c => `
      <tr>
        <td>${escHtml(c.category)}</td>
        <td>${c.rate}%</td>
        <td><strong>${Fmt.currency(c.collected)}</strong></td>
      </tr>`).join('');
  }

  const retBody = document.getElementById('taxRetTable');
  if (!res.taxReturns || res.taxReturns.length === 0) {
    retBody.innerHTML = `<tr><td colspan="5"><div class="empty-state"><div class="empty-icon">📝</div><h3>No returns for ${year}</h3></div></td></tr>`;
  } else {
    retBody.innerHTML = res.taxReturns.map(r => `
      <tr>
        <td>${escHtml(r.periodName)}</td>
        <td>${Fmt.currency(r.taxLiability)}</td>
        <td>${Fmt.currency(r.taxPaid)}</td>
        <td style="color:${parseFloat(r.taxDue)>0?'var(--danger)':'var(--success)'};font-weight:700">${Fmt.currency(r.taxDue)}</td>
        <td>${Fmt.statusBadge(r.status)}</td>
      </tr>`).join('');
  }
}

async function loadAging() {
  const res = await API.get('/api/reports/invoices');
  if (!res || !res.success) { Toast.error('Failed to load aging report'); return; }
  const tbody = document.getElementById('agingTable');
  if (!res.data || res.data.length === 0) {
    tbody.innerHTML = `<tr><td colspan="6"><div class="empty-state"><div class="empty-icon">✅</div><h3>No overdue invoices</h3></div></td></tr>`;
    return;
  }
  tbody.innerHTML = res.data.map(r => `
    <tr>
      <td>${escHtml(r.clientName)}</td>
      <td><span class="font-mono" style="color:var(--primary)">${escHtml(r.invoiceNumber)}</span></td>
      <td><strong>${Fmt.currency(r.amount)}</strong></td>
      <td>${Fmt.date(r.dueDate)}</td>
      <td style="color:${r.daysOverdue>30?'var(--danger)':'var(--warning)'};font-weight:700">
        ${r.daysOverdue > 0 ? `${r.daysOverdue} days` : 'Due today'}
      </td>
      <td>${Fmt.statusBadge(r.status)}</td>
    </tr>`).join('');
}

function escHtml(s) { return String(s||'').replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;'); }
