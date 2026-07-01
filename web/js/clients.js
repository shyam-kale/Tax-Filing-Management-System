/* clients.js */
buildSidebar('clients');
let allClients = [];

async function init() {
  const res = await API.get('/api/clients');
  allClients = (res && res.data) ? res.data : [];
  renderTable(allClients);
}

function renderTable(data) {
  document.getElementById('clientCount').textContent = `${data.length} client(s)`;
  const tbody = document.getElementById('clientTable');
  if (!data.length) {
    tbody.innerHTML = `<tr><td colspan="8"><div class="empty-state"><div class="empty-icon">👥</div><h3>No clients yet</h3><p>Add your first client</p></div></td></tr>`;
    return;
  }
  tbody.innerHTML = data.map((c, idx) => `
    <tr>
      <td style="color:var(--text-muted);font-size:.78rem">${idx+1}</td>
      <td><a href="#" onclick="viewClient(${c.id});return false" style="font-weight:600;color:var(--primary)">${escHtml(c.companyName)}</a></td>
      <td>${escHtml(c.contactName||'—')}</td>
      <td>${escHtml(c.email||'—')}</td>
      <td>${escHtml(c.phone||'—')}</td>
      <td><span class="font-mono" style="font-size:.78rem">${escHtml(c.gstNumber||'—')}</span></td>
      <td><span class="font-mono" style="font-size:.78rem">${escHtml(c.panNumber||'—')}</span></td>
      <td>
        <div class="flex gap-2">
          <button class="btn btn-secondary btn-sm" onclick="editClient(${c.id})">✏️ Edit</button>
          <button class="btn btn-danger btn-sm" onclick="deleteClient(${c.id},'${escHtml(c.companyName)}')">🗑</button>
        </div>
      </td>
    </tr>`).join('');
}

function filterClients() {
  const q = document.getElementById('searchInput').value.toLowerCase();
  renderTable(allClients.filter(c =>
    !q || (c.companyName||'').toLowerCase().includes(q) ||
          (c.contactName||'').toLowerCase().includes(q) ||
          (c.email||'').toLowerCase().includes(q)
  ));
}

function openClientModal(client) {
  document.getElementById('clientModalTitle').textContent = client ? 'Edit Client' : 'Add Client';
  document.getElementById('clientId').value    = client ? client.id : '';
  document.getElementById('c_company').value  = client ? (client.companyName||'') : '';
  document.getElementById('c_contact').value  = client ? (client.contactName||'') : '';
  document.getElementById('c_email').value    = client ? (client.email||'') : '';
  document.getElementById('c_phone').value    = client ? (client.phone||'') : '';
  document.getElementById('c_gst').value      = client ? (client.gstNumber||'') : '';
  document.getElementById('c_pan').value      = client ? (client.panNumber||'') : '';
  document.getElementById('c_taxid').value    = client ? (client.taxId||'') : '';
  document.getElementById('c_address').value  = client ? (client.address||'') : '';
  openModal('clientModal');
}

async function editClient(id) {
  const res = await API.get(`/api/clients/${id}`);
  if (res && res.success) openClientModal(res.data);
}

async function saveClient() {
  const id   = document.getElementById('clientId').value;
  const name = document.getElementById('c_company').value.trim();
  if (!name) { Toast.error('Company name is required'); return; }

  const body = {
    companyName:  name,
    contactName:  document.getElementById('c_contact').value,
    email:        document.getElementById('c_email').value,
    phone:        document.getElementById('c_phone').value,
    gstNumber:    document.getElementById('c_gst').value,
    panNumber:    document.getElementById('c_pan').value,
    taxId:        document.getElementById('c_taxid').value,
    address:      document.getElementById('c_address').value
  };

  const res = id
    ? await API.put(`/api/clients/${id}`, body)
    : await API.post('/api/clients', body);

  if (res && res.success) {
    Toast.success(id ? 'Client updated!' : 'Client added!');
    closeModal('clientModal');
    await init();
  } else {
    Toast.error(res?.message || 'Save failed');
  }
}

async function deleteClient(id, name) {
  if (!confirm(`Delete client "${name}"?`)) return;
  const res = await API.delete(`/api/clients/${id}`);
  if (res && res.success) { Toast.success('Client deleted'); await init(); }
  else Toast.error(res?.message || 'Delete failed');
}

async function viewClient(id) {
  const res = await API.get(`/api/clients/${id}`);
  if (!res || !res.success) return;
  const c = res.data;
  document.getElementById('viewClientTitle').textContent = c.companyName;
  document.getElementById('viewClientBody').innerHTML = `
    <div class="grid-2">
      ${field('Company', c.companyName)} ${field('Contact', c.contactName)}
      ${field('Email', c.email)} ${field('Phone', c.phone)}
      ${field('GST Number', c.gstNumber)} ${field('PAN Number', c.panNumber)}
      ${field('Tax ID', c.taxId)}
    </div>
    ${c.address ? `<div style="margin-top:12px">${field('Address', c.address)}</div>` : ''}`;
  openModal('viewClientModal');
}

function field(label, value) {
  return `<div style="margin-bottom:12px">
    <p style="font-size:.75rem;color:var(--text-muted);font-weight:600;margin-bottom:2px;text-transform:uppercase">${label}</p>
    <p style="font-weight:500">${escHtml(value||'—')}</p>
  </div>`;
}

function escHtml(s) { return String(s||'').replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;'); }
init();
