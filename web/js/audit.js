/* audit.js */
buildSidebar('audit');
if (!Auth.isAdmin()) { window.location.href = 'dashboard.html'; }
let allLogs = [];

async function loadAudit() {
  document.getElementById('auditTable').innerHTML =
    '<tr class="loading-row"><td colspan="8"><div class="spinner"></div></td></tr>';
  const res = await API.get('/api/reports/audit');
  allLogs = (res && res.data) ? res.data : [];
  renderTable(allLogs);
}

function renderTable(data) {
  document.getElementById('logCount').textContent = `${data.length} entries`;
  const tbody = document.getElementById('auditTable');
  if (!data.length) {
    tbody.innerHTML = `<tr><td colspan="8"><div class="empty-state"><div class="empty-icon">🔍</div><h3>No audit logs</h3></div></td></tr>`;
    return;
  }
  const actionColors = {
    'LOGIN':'badge-success','LOGIN_FAILED':'badge-danger','LOGOUT':'badge-secondary',
    'CREATE_INVOICE':'badge-info','UPDATE_INVOICE_STATUS':'badge-warning',
    'CREATE_CLIENT':'badge-info','SUBMIT_TAX_RETURN':'badge-purple',
    'RECORD_PAYMENT':'badge-success','APPROVE_EXPENSE':'badge-success',
    'CREATE_USER':'badge-warning','DEACTIVATE_USER':'badge-danger','ACTIVATE_USER':'badge-success',
    'STATUS_CHANGE':'badge-warning','PAYMENT_RECORDED':'badge-success'
  };
  tbody.innerHTML = data.map(l => `
    <tr>
      <td style="font-size:.75rem;white-space:nowrap;color:var(--text-muted)">${formatTs(l.timestamp)}</td>
      <td style="font-size:.82rem"><strong>${escHtml(l.username||'System')}</strong></td>
      <td><span class="badge ${actionColors[l.action]||'badge-secondary'}" style="font-size:.68rem">${escHtml(l.action)}</span></td>
      <td style="font-size:.75rem;color:var(--text-muted)">${escHtml(l.tableName||'—')}</td>
      <td style="font-size:.75rem;font-family:monospace">${escHtml(l.recordId||'—')}</td>
      <td style="font-size:.75rem;color:var(--danger);max-width:140px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap" title="${escHtml(l.oldValues||'')}">${escHtml(l.oldValues||'—')}</td>
      <td style="font-size:.75rem;color:var(--success);max-width:140px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap" title="${escHtml(l.newValues||'')}">${escHtml(l.newValues||'—')}</td>
      <td style="font-size:.72rem;color:var(--text-muted);font-family:monospace">${escHtml(l.ipAddress||'—')}</td>
    </tr>`).join('');
}

function filterLogs() {
  const q      = document.getElementById('searchInput').value.toLowerCase();
  const action = document.getElementById('actionFilter').value;
  renderTable(allLogs.filter(l =>
    (!q || (l.action||'').toLowerCase().includes(q) ||
           (l.username||'').toLowerCase().includes(q) ||
           (l.tableName||'').toLowerCase().includes(q) ||
           (l.recordId||'').toLowerCase().includes(q)) &&
    (!action || l.action === action)
  ));
}

function formatTs(ts) {
  if (!ts) return '—';
  const d = new Date(ts);
  return d.toLocaleDateString('en-IN') + ' ' + d.toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit', second: '2-digit' });
}

function escHtml(s) { return String(s||'').replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;'); }
loadAudit();
