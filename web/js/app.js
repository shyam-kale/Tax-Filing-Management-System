/* ============================================================
   app.js — Shared utilities: auth, sidebar, toasts, API
   ============================================================ */

/* ── Auth ────────────────────────────────────────────────── */
const Auth = {
  getUser() {
    try { return JSON.parse(localStorage.getItem('tfms_user')); } catch { return null; }
  },
  require() {
    if (!this.getUser()) { window.location.href = 'login.html'; return null; }
    return this.getUser();
  },
  async logout() {
    await fetch('/api/auth/logout', { method: 'POST' });
    localStorage.removeItem('tfms_user');
    window.location.href = 'login.html';
  },
  isAdmin()      { const u = this.getUser(); return u && u.role === 'ADMIN'; },
  isManager()    { const u = this.getUser(); return u && (u.role === 'MANAGER' || u.role === 'ADMIN'); },
  isAccountant() { const u = this.getUser(); return u && (u.role === 'ACCOUNTANT' || u.role === 'ADMIN'); }
};

/* ── API wrapper ─────────────────────────────────────────── */
const API = {
  async request(method, url, data) {
    const opts = { method, headers: {} };
    if (data) {
      opts.body = new URLSearchParams(data);
    }
    const res = await fetch(url, opts);
    if (res.status === 401) { Auth.logout(); return; }
    return res.json();
  },
  get(url)         { return this.request('GET', url); },
  post(url, data)  { return this.request('POST', url, data); },
  put(url, data)   { return this.request('PUT', url, data); },
  delete(url)      { return this.request('DELETE', url); }
};

/* ── Toast notifications ─────────────────────────────────── */
const Toast = {
  container: null,
  init() {
    if (!this.container) {
      this.container = document.createElement('div');
      this.container.className = 'toast-container';
      document.body.appendChild(this.container);
    }
  },
  show(title, msg, type = 'info', duration = 4000) {
    this.init();
    const icons = { success: '✅', error: '❌', warning: '⚠️', info: 'ℹ️' };
    const t = document.createElement('div');
    t.className = `toast ${type}`;
    t.innerHTML = `
      <span class="toast-icon">${icons[type] || icons.info}</span>
      <div class="toast-body">
        <div class="toast-title">${title}</div>
        ${msg ? `<div class="toast-msg">${msg}</div>` : ''}
      </div>
      <button class="toast-close" onclick="this.parentElement.remove()">✕</button>`;
    this.container.appendChild(t);
    setTimeout(() => t.remove(), duration);
  },
  success(msg)  { this.show('Success', msg, 'success'); },
  error(msg)    { this.show('Error', msg, 'error'); },
  warning(msg)  { this.show('Warning', msg, 'warning'); },
  info(msg)     { this.show('Info', msg, 'info'); }
};

/* ── Format helpers ──────────────────────────────────────── */
const Fmt = {
  currency(n) {
    return '₹' + parseFloat(n || 0).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
  },
  date(s) {
    if (!s) return '—';
    return new Date(s).toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
  },
  number(n) { return parseFloat(n || 0).toLocaleString('en-IN'); },
  statusBadge(status) {
    const map = {
      DRAFT:     'badge-secondary', SENT:      'badge-info',
      PAID:      'badge-success',   OVERDUE:   'badge-danger',
      CANCELLED: 'badge-secondary', SUBMITTED: 'badge-info',
      ACCEPTED:  'badge-success',   REJECTED:  'badge-danger',
      AMENDED:   'badge-warning',   PENDING:   'badge-warning',
      COMPLETED: 'badge-success',   FAILED:    'badge-danger',
      REFUNDED:  'badge-purple'
    };
    return `<span class="badge ${map[status] || 'badge-secondary'}">${status}</span>`;
  }
};

/* ── Sidebar builder ─────────────────────────────────────── */
function buildSidebar(activePage) {
  const user = Auth.require();
  if (!user) return;

  const navItems = [
    { section: 'Main' },
    { id: 'dashboard',    icon: '📊', label: 'Dashboard',     href: 'dashboard.html' },
    { section: 'Finance' },
    { id: 'invoices',     icon: '🧾', label: 'Invoices',      href: 'invoices.html' },
    { id: 'payments',     icon: '💳', label: 'Payments',      href: 'payments.html' },
    { id: 'expenses',     icon: '📋', label: 'Expenses',      href: 'expenses.html' },
    { section: 'Tax' },
    { id: 'tax-returns',  icon: '📝', label: 'Tax Returns',   href: 'tax-returns.html' },
    { section: 'People' },
    { id: 'clients',      icon: '👥', label: 'Clients',       href: 'clients.html' },
    { section: 'Reports' },
    { id: 'reports',      icon: '📈', label: 'Reports',       href: 'reports.html' },
  ];

  if (Auth.isAdmin()) {
    navItems.push({ section: 'Admin' });
    navItems.push({ id: 'users', icon: '⚙️', label: 'User Management', href: 'users.html' });
    navItems.push({ id: 'audit', icon: '🔍', label: 'Audit Logs',      href: 'audit.html' });
  }

  let navHtml = '';
  for (const item of navItems) {
    if (item.section) {
      navHtml += `<div class="nav-section">${item.section}</div>`;
    } else {
      const cls = item.id === activePage ? 'nav-item active' : 'nav-item';
      navHtml += `<a href="${item.href}" class="${cls}">
        <span class="nav-icon">${item.icon}</span>${item.label}</a>`;
    }
  }

  const initials = (user.fullName || user.username).split(' ').map(w => w[0]).join('').slice(0,2).toUpperCase();

  const sidebarHtml = `
    <div class="sidebar-logo">
      <div class="logo-icon">🏦</div>
      <div><div class="logo-text">TaxFile Pro</div><div class="logo-sub">Enterprise Edition</div></div>
    </div>
    <nav class="sidebar-nav">${navHtml}</nav>
    <div class="sidebar-footer">
      <div class="sidebar-user">
        <div class="sidebar-avatar">${initials}</div>
        <div><div class="user-name">${escHtml(user.fullName || user.username)}</div>
             <div class="user-role">${escHtml(user.role)}</div></div>
      </div>
      <button class="btn-logout" onclick="Auth.logout()">🚪 Sign Out</button>
    </div>`;

  const sidebar = document.getElementById('sidebar');
  if (sidebar) sidebar.innerHTML = sidebarHtml;

  // Topbar user info
  const topUser = document.getElementById('topbar-user');
  if (topUser) topUser.textContent = user.fullName || user.username;
}

function escHtml(s) {
  if (!s) return '';
  return s.replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;').replace(/"/g,'&quot;');
}

/* ── Modal helpers ───────────────────────────────────────── */
function openModal(id)  { document.getElementById(id).classList.add('open'); }
function closeModal(id) { document.getElementById(id).classList.remove('open'); }

// Close modal clicking outside
document.addEventListener('click', e => {
  if (e.target.classList.contains('modal-overlay')) {
    e.target.classList.remove('open');
  }
});
