/* invoices.js */
buildSidebar('invoices');

let allInvoices = [];
let taxCategories = [];
let clients = [];
let itemCount = 0;

async function init() {
  const today = new Date().toISOString().split('T')[0];
  const due   = new Date(Date.now() + 30*86400000).toISOString().split('T')[0];
  document.getElementById('inv_date').value = today;
  document.getElementById('inv_due').value  = due;

  const [invRes, catRes, cliRes] = await Promise.all([
    API.get('/api/invoices'),
    API.get('/api/tax-categories'),
    API.get('/api/clients')
  ]);

  taxCategories = (catRes && catRes.data) ? catRes.data : [];
  clients       = (cliRes && cliRes.data) ? cliRes.data : [];

  // Populate client dropdown
  const sel = document.getElementById('inv_clientId');
  sel.innerHTML = '<option value="">— Select Client —</option>' +
    clients.map(c => `<option value="${c.id}">${escHtml(c.companyName)}</option>`).join('');

  allInvoices = (invRes && invRes.data) ? invRes.data : [];
  renderTable(allInvoices);
  addItem(); // start with one empty item
}

function renderTable(data) {
  document.getElementById('invoiceCount').textContent = `${data.length} invoice(s)`;
  const tbody = document.getElementById('invoiceTable');
  if (!data.length) {
    tbody.innerHTML = `<tr><td colspan="9"><div class="empty-state"><div class="empty-icon">🧾</div><h3>No invoices found</h3><p>Create your first invoice</p></div></td></tr>`;
    return;
  }
  tbody.innerHTML = data.map(i => `
    <tr>
      <td><a href="#" onclick="viewInvoice(${i.id});return false" style="font-weight:600;color:var(--primary)">${escHtml(i.invoiceNumber)}</a></td>
      <td>${escHtml(i.clientName)}</td>
      <td>${Fmt.date(i.invoiceDate)}</td>
      <td>${Fmt.date(i.dueDate)}</td>
      <td>${Fmt.currency(i.subtotal)}</td>
      <td>${Fmt.currency(i.taxAmount)}</td>
      <td><strong>${Fmt.currency(i.totalAmount)}</strong></td>
      <td>${Fmt.statusBadge(i.status)}</td>
      <td>
        <div class="flex gap-2">
          <button class="btn btn-secondary btn-sm" onclick="viewInvoice(${i.id})">👁</button>
          <button class="btn btn-warning btn-sm" onclick="openStatusModal(${i.id},'${i.status}')">✏️</button>
        </div>
      </td>
    </tr>`).join('');
}

function filterTable() {
  const q      = document.getElementById('searchInput').value.toLowerCase();
  const status = document.getElementById('statusFilter').value;
  const filtered = allInvoices.filter(i =>
    (!q || i.invoiceNumber.toLowerCase().includes(q) || (i.clientName||'').toLowerCase().includes(q)) &&
    (!status || i.status === status)
  );
  renderTable(filtered);
}

function addItem() {
  const idx = itemCount++;
  const catOptions = taxCategories.map(c =>
    `<option value="${c.id}" data-rate="${c.rate}">${escHtml(c.name)} (${c.rate}%)</option>`
  ).join('');

  const row = document.createElement('tr');
  row.id = `item_row_${idx}`;
  row.innerHTML = `
    <td><input type="text" id="item_desc_${idx}" placeholder="Description" oninput="calcTotals()"></td>
    <td><input type="number" id="item_qty_${idx}" value="1" min="0.01" step="0.01" oninput="calcTotals()"></td>
    <td><input type="number" id="item_price_${idx}" value="0" min="0" step="0.01" oninput="calcTotals()"></td>
    <td>
      <select id="item_taxcat_${idx}" onchange="onTaxCatChange(${idx})">
        <option value="">No Tax</option>${catOptions}
      </select>
    </td>
    <td><input type="number" id="item_tax_${idx}" value="0" min="0" max="100" step="0.01" oninput="calcTotals()" readonly style="background:var(--surface2)"></td>
    <td><input type="text" id="item_total_${idx}" readonly style="background:var(--surface2);font-weight:600"></td>
    <td><button class="item-remove" onclick="removeItem(${idx})">🗑</button></td>`;
  document.getElementById('itemsBody').appendChild(row);
}

function onTaxCatChange(idx) {
  const sel = document.getElementById(`item_taxcat_${idx}`);
  const rate = sel.options[sel.selectedIndex]?.dataset?.rate || '0';
  document.getElementById(`item_tax_${idx}`).value = rate;
  calcTotals();
}

function removeItem(idx) {
  const row = document.getElementById(`item_row_${idx}`);
  if (row) row.remove();
  calcTotals();
}

function calcTotals() {
  let subtotal = 0, taxTotal = 0;
  const rows = document.querySelectorAll('#itemsBody tr');
  rows.forEach(row => {
    const m = row.id.match(/item_row_(\d+)/);
    if (!m) return;
    const i = m[1];
    const qty   = parseFloat(document.getElementById(`item_qty_${i}`)?.value || 0);
    const price = parseFloat(document.getElementById(`item_price_${i}`)?.value || 0);
    const rate  = parseFloat(document.getElementById(`item_tax_${i}`)?.value || 0);
    const base  = qty * price;
    const tax   = base * rate / 100;
    const total = base + tax;
    const totEl = document.getElementById(`item_total_${i}`);
    if (totEl) totEl.value = Fmt.currency(total);
    subtotal += base;
    taxTotal += tax;
  });
  const discount = parseFloat(document.getElementById('inv_discount')?.value || 0);
  document.getElementById('sumSubtotal').textContent = Fmt.currency(subtotal);
  document.getElementById('sumTax').textContent      = Fmt.currency(taxTotal);
  document.getElementById('sumDiscount').textContent = Fmt.currency(discount);
  document.getElementById('sumTotal').textContent    = Fmt.currency(subtotal + taxTotal - discount);
}

async function saveInvoice() {
  const clientId = document.getElementById('inv_clientId').value;
  const date     = document.getElementById('inv_date').value;
  const due      = document.getElementById('inv_due').value;
  if (!clientId || !date || !due) { Toast.error('Client, Invoice Date and Due Date are required'); return; }

  const body = {
    clientId, invoiceDate: date, dueDate: due,
    discount: document.getElementById('inv_discount').value || '0',
    notes:    document.getElementById('inv_notes').value,
    status:   document.getElementById('inv_status').value
  };

  // Collect items
  let hasItems = false;
  document.querySelectorAll('#itemsBody tr').forEach(row => {
    const m = row.id.match(/item_row_(\d+)/);
    if (!m) return;
    const i = m[1];
    const desc = document.getElementById(`item_desc_${i}`)?.value?.trim();
    if (!desc) return;
    body[`item_desc_${i}`]   = desc;
    body[`item_qty_${i}`]    = document.getElementById(`item_qty_${i}`)?.value || '1';
    body[`item_price_${i}`]  = document.getElementById(`item_price_${i}`)?.value || '0';
    body[`item_tax_${i}`]    = document.getElementById(`item_tax_${i}`)?.value || '0';
    body[`item_taxcat_${i}`] = document.getElementById(`item_taxcat_${i}`)?.value || '';
    hasItems = true;
  });

  if (!hasItems) { Toast.error('Add at least one line item'); return; }

  const res = await API.post('/api/invoices', body);
  if (res && res.success) {
    Toast.success(`Invoice ${res.invoiceNumber} created!`);
    closeModal('invoiceModal');
    resetForm();
    await init();
  } else {
    Toast.error(res?.message || 'Failed to create invoice');
  }
}

function resetForm() {
  document.getElementById('inv_clientId').value = '';
  document.getElementById('inv_discount').value = '0';
  document.getElementById('inv_notes').value = '';
  document.getElementById('itemsBody').innerHTML = '';
  itemCount = 0;
  addItem();
  calcTotals();
}

async function viewInvoice(id) {
  const res = await API.get(`/api/invoices/${id}`);
  if (!res || !res.success) { Toast.error('Failed to load invoice'); return; }
  const inv = res.data;
  document.getElementById('viewModalTitle').textContent = `Invoice — ${inv.invoiceNumber}`;
  const itemRows = (inv.items||[]).map(it => `
    <tr>
      <td>${escHtml(it.description)}</td>
      <td style="text-align:right">${it.quantity}</td>
      <td style="text-align:right">${Fmt.currency(it.unitPrice)}</td>
      <td style="text-align:right">${it.taxRate}%</td>
      <td style="text-align:right">${Fmt.currency(it.taxAmount)}</td>
      <td style="text-align:right"><strong>${Fmt.currency(it.lineTotal)}</strong></td>
    </tr>`).join('');

  document.getElementById('viewModalBody').innerHTML = `
    <div class="grid-2" style="margin-bottom:20px">
      <div>
        <p style="font-size:.78rem;color:var(--text-muted);margin-bottom:2px">CLIENT</p>
        <strong>${escHtml(inv.clientName)}</strong>
      </div>
      <div>
        <p style="font-size:.78rem;color:var(--text-muted);margin-bottom:2px">STATUS</p>
        ${Fmt.statusBadge(inv.status)}
      </div>
      <div>
        <p style="font-size:.78rem;color:var(--text-muted);margin-bottom:2px">INVOICE DATE</p>
        <strong>${Fmt.date(inv.invoiceDate)}</strong>
      </div>
      <div>
        <p style="font-size:.78rem;color:var(--text-muted);margin-bottom:2px">DUE DATE</p>
        <strong>${Fmt.date(inv.dueDate)}</strong>
      </div>
    </div>
    <div class="table-wrap" style="margin-bottom:16px">
      <table>
        <thead><tr><th>Description</th><th>Qty</th><th>Unit Price</th><th>Tax %</th><th>Tax Amt</th><th>Total</th></tr></thead>
        <tbody>${itemRows}</tbody>
      </table>
    </div>
    <div style="max-width:280px;margin-left:auto">
      <div class="summary-row"><span>Subtotal</span><span>${Fmt.currency(inv.subtotal)}</span></div>
      <div class="summary-row"><span>Tax</span><span>${Fmt.currency(inv.taxAmount)}</span></div>
      <div class="summary-row"><span>Discount</span><span>- ${Fmt.currency(inv.discountAmount)}</span></div>
      <div class="summary-row total"><span>Grand Total</span><span>${Fmt.currency(inv.totalAmount)}</span></div>
    </div>
    ${inv.notes ? `<p style="margin-top:12px;font-size:.82rem;color:var(--text-muted)">📝 ${escHtml(inv.notes)}</p>` : ''}`;
  openModal('viewModal');
}

function openStatusModal(id, current) {
  document.getElementById('statusInvId').value = id;
  document.getElementById('newStatus').value   = current;
  openModal('statusModal');
}

async function updateStatus() {
  const id     = document.getElementById('statusInvId').value;
  const status = document.getElementById('newStatus').value;
  const res = await API.put(`/api/invoices/${id}`, { status });
  if (res && res.success) {
    Toast.success('Status updated');
    closeModal('statusModal');
    await init();
  } else {
    Toast.error(res?.message || 'Update failed');
  }
}

function escHtml(s) { return String(s||'').replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;'); }

init();
