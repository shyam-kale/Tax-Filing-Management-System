/* payments.js */
buildSidebar('payments');
let allPayments = [];

async function init() {
  document.getElementById('pay_date').value = new Date().toISOString().split('T')[0];

  const [payRes, invRes] = await Promise.all([
    API.get('/api/payments'),
    API.get('/api/invoices')
  ]);

  allPayments = (payRes && payRes.data) ? payRes.data : [];

  // Populate invoice dropdown (unpaid only)
  const invoices = (invRes && invRes.data) ? invRes.data.filter(i => i.status !== 'PAID' && i.status !== 'CANCELLED') : [];
  const sel = document.getElementById('pay_invoiceId');
  sel.innerHTML = '<option value="">— None (Direct Payment) —</option>' +
    invoices.map(i => `<option value="${i.id}">${escHtml(i.invoiceNumber)} — ${escHtml(i.clientName)} (${Fmt.currency(i.totalAmount)})</option>`).join('');

  renderTable(allPayments);
  updateSummary(allPayments);
}

function updateSummary(data) {
  const paid    = data.filter(p => p.status === 'COMPLETED').reduce((s,p) => s + parseFloat(p.amount||0), 0);
  const pending = data.filter(p => p.status === 'PENDING').reduce((s,p) => s + parseFloat(p.amount||0), 0);
  document.getElementById('totalPaid').textContent    = Fmt.currency(paid);
  document.getElementById('totalPending').textContent = Fmt.currency(pending);
  document.getElementById('totalTxn').textContent     = data.length;
}

function renderTable(data) {
  const tbody = document.getElementById('payTable');
  if (!data.length) {
    tbody.innerHTML = `<tr><td colspan="7"><div class="empty-state"><div class="empty-icon">💳</div><h3>No payments recorded</h3></div></td></tr>`;
    return;
  }
  tbody.innerHTML = data.map(p => `
    <tr>
      <td><span class="font-mono" style="color:var(--primary);font-size:.82rem">${escHtml(p.paymentNumber)}</span></td>
      <td>${p.invoiceNumber ? `<span class="font-mono">${escHtml(p.invoiceNumber)}</span>` : '<span style="color:var(--text-muted)">—</span>'}</td>
      <td><strong>${Fmt.currency(p.amount)}</strong></td>
      <td>${Fmt.date(p.paymentDate)}</td>
      <td><span class="badge badge-info">${escHtml(p.paymentMethod||'').replace('_',' ')}</span></td>
      <td style="font-size:.78rem;color:var(--text-muted)">${escHtml(p.referenceNumber||'—')}</td>
      <td>${Fmt.statusBadge(p.status)}</td>
    </tr>`).join('');
}

function filterPayments() {
  const q      = document.getElementById('searchInput').value.toLowerCase();
  const method = document.getElementById('methodFilter').value;
  const status = document.getElementById('statusFilter').value;
  const filtered = allPayments.filter(p =>
    (!q || (p.paymentNumber||'').toLowerCase().includes(q) || (p.invoiceNumber||'').toLowerCase().includes(q)) &&
    (!method || p.paymentMethod === method) &&
    (!status || p.status === status)
  );
  renderTable(filtered);
  updateSummary(filtered);
}

async function savePayment() {
  const amount = document.getElementById('pay_amount').value;
  const method = document.getElementById('pay_method').value;
  const date   = document.getElementById('pay_date').value;
  if (!amount || !method || !date) { Toast.error('Amount, method and date are required'); return; }

  const body = {
    invoiceId:       document.getElementById('pay_invoiceId').value,
    amount,
    paymentMethod:   method,
    paymentDate:     date,
    referenceNumber: document.getElementById('pay_ref').value,
    notes:           document.getElementById('pay_notes').value
  };

  const res = await API.post('/api/payments', body);
  if (res && res.success) {
    Toast.success(`Payment ${res.paymentNumber} recorded!`);
    closeModal('payModal');
    document.getElementById('pay_amount').value = '';
    document.getElementById('pay_ref').value = '';
    document.getElementById('pay_notes').value = '';
    await init();
  } else {
    Toast.error(res?.message || 'Payment failed');
  }
}

function escHtml(s) { return String(s||'').replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;'); }
init();
