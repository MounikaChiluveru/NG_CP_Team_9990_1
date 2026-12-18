const API_BASE = (window.location.port === '8080' || window.location.hostname === '')
  ? '/api'
  : 'http://localhost:8080/api';

const BACKEND_ORIGIN = (window.location.port === '8080' || window.location.hostname === '')
  ? ''
  : 'http://localhost:8080';

const AuthStorage = {
  getToken() {
    return localStorage.getItem('kl_token');
  },
  getUser() {
    const raw = localStorage.getItem('kl_user');
    try {
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  },
  setSession(token, user) {
    localStorage.setItem('kl_token', token);
    localStorage.setItem('kl_user', JSON.stringify(user));
  },
  updateUser(user) {
    localStorage.setItem('kl_user', JSON.stringify(user));
  },
  clear() {
    localStorage.removeItem('kl_token');
    localStorage.removeItem('kl_user');
  },
  isLoggedIn() {
    return !!this.getToken();
  }
};

function resolveMediaUrl(url) {
  if (!url) return '';
  if (url.startsWith('http://') || url.startsWith('https://')) return url;
  return `${BACKEND_ORIGIN}${url}`;
}

function renderAvatar(name, avatarUrl, size = 32) {
  const safeName = escapeHtml(name || 'User');
  const style = `width:${size}px;height:${size}px;font-size:${Math.max(12, Math.round(size * 0.42))}px;`;
  if (avatarUrl) {
    const src = escapeHtml(resolveMediaUrl(avatarUrl));
    return `<img src="${src}" alt="${safeName}" class="kl-avatar flex-shrink-0" style="${style}" onerror="this.onerror=null;this.src='./assets/images/default-avatar.svg';">`;
  }
  const initial = (name && name.trim()) ? escapeHtml(name.trim().charAt(0).toUpperCase()) : 'K';
  return `<span class="kl-avatar flex-shrink-0" style="${style}" title="${safeName}">${initial}</span>`;
}

function validateImageFile(file, maxMb = 5) {
  if (!file) return 'Please choose an image file.';
  const allowed = ['image/png', 'image/jpeg', 'image/jpg', 'image/webp'];
  if (!allowed.includes((file.type || '').toLowerCase())) {
    return 'Only PNG, JPG, JPEG, and WEBP image files are allowed.';
  }
  if (file.size > maxMb * 1024 * 1024) {
    return `Image size must be ${maxMb} MB or smaller.`;
  }
  return null;
}

async function apiFetch(path, options = {}) {
  const headers = new Headers(options.headers || {});
  const token = AuthStorage.getToken();
  if (token) {
    headers.set('Authorization', `Bearer ${token}`);
  }
  if (!(options.body instanceof FormData) && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }

  const response = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers
  });

  if (response.status === 401 && !path.startsWith('/auth/login')) {
    AuthStorage.clear();
    const page = window.location.pathname.split('/').pop() || 'index.html';
    if (page !== 'login.html' && page !== 'index.html' && page !== '') {
      window.location.href = './login.html';
    }
  }

  const text = await response.text();
  let data = null;
  try {
    data = text ? JSON.parse(text) : null;
  } catch {
    data = { message: text };
  }

  if (!response.ok) {
    let msg = (data && data.message) ? data.message : `Request failed (${response.status})`;
    if (data && data.errors) {
      const firstErr = Object.values(data.errors)[0];
      if (firstErr) msg = firstErr;
    }
    throw new Error(msg);
  }
  return data;
}

function showToast(message, type = 'success') {
  let container = document.getElementById('kl-toast-container');
  if (!container) {
    container = document.createElement('div');
    container.id = 'kl-toast-container';
    document.body.appendChild(container);
  }

  const bgClass = type === 'danger' ? 'text-bg-danger' : type === 'warning' ? 'text-bg-warning' : 'text-bg-success';
  const toastEl = document.createElement('div');
  toastEl.className = `toast align-items-center ${bgClass} border-0 mb-2 shadow`;
  toastEl.setAttribute('role', 'alert');
  toastEl.innerHTML = `
    <div class="d-flex">
      <div class="toast-body fw-medium">${escapeHtml(message)}</div>
      <button type="button" class="btn-close btn-close-white me-2 m-auto" data-bs-dismiss="toast"></button>
    </div>
  `;
  container.appendChild(toastEl);
  const toast = new bootstrap.Toast(toastEl, { delay: 4000 });
  toast.show();
  toastEl.addEventListener('hidden.bs.toast', () => toastEl.remove());
}

function escapeHtml(str) {
  if (str === null || str === undefined) return '';
  return String(str)
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#39;');
}

function formatDate(isoStr) {
  if (!isoStr) return '—';
  const d = new Date(isoStr);
  if (isNaN(d.getTime())) return isoStr;
  return d.toLocaleDateString(undefined, { month: 'short', day: 'numeric', year: 'numeric' });
}

function formatDateTime(isoStr) {
  if (!isoStr) return '—';
  const d = new Date(isoStr);
  if (isNaN(d.getTime())) return isoStr;
  return d.toLocaleString(undefined, { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' });
}

function setButtonLoading(btn, isLoading, loadingText = 'Processing...') {
  if (!btn) return;
  if (isLoading) {
    btn.dataset.origHtml = btn.innerHTML;
    btn.disabled = true;
    btn.innerHTML = `<span class="spinner-border spinner-border-sm me-1"></span>${loadingText}`;
  } else {
    btn.disabled = false;
    if (btn.dataset.origHtml) {
      btn.innerHTML = btn.dataset.origHtml;
    }
  }
}

function requireAuth() {
  if (!AuthStorage.isLoggedIn()) {
    window.location.href = './login.html';
    return false;
  }
  return true;
}

async function refreshCurrentUser() {
  if (!AuthStorage.isLoggedIn()) return null;
  try {
    const user = await apiFetch('/auth/me');
    AuthStorage.updateUser(user);
    return user;
  } catch {
    return AuthStorage.getUser();
  }
}

async function initLayout(activePage) {
  const headerSlot = document.getElementById('kl-navbar-slot');
  const footerSlot = document.getElementById('kl-footer-slot');

  let user = AuthStorage.getUser();
  if (AuthStorage.isLoggedIn()) {
    user = await refreshCurrentUser();
  }

  if (headerSlot) {
    headerSlot.innerHTML = buildNavbarHtml(activePage, user);
    if (user) {
      loadHeaderNotifications();
      loadHeaderChatUnread();
      const markAllBtn = document.getElementById('kl-mark-all-read');
      if (markAllBtn) {
        markAllBtn.addEventListener('click', async (e) => {
          e.preventDefault();
          await apiFetch('/notifications/read-all', { method: 'POST' });
          loadHeaderNotifications();
        });
      }
      const logoutBtn = document.getElementById('kl-logout-btn');
      if (logoutBtn) {
        logoutBtn.addEventListener('click', (e) => {
          e.preventDefault();
          AuthStorage.clear();
          window.location.href = './index.html';
        });
      }
    }
  }

  if (footerSlot) {
    footerSlot.innerHTML = `
      <footer class="kl-footer">
        <div class="container">
          <div class="row gy-3 align-items-center">
            <div class="col-md-6">
              <div class="fw-bold fs-5 mb-1"><i class="bi bi-heart-pulse-fill me-2 text-success-emphasis"></i>KindLink</div>
              <small class="opacity-75">A Community-Based Help, Skill &amp; Resource Exchange Platform powered by KindCredits.</small>
            </div>
            <div class="col-md-6 text-md-end small">
              <a href="./help.html" class="me-3">Help Exchange</a>
              <a href="./skills.html" class="me-3">Skill Exchange</a>
              <a href="./resources.html" class="me-3">Resources</a>
              <a href="./community.html" class="me-3">Community</a>
              <a href="./complaints.html" class="me-3">Complaints</a>
              <a href="./wallet.html">KindCredits</a>
            </div>
          </div>
        </div>
      </footer>
    `;
  }

  ensureSharedModals();
  ensureAssistantWidget();
  if (user) {
    initAudioCallSystem();
  }
}

function buildNavbarHtml(activePage, user) {
  const isActive = (name) => activePage === name ? 'active' : '';
  const isAdmin = user && user.role === 'ADMIN';

  return `
  <nav class="navbar navbar-expand-lg kl-navbar">
    <div class="container">
      <a class="kl-brand" href="./index.html">
        <img src="./assets/images/kindlink-logo.svg" alt="KindLink" width="36" height="36" class="rounded-3">
        KindLink
      </a>
      <button class="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#klMainNav">
        <span class="navbar-toggler-icon"></span>
      </button>
      <div class="collapse navbar-collapse" id="klMainNav">
        <ul class="navbar-nav me-auto ms-lg-3 gap-1">
          <li class="nav-item"><a class="nav-link ${isActive('home')}" href="./index.html">Home</a></li>
          ${user ? `<li class="nav-item"><a class="nav-link ${isActive('dashboard')}" href="./dashboard.html">Dashboard</a></li>` : ''}
          <li class="nav-item"><a class="nav-link ${isActive('help')}" href="./help.html">Help Exchange</a></li>
          <li class="nav-item"><a class="nav-link ${isActive('skills')}" href="./skills.html">Skills</a></li>
          <li class="nav-item"><a class="nav-link ${isActive('resources')}" href="./resources.html">Resources</a></li>
          <li class="nav-item"><a class="nav-link ${isActive('community')}" href="./community.html">Community</a></li>
          ${user ? `<li class="nav-item"><a class="nav-link ${isActive('messages')}" href="./messages.html"><i class="bi bi-chat-dots me-1"></i>Messages <span id="kl-chat-badge" class="badge rounded-pill bg-danger d-none">0</span></a></li>` : ''}
          ${isAdmin ? `<li class="nav-item"><a class="nav-link ${isActive('admin')}" href="./admin.html"><i class="bi bi-shield-lock me-1"></i>Admin</a></li>` : ''}
        </ul>

        <div class="d-flex align-items-center gap-2 mt-3 mt-lg-0">
          ${user ? `
            <a href="./wallet.html" class="kl-credit-pill" title="View KindCredits Wallet">
              <i class="bi bi-coin text-warning"></i>
              <span id="kl-nav-credits">${user.creditBalance ?? 0}</span> Credits
            </a>
            <div class="dropdown">
              <button class="btn btn-light border rounded-circle position-relative" type="button" data-bs-toggle="dropdown" aria-expanded="false" title="Notifications">
                <i class="bi bi-bell"></i>
                <span id="kl-notif-badge" class="position-absolute top-0 start-100 translate-middle badge rounded-pill bg-danger d-none">0</span>
              </button>
              <div class="dropdown-menu dropdown-menu-end kl-notif-dropdown p-0">
                <div class="d-flex justify-content-between align-items-center px-3 py-2 border-bottom bg-light">
                  <span class="fw-bold small">Notifications</span>
                  <a href="#" id="kl-mark-all-read" class="small text-sage text-decoration-none">Mark all read</a>
                </div>
                <div id="kl-notif-list" class="list-group list-group-flush small">
                  <div class="p-3 text-center text-muted">Loading...</div>
                </div>
              </div>
            </div>
            <div class="dropdown">
              <button class="btn btn-outline-sage dropdown-toggle d-flex align-items-center gap-2" type="button" data-bs-toggle="dropdown">
                ${renderAvatar(user.fullName, user.avatarUrl, 26)}
                <span class="d-none d-sm-inline">${escapeHtml(user.fullName.split(' ')[0])}</span>
              </button>
              <ul class="dropdown-menu dropdown-menu-end shadow-sm border">
                <li><a class="dropdown-item" href="./dashboard.html"><i class="bi bi-speedometer2 me-2"></i>Dashboard</a></li>
                <li><a class="dropdown-item" href="./wallet.html"><i class="bi bi-wallet2 me-2"></i>KindCredits Wallet</a></li>
                <li><a class="dropdown-item" href="./profile.html"><i class="bi bi-person-gear me-2"></i>My Profile</a></li>
                <li><a class="dropdown-item" href="./complaints.html"><i class="bi bi-exclamation-diamond me-2"></i>Complaints</a></li>
                ${isAdmin ? `<li><a class="dropdown-item" href="./admin.html"><i class="bi bi-shield-check me-2"></i>Admin Panel</a></li>` : ''}
                <li><hr class="dropdown-divider"></li>
                <li><a class="dropdown-item text-danger" href="#" id="kl-logout-btn"><i class="bi bi-box-arrow-right me-2"></i>Logout</a></li>
              </ul>
            </div>
          ` : `
            <a href="./login.html" class="btn btn-outline-sage">Log In</a>
            <a href="./register.html" class="btn btn-sage">Join KindLink</a>
          `}
        </div>
      </div>
    </div>
  </nav>
  `;
}

async function loadHeaderNotifications() {
  try {
    const [notifs, countObj] = await Promise.all([
      apiFetch('/notifications'),
      apiFetch('/notifications/unread-count')
    ]);
    const badge = document.getElementById('kl-notif-badge');
    const list = document.getElementById('kl-notif-list');
    if (badge) {
      if (countObj.count > 0) {
        badge.textContent = countObj.count;
        badge.classList.remove('d-none');
      } else {
        badge.classList.add('d-none');
      }
    }
    if (list) {
      if (!notifs || notifs.length === 0) {
        list.innerHTML = '<div class="p-3 text-center text-muted">No notifications yet.</div>';
      } else {
        list.innerHTML = notifs.slice(0, 10).map(n => `
          <button type="button" class="list-group-item list-group-item-action kl-notif-item ${n.read ? '' : 'unread'}" onclick="markSingleNotif(${n.id})">
            <div class="d-flex align-items-start gap-2">
              ${renderAvatar(n.title, n.actorAvatarUrl, 30)}
              <div class="flex-grow-1 min-w-0">
                <div class="d-flex justify-content-between gap-1">
                  <strong class="text-forest text-truncate">${escapeHtml(n.title)}</strong>
                  <span class="text-muted flex-shrink-0" style="font-size:0.7rem">${formatDateTime(n.createdAt)}</span>
                </div>
                <div class="text-muted mt-1">${escapeHtml(n.message)}</div>
              </div>
            </div>
          </button>
        `).join('');
      }
    }
  } catch (err) {
    console.warn('Notification load error:', err);
  }
}

async function markSingleNotif(id) {
  try {
    await apiFetch(`/notifications/${id}/read`, { method: 'POST' });
    loadHeaderNotifications();
  } catch {}
}

async function loadHeaderChatUnread() {
  if (!AuthStorage.isLoggedIn()) return;
  try {
    const res = await apiFetch('/chat/unread-count');
    const badge = document.getElementById('kl-chat-badge');
    if (badge) {
      if (res.count > 0) {
        badge.textContent = res.count;
        badge.classList.remove('d-none');
      } else {
        badge.classList.add('d-none');
      }
    }
  } catch {}
}

function openChatWith(partnerId, contextType = '', contextId = '') {
  if (!requireAuth()) return;
  const q = new URLSearchParams({ userId: partnerId });
  if (contextType) q.set('context', contextType);
  if (contextId) q.set('contextId', contextId);
  window.location.href = `./messages.html?${q.toString()}`;
}

function ensureSharedModals() {
  if (document.getElementById('klReviewModal')) return;
  const wrapper = document.createElement('div');
  wrapper.innerHTML = `
    <div class="modal fade" id="klReviewModal" tabindex="-1">
      <div class="modal-dialog modal-dialog-centered">
        <div class="modal-content border-0 rounded-4 shadow">
          <div class="modal-header border-0 pb-0">
            <h5 class="modal-title"><i class="bi bi-star-fill text-warning me-2"></i>Rate Completed Exchange</h5>
            <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
          </div>
          <form id="klReviewForm">
            <div class="modal-body">
              <input type="hidden" id="revExchangeType">
              <input type="hidden" id="revExchangeId">
              <p class="small text-muted mb-3">Share honest feedback for <strong id="revTargetLabel">your community partner</strong>.</p>
              <div class="mb-3">
                <label class="form-label fw-semibold">Rating (1 to 5)</label>
                <select id="revRating" class="form-select" required>
                  <option value="5">5 - Excellent Experience</option>
                  <option value="4">4 - Very Good</option>
                  <option value="3">3 - Good</option>
                  <option value="2">2 - Fair</option>
                  <option value="1">1 - Poor</option>
                </select>
              </div>
              <div class="mb-2">
                <label class="form-label fw-semibold">Written Review</label>
                <textarea id="revComment" class="form-control" rows="3" placeholder="How did the exchange go?" required></textarea>
              </div>
            </div>
            <div class="modal-footer border-0 pt-0">
              <button type="button" class="btn btn-light" data-bs-dismiss="modal">Cancel</button>
              <button type="submit" class="btn btn-sage">Submit Review</button>
            </div>
          </form>
        </div>
      </div>
    </div>

    <div class="modal fade" id="klReportModal" tabindex="-1">
      <div class="modal-dialog modal-dialog-centered">
        <div class="modal-content border-0 rounded-4 shadow">
          <div class="modal-header border-0 pb-0">
            <h5 class="modal-title text-danger"><i class="bi bi-flag-fill me-2"></i>Report Content or Behaviour</h5>
            <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
          </div>
          <form id="klReportForm">
            <div class="modal-body">
              <input type="hidden" id="repTargetType">
              <input type="hidden" id="repTargetId">
              <input type="hidden" id="repUserId">
              <div class="mb-2">
                <label class="form-label fw-semibold">Reason for Report</label>
                <textarea id="repReason" class="form-control" rows="3" minlength="5" placeholder="Describe the issue clearly for moderators..." required></textarea>
              </div>
            </div>
            <div class="modal-footer border-0 pt-0">
              <button type="button" class="btn btn-light" data-bs-dismiss="modal">Cancel</button>
              <button type="submit" class="btn btn-danger">Submit Report</button>
            </div>
          </form>
        </div>
      </div>
    </div>
    <div class="modal fade" id="klPublicProfileModal" tabindex="-1">
      <div class="modal-dialog modal-dialog-centered modal-lg">
        <div class="modal-content border-0 rounded-4 shadow">
          <div class="modal-header border-0 pb-0">
            <h5 class="modal-title"><i class="bi bi-person-badge text-sage me-2"></i>Community Member Profile</h5>
            <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
          </div>
          <div class="modal-body" id="klPublicProfileBody">
            <div class="text-center py-4 text-muted">Loading profile...</div>
          </div>
        </div>
      </div>
    </div>
  `;
  document.body.appendChild(wrapper);

  document.getElementById('klReviewForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const btn = e.target.querySelector('button[type="submit"]');
    setButtonLoading(btn, true, 'Submitting...');
    try {
      await apiFetch('/reviews', {
        method: 'POST',
        body: JSON.stringify({
          exchangeType: document.getElementById('revExchangeType').value,
          exchangeId: Number(document.getElementById('revExchangeId').value),
          rating: Number(document.getElementById('revRating').value),
          comment: document.getElementById('revComment').value
        })
      });
      bootstrap.Modal.getInstance(document.getElementById('klReviewModal')).hide();
      showToast('Thank you! Your review has been published.');
      e.target.reset();
    } catch (err) {
      showToast(err.message, 'danger');
    } finally {
      setButtonLoading(btn, false);
    }
  });

  document.getElementById('klReportForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const btn = e.target.querySelector('button[type="submit"]');
    setButtonLoading(btn, true, 'Reporting...');
    try {
      const uid = document.getElementById('repUserId').value;
      await apiFetch('/reports', {
        method: 'POST',
        body: JSON.stringify({
          targetType: document.getElementById('repTargetType').value,
          targetId: Number(document.getElementById('repTargetId').value),
          reportedUserId: uid ? Number(uid) : null,
          reason: document.getElementById('repReason').value
        })
      });
      bootstrap.Modal.getInstance(document.getElementById('klReportModal')).hide();
      showToast('Report submitted to KindLink administrators.');
      e.target.reset();
    } catch (err) {
      showToast(err.message, 'danger');
    } finally {
      setButtonLoading(btn, false);
    }
  });
}

function openReviewModal(exchangeType, exchangeId, targetLabel) {
  if (!requireAuth()) return;
  document.getElementById('revExchangeType').value = exchangeType;
  document.getElementById('revExchangeId').value = exchangeId;
  document.getElementById('revTargetLabel').textContent = targetLabel || 'your partner';
  new bootstrap.Modal(document.getElementById('klReviewModal')).show();
}

function openReportModal(targetType, targetId, reportedUserId) {
  if (!requireAuth()) return;
  document.getElementById('repTargetType').value = targetType;
  document.getElementById('repTargetId').value = targetId;
  document.getElementById('repUserId').value = reportedUserId || '';
  new bootstrap.Modal(document.getElementById('klReportModal')).show();
}

async function openUserProfileModal(userId) {
  if (!userId) return;
  const modalEl = document.getElementById('klPublicProfileModal');
  const body = document.getElementById('klPublicProfileBody');
  body.innerHTML = '<div class="text-center py-4 text-muted"><span class="spinner-border spinner-border-sm me-2"></span>Loading profile...</div>';
  new bootstrap.Modal(modalEl).show();

  try {
    const [p, reviews] = await Promise.all([
      apiFetch(`/users/${userId}/profile`),
      apiFetch(`/reviews/user/${userId}`)
    ]);

    const me = AuthStorage.getUser();
    const canMsg = !me || me.id !== p.userId;

    body.innerHTML = `
      <div class="d-flex flex-column flex-sm-row align-items-center align-items-sm-start gap-3 pb-3 border-bottom">
        ${renderAvatar(p.fullName, p.avatarUrl, 84)}
        <div class="flex-grow-1 text-center text-sm-start">
          <div class="d-flex flex-wrap justify-content-between align-items-start gap-2">
            <div>
              <h4 class="mb-0">${escapeHtml(p.fullName)}</h4>
              <div class="small text-muted-kl mb-2">
                ${p.username ? `@${escapeHtml(p.username)} &bull; ` : ''}${escapeHtml(p.role)} &bull; <i class="bi bi-geo-alt me-1"></i>${escapeHtml(p.location || 'Community Member')}
              </div>
            </div>
            ${canMsg ? `<button class="btn btn-sm btn-sage" onclick="openChatWith(${p.userId}, 'PROFILE', ${p.userId})"><i class="bi bi-chat-dots me-1"></i>Message</button>` : ''}
          </div>
          <div class="d-flex flex-wrap justify-content-center justify-content-sm-start gap-2 small">
            <span class="badge bg-sage-soft text-forest"><i class="bi bi-star-fill text-warning me-1"></i>${p.averageRating.toFixed(1)} (${p.totalReviews} reviews)</span>
            <span class="badge bg-teal-soft text-teal"><i class="bi bi-award me-1"></i>${p.completedContributions} completed exchanges</span>
            ${p.volunteerEnabled ? '<span class="badge bg-light text-dark border">Volunteer Active</span>' : ''}
          </div>
        </div>
      </div>
      <div class="row g-3 py-3 small">
        <div class="col-12">
          <div class="fw-semibold text-forest mb-1">About Me</div>
          <p class="text-muted-kl mb-0">${escapeHtml(p.bio || 'No introduction added yet.')}</p>
        </div>
        <div class="col-md-6">
          <div class="fw-semibold text-forest mb-1"><i class="bi bi-mortarboard me-1 text-teal"></i>Skills Can Teach</div>
          <div class="text-muted-kl">${escapeHtml(p.skillsCanTeach || 'See Skill Exchange listings')}</div>
        </div>
        <div class="col-md-6">
          <div class="fw-semibold text-forest mb-1"><i class="bi bi-lightbulb me-1 text-sage"></i>Skills Wants to Learn</div>
          <div class="text-muted-kl">${escapeHtml(p.skillsWanted || 'Open to learning')}</div>
        </div>
        <div class="col-md-6">
          <div class="fw-semibold text-forest mb-1"><i class="bi bi-translate me-1"></i>Languages</div>
          <div class="text-muted-kl">${escapeHtml(p.languages || 'Not specified')}</div>
        </div>
        <div class="col-md-6">
          <div class="fw-semibold text-forest mb-1"><i class="bi bi-clock me-1"></i>Availability</div>
          <div class="text-muted-kl">${escapeHtml(p.availability || 'Flexible')}</div>
        </div>
        ${p.experience || p.portfolioSummary || p.certificateUrl ? `
        <div class="col-12">
          <div class="fw-semibold text-forest mb-1"><i class="bi bi-briefcase me-1 text-teal"></i>Experience &amp; Teaching Portfolio</div>
          ${p.experience ? `<div class="text-muted-kl"><strong>Experience:</strong> ${escapeHtml(p.experience)}</div>` : ''}
          ${p.portfolioSummary ? `<div class="text-muted-kl mt-1">${escapeHtml(p.portfolioSummary)}</div>` : ''}
          ${p.certificateUrl ? `<div class="mt-2"><a href="${escapeHtml(resolveMediaUrl(p.certificateUrl))}" target="_blank" class="btn btn-sm btn-light border"><i class="bi bi-patch-check text-success me-1"></i>View Certificate</a></div>` : ''}
        </div>` : ''}
      </div>
      <div class="pt-3 border-top">
        <h6 class="mb-2"><i class="bi bi-chat-square-quote me-1 text-warning"></i>Recent Reviews (${reviews.length})</h6>
        ${reviews.length ? reviews.slice(0, 4).map(r => `
          <div class="bg-cream-soft rounded-3 p-2 mb-2 small">
            <div class="d-flex justify-content-between">
              <strong>${escapeHtml(r.reviewerName)}</strong>
              <span class="text-warning fw-bold">&#9733; ${r.rating}/5</span>
            </div>
            <div class="text-muted-kl">${escapeHtml(r.comment || '')}</div>
          </div>
        `).join('') : '<div class="small text-muted">No reviews yet.</div>'}
      </div>
    `;
  } catch (err) {
    body.innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
  }
}

/* ================= BOOKMARK HELPER ================= */
async function toggleBookmark(listingType, listingId, btnEl) {
  if (!requireAuth()) return;
  try {
    const res = await apiFetch('/community/bookmarks/toggle', {
      method: 'POST',
      body: JSON.stringify({ listingType, listingId })
    });
    if (btnEl) {
      btnEl.innerHTML = res.saved
        ? '<i class="bi bi-bookmark-fill text-sage"></i>'
        : '<i class="bi bi-bookmark"></i>';
      btnEl.title = res.saved ? 'Saved (click to remove)' : 'Save listing';
    }
    showToast(res.saved ? 'Saved to your bookmarks!' : 'Removed from bookmarks.');
  } catch (err) {
    showToast(err.message, 'danger');
  }
}

/* ================= HYBRID KINDLINK AI ASSISTANT ================= */
function ensureAssistantWidget() {
  if (document.getElementById('kl-assistant-fab')) return;

  const container = document.createElement('div');
  container.innerHTML = `
    <button type="button" id="kl-assistant-fab" class="btn btn-teal rounded-pill shadow-lg px-3 py-2 d-flex align-items-center gap-2"
      style="position:fixed;bottom:1.25rem;left:1.25rem;z-index:1060;" title="Ask KindLink Assistant">
      <i class="bi bi-robot fs-5"></i>
      <span class="fw-semibold d-none d-sm-inline">KindLink Assistant</span>
    </button>

    <div class="modal fade" id="klAssistantModal" tabindex="-1">
      <div class="modal-dialog modal-dialog-centered modal-dialog-scrollable">
        <div class="modal-content border-0 rounded-4 shadow-lg">
          <div class="modal-header border-0 bg-cream-soft">
            <div>
              <h5 class="modal-title mb-0"><i class="bi bi-robot text-teal me-2"></i>KindLink Assistant</h5>
              <small id="kl-ai-mode-badge" class="text-muted">Checking assistant mode...</small>
            </div>
            <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
          </div>
          <div class="modal-body">
            <div class="d-flex flex-wrap gap-1 mb-3" id="kl-ai-chips">
              <button type="button" class="btn btn-sm btn-light border" onclick="askAssistantPrompt('How do KindCredits work?')">How do KindCredits work?</button>
              <button type="button" class="btn btn-sm btn-light border" onclick="askAssistantPrompt('How do Online & Offline skill sessions work?')">Online/Offline Skills</button>
              <button type="button" class="btn btn-sm btn-light border" onclick="askAssistantPrompt('Help me draft a help request for laptop Wi-Fi repair')">Draft Help Request</button>
              <button type="button" class="btn btn-sm btn-light border" onclick="askAssistantPrompt('How do I file a complaint?')">Complaints</button>
            </div>

            <div id="kl-ai-thread" class="d-flex flex-column gap-2 mb-3" style="max-height:300px;overflow-y:auto;">
              <div class="p-3 rounded-3 bg-cream-soft small">
                Hello! I am <strong>KindLink Assistant</strong>. Ask me about Help, Skill, or Resource Exchange, KindCredits, Messages, Audio Calls, or ask me to draft a request (you always review and confirm before publishing).
              </div>
            </div>

            <form id="kl-ai-form" class="input-group">
              <input type="text" id="kl-ai-input" class="form-control" maxlength="800" placeholder="Ask a question or request a draft..." required>
              <button type="submit" id="kl-ai-send" class="btn btn-sage">Ask</button>
            </form>
          </div>
        </div>
      </div>
    </div>
  `;
  document.body.appendChild(container);

  document.getElementById('kl-assistant-fab').addEventListener('click', async () => {
    new bootstrap.Modal(document.getElementById('klAssistantModal')).show();
    try {
      const st = await apiFetch('/assistant/status');
      document.getElementById('kl-ai-mode-badge').textContent = st.aiConfigured
        ? 'Live AI Mode (Backend Secured)'
        : 'Built-in FAQ & Guided Drafting Mode (No external AI key configured)';
    } catch {
      document.getElementById('kl-ai-mode-badge').textContent = 'Built-in FAQ Mode';
    }
  });

  document.getElementById('kl-ai-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const input = document.getElementById('kl-ai-input');
    const q = input.value.trim();
    if (!q) return;
    input.value = '';
    await askAssistantPrompt(q);
  });
}

async function askAssistantPrompt(question) {
  const thread = document.getElementById('kl-ai-thread');
  const sendBtn = document.getElementById('kl-ai-send');
  if (!thread) return;

  thread.insertAdjacentHTML('beforeend', `<div class="align-self-end bg-sage text-white rounded-3 px-3 py-2 small" style="max-width:85%;">${escapeHtml(question)}</div>`);
  const loadId = 'ai-load-' + Date.now();
  thread.insertAdjacentHTML('beforeend', `<div id="${loadId}" class="align-self-start bg-light border rounded-3 px-3 py-2 small text-muted"><span class="spinner-border spinner-border-sm me-1"></span>Thinking...</div>`);
  thread.scrollTop = thread.scrollHeight;
  setButtonLoading(sendBtn, true, '...');

  try {
    const res = await apiFetch('/assistant/ask', {
      method: 'POST',
      body: JSON.stringify({ question })
    });
    const loader = document.getElementById(loadId);
    if (loader) loader.remove();

    let extra = '';
    if (res.draftedTitle && res.draftedDescription) {
      const draftJson = escapeHtml(JSON.stringify({
        title: res.draftedTitle,
        category: res.suggestedCategory || 'Home & Garden',
        description: res.draftedDescription
      }));
      extra += `
        <div class="mt-2 p-2 rounded-2 bg-white border small">
          <div class="fw-bold text-forest">${escapeHtml(res.draftedTitle)}</div>
          <div class="text-muted-kl my-1">${escapeHtml(res.draftedDescription)}</div>
          <div class="small text-teal mb-2">Suggested Category: <strong>${escapeHtml(res.suggestedCategory || 'General')}</strong></div>
          <button type="button" class="btn btn-sm btn-sage" onclick="applyAssistantHelpDraft(this)" data-draft="${draftJson}">
            Review &amp; Open in Help Form (Confirmation Required)
          </button>
        </div>
      `;
    } else if (res.suggestedPageUrl) {
      extra += `<div class="mt-2"><a href="${escapeHtml(res.suggestedPageUrl)}" class="btn btn-sm btn-outline-sage">Open Suggested Page &rarr;</a></div>`;
    }

    thread.insertAdjacentHTML('beforeend', `
      <div class="align-self-start bg-cream-soft border rounded-3 px-3 py-2 small" style="max-width:92%;">
        <div class="text-muted mb-1" style="font-size:0.7rem;">Mode: ${escapeHtml(res.mode)}</div>
        <div>${escapeHtml(res.reply)}</div>
        ${extra}
      </div>
    `);
    thread.scrollTop = thread.scrollHeight;
  } catch (err) {
    const loader = document.getElementById(loadId);
    if (loader) loader.remove();
    thread.insertAdjacentHTML('beforeend', `<div class="alert alert-danger py-2 px-3 small mb-0">${escapeHtml(err.message)}</div>`);
  } finally {
    setButtonLoading(sendBtn, false);
  }
}

function applyAssistantHelpDraft(btn) {
  const raw = btn.getAttribute('data-draft');
  if (raw) {
    sessionStorage.setItem('kl_help_draft', raw);
  }
  window.location.href = './help.html?draft=1';
}

/* ================= AUDIO-ONLY WEBRTC CALLING ================= */
let klCallPc = null;
let klLocalStream = null;
let klActiveCallId = null;
let klCallPollInterval = null;
let klIncomingInterval = null;
let klProcessedIceCount = 0;
let klMicMuted = false;

function initAudioCallSystem() {
  if (!document.getElementById('klAudioCallModal')) {
    const wrap = document.createElement('div');
    wrap.innerHTML = `
      <div class="modal fade" id="klAudioCallModal" data-bs-backdrop="static" tabindex="-1">
        <div class="modal-dialog modal-dialog-centered modal-sm">
          <div class="modal-content border-0 rounded-4 shadow text-center p-3">
            <div class="modal-body">
              <div class="badge bg-sage-soft text-forest mb-2"><i class="bi bi-telephone-fill me-1"></i>In-App Audio Call</div>
              <div id="kl-call-avatar" class="d-flex justify-content-center my-2"></div>
              <h5 id="kl-call-partner" class="mb-1">Participant</h5>
              <div id="kl-call-status" class="small text-muted-kl mb-3">Initializing...</div>
              <div class="text-muted mb-3" style="font-size:0.72rem;">Audio only &bull; Phone numbers hidden &bull; Not recorded</div>
              <audio id="kl-remote-audio" autoplay playsinline></audio>
              <div id="kl-call-incoming-btns" class="d-none justify-content-center gap-2 mb-2">
                <button type="button" class="btn btn-success" id="kl-call-accept-btn"><i class="bi bi-telephone-fill me-1"></i>Accept</button>
                <button type="button" class="btn btn-danger" id="kl-call-decline-btn"><i class="bi bi-telephone-x-fill me-1"></i>Decline</button>
              </div>
              <div id="kl-call-active-btns" class="d-flex justify-content-center gap-2">
                <button type="button" class="btn btn-outline-secondary" id="kl-call-mute-btn"><i class="bi bi-mic-fill me-1"></i>Mute</button>
                <button type="button" class="btn btn-danger" id="kl-call-end-btn"><i class="bi bi-telephone-x-fill me-1"></i>End</button>
              </div>
            </div>
          </div>
        </div>
      </div>
    `;
    document.body.appendChild(wrap);

    document.getElementById('kl-call-mute-btn').addEventListener('click', () => {
      if (!klLocalStream) return;
      klMicMuted = !klMicMuted;
      klLocalStream.getAudioTracks().forEach(t => { t.enabled = !klMicMuted; });
      const btn = document.getElementById('kl-call-mute-btn');
      btn.innerHTML = klMicMuted
        ? '<i class="bi bi-mic-mute-fill text-danger me-1"></i>Unmute'
        : '<i class="bi bi-mic-fill me-1"></i>Mute';
    });

    document.getElementById('kl-call-end-btn').addEventListener('click', () => endActiveAudioCall());
  }

  if (klIncomingInterval) clearInterval(klIncomingInterval);
  klIncomingInterval = setInterval(pollIncomingAudioCall, 4000);
}

async function pollIncomingAudioCall() {
  if (!AuthStorage.isLoggedIn() || klActiveCallId) return;
  try {
    const incoming = await apiFetch('/calls/incoming');
    if (incoming && incoming.length > 0) {
      showIncomingAudioCallModal(incoming[0]);
    }
  } catch {}
}

async function startAudioCall(exchangeType, exchangeId, partnerName, partnerAvatarUrl = '') {
  if (!requireAuth()) return;
  if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia || !window.RTCPeerConnection) {
    showToast('Audio calling is not supported in this browser. Opening Messages as fallback.', 'warning');
    return;
  }

  try {
    klLocalStream = await navigator.mediaDevices.getUserMedia({ audio: true, video: false });
  } catch (err) {
    showToast('Microphone permission denied or unavailable. Please use Messages instead.', 'warning');
    return;
  }

  try {
    const call = await apiFetch('/calls/start', {
      method: 'POST',
      body: JSON.stringify({ exchangeType, exchangeId })
    });
    klActiveCallId = call.id;
    klProcessedIceCount = 0;
    klMicMuted = false;

    openCallUi(partnerName || call.calleeName, partnerAvatarUrl || call.calleeAvatarUrl, 'Calling...', false);
    setupPeerConnection(call.id, true);

    const offer = await klCallPc.createOffer();
    await klCallPc.setLocalDescription(offer);
    await apiFetch(`/calls/${call.id}/offer`, {
      method: 'POST',
      body: JSON.stringify({ sdp: JSON.stringify(offer) })
    });

    startCallSignalingPoll(call.id, true);
  } catch (err) {
    cleanupAudioCall();
    showToast(err.message, 'danger');
  }
}

function showIncomingAudioCallModal(call) {
  klActiveCallId = call.id;
  klProcessedIceCount = 0;
  klMicMuted = false;
  openCallUi(call.callerName, call.callerAvatarUrl, `Incoming call (${call.exchangeType} #${call.exchangeId})`, true);

  document.getElementById('kl-call-accept-btn').onclick = async () => {
    if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia || !window.RTCPeerConnection) {
      showToast('Browser does not support WebRTC audio.', 'danger');
      return;
    }
    try {
      klLocalStream = await navigator.mediaDevices.getUserMedia({ audio: true, video: false });
    } catch {
      showToast('Microphone permission denied.', 'warning');
      await apiFetch(`/calls/${call.id}/decline`, { method: 'POST' });
      cleanupAudioCall();
      return;
    }

    document.getElementById('kl-call-incoming-btns').classList.add('d-none');
    document.getElementById('kl-call-incoming-btns').classList.remove('d-flex');
    document.getElementById('kl-call-active-btns').classList.remove('d-none');
    document.getElementById('kl-call-active-btns').classList.add('d-flex');
    document.getElementById('kl-call-status').textContent = 'Connecting audio...';

    setupPeerConnection(call.id, false);
    const latest = await apiFetch(`/calls/${call.id}`);
    if (latest.offerSdp) {
      await klCallPc.setRemoteDescription(new RTCSessionDescription(JSON.parse(latest.offerSdp)));
      const answer = await klCallPc.createAnswer();
      await klCallPc.setLocalDescription(answer);
      await apiFetch(`/calls/${call.id}/answer`, {
        method: 'POST',
        body: JSON.stringify({ sdp: JSON.stringify(answer) })
      });
    }
    startCallSignalingPoll(call.id, false);
  };

  document.getElementById('kl-call-decline-btn').onclick = async () => {
    try { await apiFetch(`/calls/${call.id}/decline`, { method: 'POST' }); } catch {}
    cleanupAudioCall();
  };
}

function openCallUi(name, avatarUrl, statusText, isIncoming) {
  document.getElementById('kl-call-avatar').innerHTML = renderAvatar(name, avatarUrl, 64);
  document.getElementById('kl-call-partner').textContent = name;
  document.getElementById('kl-call-status').textContent = statusText;
  document.getElementById('kl-call-mute-btn').innerHTML = '<i class="bi bi-mic-fill me-1"></i>Mute';

  const inc = document.getElementById('kl-call-incoming-btns');
  const act = document.getElementById('kl-call-active-btns');
  if (isIncoming) {
    inc.classList.remove('d-none'); inc.classList.add('d-flex');
    act.classList.add('d-none'); act.classList.remove('d-flex');
  } else {
    inc.classList.add('d-none'); inc.classList.remove('d-flex');
    act.classList.remove('d-none'); act.classList.add('d-flex');
  }
  bootstrap.Modal.getOrCreateInstance(document.getElementById('klAudioCallModal')).show();
}

function setupPeerConnection(callId, isCaller) {
  klCallPc = new RTCPeerConnection({
    iceServers: [{ urls: 'stun:stun.l.google.com:19302' }]
  });
  if (klLocalStream) {
    klLocalStream.getTracks().forEach(track => klCallPc.addTrack(track, klLocalStream));
  }
  klCallPc.ontrack = (event) => {
    const audioEl = document.getElementById('kl-remote-audio');
    if (audioEl && event.streams && event.streams[0]) {
      audioEl.srcObject = event.streams[0];
    }
    const st = document.getElementById('kl-call-status');
    if (st) st.textContent = 'Connected (Audio Active)';
  };
  klCallPc.onicecandidate = async (event) => {
    if (event.candidate) {
      try {
        await apiFetch(`/calls/${callId}/ice`, {
          method: 'POST',
          body: JSON.stringify({ candidateJson: JSON.stringify(event.candidate) })
        });
      } catch {}
    }
  };
}

function startCallSignalingPoll(callId, isCaller) {
  if (klCallPollInterval) clearInterval(klCallPollInterval);
  klCallPollInterval = setInterval(async () => {
    try {
      const c = await apiFetch(`/calls/${callId}`);
      if (c.status === 'DECLINED' || c.status === 'ENDED') {
        showToast(c.status === 'DECLINED' ? 'Call declined.' : 'Audio call ended.', 'warning');
        cleanupAudioCall();
        return;
      }
      if (isCaller && c.answerSdp && klCallPc && !klCallPc.currentRemoteDescription) {
        await klCallPc.setRemoteDescription(new RTCSessionDescription(JSON.parse(c.answerSdp)));
        document.getElementById('kl-call-status').textContent = 'Connected (Audio Active)';
      }
      const rawIce = isCaller ? c.calleeIce : c.callerIce;
      if (rawIce && klCallPc && klCallPc.remoteDescription) {
        const list = JSON.parse(rawIce);
        while (klProcessedIceCount < list.length) {
          await klCallPc.addIceCandidate(new RTCIceCandidate(JSON.parse(list[klProcessedIceCount])));
          klProcessedIceCount++;
        }
      }
    } catch {}
  }, 1200);
}

async function endActiveAudioCall() {
  if (klActiveCallId) {
    try { await apiFetch(`/calls/${klActiveCallId}/end`, { method: 'POST' }); } catch {}
  }
  cleanupAudioCall();
}

function cleanupAudioCall() {
  if (klCallPollInterval) { clearInterval(klCallPollInterval); klCallPollInterval = null; }
  if (klCallPc) { try { klCallPc.close(); } catch {} klCallPc = null; }
  if (klLocalStream) { klLocalStream.getTracks().forEach(t => t.stop()); klLocalStream = null; }
  klActiveCallId = null;
  klProcessedIceCount = 0;
  const modalEl = document.getElementById('klAudioCallModal');
  const inst = modalEl ? bootstrap.Modal.getInstance(modalEl) : null;
  if (inst) inst.hide();
}
