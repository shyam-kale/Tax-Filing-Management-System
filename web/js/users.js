/* users.js */
buildSidebar('users');
if (!Auth.isAdmin()) { window.location.href = 'dashboard.html'; }
let allUsers = [], roles = [];

async function init() {
  const [usrRes, roleRes] = await Promise.all([
    API.get('/api/users'),
    API.get('/api/roles')
  ]);
  roles    = (roleRes && roleRes.data) ? roleRes.data : [];
  allUsers = (usrRes && usrRes.data) ? usrRes.data : [];

  const sel = document.getElementById('u_role');
  sel.innerHTML = roles.map(r => `<option value="${r.id}">${escHtml(r.name)}</option>`).join('');

  renderTable(allUsers);
}

function renderTable(data) {
  document.getElementById('userCount').textContent = `${data.length} user(s)`;
  const tbody = document.getElementById('userTable');
  if (!data.length) {
    tbody.innerHTML = `<tr><td colspan="8"><div class="empty-state"><div class="empty-icon">👤</div><h3>No users found</h3></div></td></tr>`;
    return;
  }
  const me = Auth.getUser();
  tbody.innerHTML = data.map(u => `
    <tr style="${!u.isActive?'opacity:.6':''}">
      <td><strong>${escHtml(u.fullName)}</strong></td>
      <td><span class="font-mono" style="font-size:.82rem">${escHtml(u.username)}</span></td>
      <td style="font-size:.82rem">${escHtml(u.email)}</td>
      <td>
        <span class="badge ${u.roleName==='ADMIN'?'badge-danger':u.roleName==='MANAGER'?'badge-purple':u.roleName==='ACCOUNTANT'?'badge-info':'badge-secondary'}">
          ${escHtml(u.roleName||'')}
        </span>
      </td>
      <td style="font-size:.82rem">${escHtml(u.businessName||'—')}</td>
      <td style="font-size:.78rem;color:var(--text-muted)">${u.lastLogin ? Fmt.date(u.lastLogin) : 'Never'}</td>
      <td>${u.isActive
        ? '<span class="badge badge-success">Active</span>'
        : '<span class="badge badge-secondary">Inactive</span>'}</td>
      <td>
        <div class="flex gap-2">
          <button class="btn btn-secondary btn-sm" onclick="editUser(${u.id})">✏️</button>
          ${u.id !== me?.id ? `<button class="btn btn-sm ${u.isActive?'btn-warning':'btn-success'}" onclick="toggleUser(${u.id},'${escHtml(u.fullName)}',${u.isActive})">
            ${u.isActive?'🔒 Disable':'🔓 Enable'}</button>` : ''}
        </div>
      </td>
    </tr>`).join('');
}

function filterUsers() {
  const q    = document.getElementById('searchInput').value.toLowerCase();
  const role = document.getElementById('roleFilter').value;
  renderTable(allUsers.filter(u =>
    (!q || (u.fullName||'').toLowerCase().includes(q) ||
           (u.username||'').toLowerCase().includes(q) ||
           (u.email||'').toLowerCase().includes(q)) &&
    (!role || u.roleName === role)
  ));
}

function openUserModal(user) {
  document.getElementById('userModalTitle').textContent = user ? 'Edit User' : 'Add User';
  document.getElementById('userId').value      = user ? user.id   : '';
  document.getElementById('u_name').value      = user ? (user.fullName||'')    : '';
  document.getElementById('u_username').value  = user ? (user.username||'')    : '';
  document.getElementById('u_email').value     = user ? (user.email||'')       : '';
  document.getElementById('u_password').value  = '';
  document.getElementById('u_role').value      = user ? user.roleId : (roles[0]?.id||'');
  document.getElementById('u_phone').value     = user ? (user.phone||'')       : '';
  document.getElementById('u_business').value  = user ? (user.businessName||'') : '';
  document.getElementById('u_taxid').value     = user ? (user.taxId||'')       : '';
  document.getElementById('u_address').value   = user ? (user.address||'')     : '';
  document.getElementById('u_username').disabled = !!user;
  document.getElementById('pwdNote').textContent = user ? '(leave blank to keep current)' : '(required for new user)';
  openModal('userModal');
}

async function editUser(id) {
  const res = await API.get(`/api/users/${id}`);
  if (res && res.success) openUserModal(res.data);
}

async function saveUser() {
  const id   = document.getElementById('userId').value;
  const name = document.getElementById('u_name').value.trim();
  const uname= document.getElementById('u_username').value.trim();
  const email= document.getElementById('u_email').value.trim();
  const pwd  = document.getElementById('u_password').value;

  if (!name || !email) { Toast.error('Name and email are required'); return; }
  if (!id && (!uname || !pwd)) { Toast.error('Username and password required for new user'); return; }

  const body = {
    fullName:     name,
    username:     uname,
    email,
    roleId:       document.getElementById('u_role').value,
    phone:        document.getElementById('u_phone').value,
    businessName: document.getElementById('u_business').value,
    taxId:        document.getElementById('u_taxid').value,
    address:      document.getElementById('u_address').value
  };
  if (!id) body.password = pwd;

  const res = id
    ? await API.put(`/api/users/${id}`, body)
    : await API.post('/api/users', body);

  if (res && res.success) {
    Toast.success(id ? 'User updated!' : 'User created!');
    closeModal('userModal');
    await init();
  } else {
    Toast.error(res?.message || 'Save failed');
  }
}

async function toggleUser(id, name, isActive) {
  if (!confirm(`${isActive?'Disable':'Enable'} user "${name}"?`)) return;
  const res = await API.delete(`/api/users/${id}`);
  if (res && res.success) { Toast.success(res.message); await init(); }
  else Toast.error(res?.message || 'Action failed');
}

function escHtml(s) { return String(s||'').replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;'); }
init();
