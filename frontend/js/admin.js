let adminTab = 'users';

document.addEventListener('DOMContentLoaded', async () => {
  if (!requireAuth()) return;
  await initLayout('admin');

  const me = AuthStorage.getUser();
  if (!me || me.role !== 'ADMIN') {
    showToast('Administrator access required.', 'danger');
    window.location.href = './dashboard.html';
    return;
  }

  await loadAdminStats();
  await loadAdminTab();

  document.querySelectorAll('#adminTabs .nav-link').forEach(btn => {
    btn.addEventListener('click', () => {
      document.querySelectorAll('#adminTabs .nav-link').forEach(b => b.classList.remove('active'));
      btn.classList.add('active');
      adminTab = btn.dataset.tab;
      loadAdminTab();
    });
  });
});

async function loadAdminStats() {
  try {
    const s = await apiFetch('/admin/stats');
    document.getElementById('adm-users').textContent = s.totalUsers;
    document.getElementById('adm-active-users').textContent = s.activeUsers;
    document.getElementById('adm-help').textContent = s.totalHelpRequests;
    document.getElementById('adm-skills').textContent = s.totalSkillSessions;
    document.getElementById('adm-completed').textContent = s.completedExchanges;
    document.getElementById('adm-resources').textContent = s.totalResourceListings;
    document.getElementById('adm-credits').textContent = s.totalCreditsDistributed;
    document.getElementById('adm-reports').textContent = s.openReports;
    try {
      const pend = await apiFetch('/admin/help-requests/pending');
      const badge = document.getElementById('adm-pending-badge');
      if (badge) {
        badge.textContent = pend.totalPending || 0;
        badge.className = `badge ms-1 ${(pend.urgentCount || 0) > 0 ? 'bg-danger text-white' : 'bg-warning text-dark'}`;
      }
    } catch {}
  } catch (err) {
    showToast(err.message, 'danger');
  }
}

async function loadAdminTab() {
  const box = document.getElementById('admin-tab-content');
  box.innerHTML = '<div class="text-center py-4 text-muted">Loading...</div>';

  try {
    if (adminTab === 'users') {
      const users = await apiFetch('/admin/users');
      box.innerHTML = `
        <h5 class="mb-3">User Accounts (${users.length})</h5>
        <div class="table-responsive">
          <table class="table align-middle small">
            <thead class="table-light">
              <tr><th>Name</th><th>Email</th><th>Role</th><th>Credits</th><th>Status</th><th class="text-end">Action</th></tr>
            </thead>
            <tbody>
              ${users.map(u => `
                <tr>
                  <td class="fw-semibold">${escapeHtml(u.fullName)}</td>
                  <td>${escapeHtml(u.email)}</td>
                  <td><span class="badge bg-light text-dark border">${u.role}</span></td>
                  <td>${u.creditBalance}</td>
                  <td><span class="badge ${u.active ? 'bg-success' : 'bg-danger'}">${u.active ? 'Active' : 'Suspended'}</span></td>
                  <td class="text-end">
                    ${u.role !== 'ADMIN' ? `
                      <button class="btn btn-sm ${u.active ? 'btn-outline-danger' : 'btn-outline-success'}" onclick="toggleUser(${u.id})">
                        ${u.active ? 'Suspend' : 'Activate'}
                      </button>
                    ` : '<span class="text-muted">Protected</span>'}
                  </td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      `;
    } else if (adminTab === 'rules') {
      const rules = await apiFetch('/admin/credit-rules');
      box.innerHTML = `
        <h5 class="mb-3">Configurable KindCredits Rules</h5>
        <div class="table-responsive">
          <table class="table align-middle small">
            <thead class="table-light"><tr><th>Rule</th><th>Description</th><th style="width:150px">Amount</th><th></th></tr></thead>
            <tbody>
              ${rules.map(r => `
                <tr>
                  <td class="fw-semibold">${escapeHtml(r.label)}</td>
                  <td class="text-muted">${escapeHtml(r.description)}</td>
                  <td><input type="number" min="0" max="1000" id="rule-val-${r.id}" class="form-control form-control-sm" value="${r.creditAmount}"></td>
                  <td><button class="btn btn-sm btn-sage" onclick="saveRule(${r.id})">Save</button></td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      `;
    } else if (adminTab === 'categories') {
      const cats = await apiFetch('/admin/categories');
      box.innerHTML = `
        <h5 class="mb-3">Manage Categories</h5>
        <form id="add-cat-form" class="row g-2 mb-4">
          <div class="col-md-4"><input type="text" id="cat-name" class="form-control" placeholder="New category name" required></div>
          <div class="col-md-3">
            <select id="cat-mod" class="form-select">
              <option value="HELP">HELP</option>
              <option value="SKILL">SKILL</option>
              <option value="RESOURCE">RESOURCE</option>
            </select>
          </div>
          <div class="col-md-3"><input type="text" id="cat-desc" class="form-control" placeholder="Short description"></div>
          <div class="col-md-2 d-grid"><button type="submit" class="btn btn-sage">Add Category</button></div>
        </form>
        <div class="table-responsive">
          <table class="table align-middle small">
            <thead class="table-light"><tr><th>Module</th><th>Name</th><th>Status</th><th class="text-end">Action</th></tr></thead>
            <tbody>
              ${cats.map(c => `
                <tr>
                  <td><span class="badge bg-teal-soft text-teal">${c.moduleType}</span></td>
                  <td class="fw-semibold">${escapeHtml(c.name)}</td>
                  <td><span class="badge ${c.active ? 'bg-success' : 'bg-secondary'}">${c.active ? 'Active' : 'Disabled'}</span></td>
                  <td class="text-end"><button class="btn btn-sm btn-outline-sage" onclick="toggleCat(${c.id})">${c.active ? 'Disable' : 'Enable'}</button></td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      `;
      document.getElementById('add-cat-form').addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
          await apiFetch('/admin/categories', {
            method: 'POST',
            body: JSON.stringify({
              name: document.getElementById('cat-name').value,
              moduleType: document.getElementById('cat-mod').value,
              description: document.getElementById('cat-desc').value
            })
          });
          showToast('Category added!');
          loadAdminTab();
        } catch (err) {
          showToast(err.message, 'danger');
        }
      });
    } else if (adminTab === 'reports') {
      const reports = await apiFetch('/admin/reports');
      box.innerHTML = `<h5 class="mb-3">Reported Content &amp; Safety Queue</h5>` + (reports.length ? reports.map(rep => `
        <div class="border rounded-3 p-3 mb-2 small">
          <div class="d-flex justify-content-between mb-1">
            <strong>${escapeHtml(rep.targetType)} #${rep.targetId} (Reported by ${escapeHtml(rep.reporterName)})</strong>
            <span class="badge bg-light text-dark border">${rep.status}</span>
          </div>
          <p class="mb-2">${escapeHtml(rep.reason)}</p>
          ${rep.status === 'OPEN' ? `
            <div class="d-flex gap-2">
              <button class="btn btn-sm btn-sage" onclick="resolveRep(${rep.id}, 'REVIEWED', false)">Mark Reviewed</button>
              ${rep.reportedUserId ? `<button class="btn btn-sm btn-danger" onclick="resolveRep(${rep.id}, 'REVIEWED', true)">Review &amp; Suspend User</button>` : ''}
              <button class="btn btn-sm btn-outline-secondary" onclick="resolveRep(${rep.id}, 'DISMISSED', false)">Dismiss</button>
            </div>
          ` : `<div class="text-muted">Note: ${escapeHtml(rep.adminNote || 'Resolved')}</div>`}
        </div>
      `).join('') : '<div class="kl-empty-state">No reports submitted.</div>');
    } else if (adminTab === 'transactions') {
      const txs = await apiFetch('/admin/transactions');
      box.innerHTML = `
        <h5 class="mb-3">Latest Platform Credit Transactions</h5>
        <div class="table-responsive">
          <table class="table align-middle small">
            <thead class="table-light"><tr><th>Date</th><th>User</th><th>Type</th><th>Description</th><th class="text-end">Amount</th></tr></thead>
            <tbody>
              ${txs.map(t => `
                <tr>
                  <td class="text-muted">${formatDateTime(t.createdAt)}</td>
                  <td class="fw-semibold">${escapeHtml(t.userName)}</td>
                  <td><span class="badge bg-light text-dark border">${t.transactionType}</span></td>
                  <td>${escapeHtml(t.description)}</td>
                  <td class="text-end fw-bold ${t.amount >= 0 ? 'text-success' : 'text-danger'}">${t.amount >= 0 ? '+' : ''}${t.amount}</td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      `;
    } else if (adminTab === 'complaints') {
      const list = await apiFetch('/admin/complaints');
      box.innerHTML = `<h5 class="mb-3">Exchange Complaints (${list.length})</h5>` + (list.length ? list.map(c => `
        <div class="border rounded-3 p-3 mb-3 small">
          <div class="d-flex flex-wrap justify-content-between gap-2 mb-1">
            <div><span class="badge bg-dark">${escapeHtml(c.trackingId)}</span> <strong class="ms-1">${escapeHtml(c.exchangeType)} #${c.exchangeId}</strong> &bull; ${escapeHtml(c.category)}</div>
            <span class="badge bg-light text-dark border">${c.status}</span>
          </div>
          <div class="text-muted mb-1">Complainant: <strong>${escapeHtml(c.complainantName)}</strong> ${c.againstUserName ? `&bull; Against: <strong>${escapeHtml(c.againstUserName)}</strong>` : ''}</div>
          <p class="mb-2">${escapeHtml(c.description)}</p>
          ${c.evidenceUrl ? `<div class="mb-2"><a href="${escapeHtml(resolveMediaUrl(c.evidenceUrl))}" target="_blank" class="btn btn-sm btn-light border">View Evidence</a></div>` : ''}
          ${c.statusHistory ? `<div class="mb-2 p-2 rounded-2 bg-light border text-muted" style="font-size:0.78rem;white-space:pre-line;"><strong>Audit Trail:</strong>\n${escapeHtml(c.statusHistory)}</div>` : ''}
          <div class="d-flex flex-wrap gap-2 align-items-center">
            <input type="text" id="cmp-note-${c.id}" class="form-control form-control-sm" style="max-width:300px;" value="${escapeHtml(c.adminNote || '')}" placeholder="Resolution note...">
            <button class="btn btn-sm btn-outline-teal" onclick="reviewCmp(${c.id}, 'UNDER_REVIEW', false)">Under Review</button>
            <button class="btn btn-sm btn-sage" onclick="reviewCmp(${c.id}, 'RESOLVED', false)">Resolve</button>
            ${c.againstUserId ? `<button class="btn btn-sm btn-danger" onclick="reviewCmp(${c.id}, 'RESOLVED', true)">Resolve &amp; Suspend</button>` : ''}
            <button class="btn btn-sm btn-outline-secondary" onclick="reviewCmp(${c.id}, 'REJECTED', false)">Reject</button>
          </div>
        </div>
      `).join('') : '<div class="kl-empty-state">No exchange complaints submitted yet.</div>');
    } else if (adminTab === 'listings') {
      const data = await apiFetch('/admin/listings');
      box.innerHTML = `
        <h5 class="mb-3">Help Listings (${data.helpRequests.length})</h5>
        <div class="table-responsive mb-4">
          <table class="table table-sm align-middle small">
            <thead class="table-light"><tr><th>ID</th><th>Title</th><th>Requester</th><th>Status</th><th class="text-end">Action</th></tr></thead>
            <tbody>${data.helpRequests.map(h => `<tr><td>#${h.id}</td><td>${escapeHtml(h.title)}</td><td>${escapeHtml(h.requesterName)}</td><td>${h.status}</td><td class="text-end">${h.status !== 'COMPLETED' && h.status !== 'CANCELLED' ? `<button class="btn btn-sm btn-outline-danger" onclick="adminModHelp(${h.id})">Cancel</button>` : ''}</td></tr>`).join('')}</tbody>
          </table>
        </div>
        <h5 class="mb-3">Skill Listings (${data.skills.length})</h5>
        <div class="table-responsive mb-4">
          <table class="table table-sm align-middle small">
            <thead class="table-light"><tr><th>ID</th><th>Title</th><th>Teacher</th><th>Mode</th><th>Active</th><th class="text-end">Action</th></tr></thead>
            <tbody>${data.skills.map(s => `<tr><td>#${s.id}</td><td>${escapeHtml(s.title)}</td><td>${escapeHtml(s.teacherName)}</td><td>${s.teachingMode}</td><td>${s.active ? 'Yes' : 'Hidden'}</td><td class="text-end"><button class="btn btn-sm btn-outline-sage" onclick="adminModSkill(${s.id})">${s.active ? 'Disable' : 'Enable'}</button></td></tr>`).join('')}</tbody>
          </table>
        </div>
        <h5 class="mb-3">Resource Listings (${data.resources.length})</h5>
        <div class="table-responsive">
          <table class="table table-sm align-middle small">
            <thead class="table-light"><tr><th>ID</th><th>Title</th><th>Owner</th><th>Status</th><th>Active</th><th class="text-end">Action</th></tr></thead>
            <tbody>${data.resources.map(r => `<tr><td>#${r.id}</td><td>${escapeHtml(r.title)}</td><td>${escapeHtml(r.ownerName)}</td><td>${r.resourceStatus}</td><td>${r.active ? 'Yes' : 'Hidden'}</td><td class="text-end"><button class="btn btn-sm btn-outline-sage" onclick="adminModRes(${r.id})">${r.active ? 'Disable' : 'Enable'}</button></td></tr>`).join('')}</tbody>
          </table>
        </div>
      `;
    } else if (adminTab === 'exchanges') {
      const ex = await apiFetch('/admin/exchanges');
      box.innerHTML = `
        <h5 class="mb-2">Skill Exchanges (${ex.skillExchanges.length})</h5>
        <div class="table-responsive mb-4">
          <table class="table table-sm small"><thead><tr><th>ID</th><th>Skill</th><th>Teacher</th><th>Learner</th><th>Mode</th><th>Status</th></tr></thead>
          <tbody>${ex.skillExchanges.map(s => `<tr><td>#${s.id}</td><td>${escapeHtml(s.skillTitle)}</td><td>${escapeHtml(s.teacherName)}</td><td>${escapeHtml(s.learnerName)}</td><td>${s.preferredMode || 'ONLINE'}</td><td>${s.status}</td></tr>`).join('')}</tbody></table>
        </div>
        <h5 class="mb-2">Resource Borrowing (${ex.borrowingExchanges.length})</h5>
        <div class="table-responsive">
          <table class="table table-sm small"><thead><tr><th>ID</th><th>Resource</th><th>Owner</th><th>Borrower</th><th>Return Date</th><th>Status</th></tr></thead>
          <tbody>${ex.borrowingExchanges.map(b => `<tr><td>#${b.id}</td><td>${escapeHtml(b.resourceTitle)}</td><td>${escapeHtml(b.ownerName)}</td><td>${escapeHtml(b.borrowerName)}</td><td>${escapeHtml(b.expectedReturnDate)}</td><td>${b.status}${b.overdue ? ' (OVERDUE)' : ''}</td></tr>`).join('')}</tbody></table>
        </div>
      `;
    } else if (adminTab === 'pending-help') {
      const pend = await apiFetch('/admin/help-requests/pending');
      const items = pend.items || [];
      box.innerHTML = `
        <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
          <h5 class="mb-0">Pending Help Requests (${pend.totalPending || 0})</h5>
          <div class="d-flex gap-2 align-items-center small">
            <span class="badge bg-danger">Urgent: ${pend.urgentCount || 0}</span>
            <span class="text-muted">Sorted Urgent First &bull; Older Requests First</span>
          </div>
        </div>
      ` + (items.length ? items.map(h => `
        <div class="border rounded-3 p-3 mb-3 small bg-cream-soft">
          <div class="d-flex flex-wrap justify-content-between align-items-start gap-2 mb-2">
            <div>
              <span class="badge ${h.priority === 'URGENT' ? 'bg-danger text-white' : 'bg-light text-dark border'}">${h.priority}</span>
              <span class="badge bg-sage-soft text-forest ms-1">${escapeHtml(h.category)}</span>
              <strong class="ms-2 fs-6">${escapeHtml(h.title)}</strong>
            </div>
            <span class="badge bg-warning text-dark"><i class="bi bi-clock me-1"></i>Waiting ${escapeHtml(h.waitingLabel || '0 mins')}</span>
          </div>
          <p class="mb-2">${escapeHtml(h.description)}</p>
          <div class="text-muted mb-3">Requester: <strong>${escapeHtml(h.requesterName)}</strong> &bull; Location: ${escapeHtml(h.location)} &bull; Submitted: ${formatDateTime(h.createdAt)}</div>
          <div class="d-flex flex-wrap gap-2 align-items-center">
            <button class="btn btn-sm btn-sage" onclick="approvePendingHelp(${h.id})"><i class="bi bi-check-circle me-1"></i>Approve Request</button>
            <input type="text" id="help-reject-reason-${h.id}" class="form-control form-control-sm" style="max-width:320px;" minlength="5" maxlength="500" placeholder="Required rejection reason (min 5 chars)...">
            <button class="btn btn-sm btn-outline-danger" onclick="rejectPendingHelp(${h.id})"><i class="bi bi-x-circle me-1"></i>Reject &amp; Refund</button>
          </div>
        </div>
      `).join('') : '<div class="kl-empty-state">No help requests waiting for admin review right now.</div>');
    } else if (adminTab === 'safety') {
      const alerts = await apiFetch('/admin/safety-alerts');
      box.innerHTML = `
        <div class="border rounded-3 p-3 mb-4 bg-white small">
          <strong class="text-forest d-block mb-2"><i class="bi bi-clipboard2-check text-sage me-1"></i>Admin Safety Review Checklist</strong>
          <ul class="mb-0 ps-3 text-muted-kl">
            <li>Review pending Help requests for community relevance, spam, or missing clarity before approving.</li>
            <li>Monitor pending/under-review Complaints and document clear notes for every status decision.</li>
            <li>Check overdue borrowing alerts below and follow up without assuming guilt.</li>
            <li>Review repeated disputes flagged here before applying account restrictions — never apply automatic unverified penalties.</li>
          </ul>
        </div>
        <div class="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-3">
          <h5 class="mb-0">Trust &amp; Safety Review Watchlist (${alerts.length})</h5>
          <span class="badge bg-sage-soft text-forest">Admin Review Only &bull; No Automatic Penalties</span>
        </div>
      ` + (alerts.length ? alerts.map(a => `
        <div class="border rounded-3 p-3 mb-2 small bg-cream-soft">
          <div class="d-flex justify-content-between align-items-center mb-1">
            <strong>${escapeHtml(a.alertType.replaceAll('_', ' '))}</strong>
            <span class="badge ${a.severity === 'HIGH' ? 'bg-danger' : 'bg-warning text-dark'}">${escapeHtml(a.severity)}</span>
          </div>
          <p class="mb-0">${escapeHtml(a.summary)}</p>
        </div>
      `).join('') : '<div class="kl-empty-state">No suspicious activity or overdue loans flagged right now.</div>');
    }
  } catch (err) {
    box.innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
  }
}

async function toggleUser(id) {
  try {
    await apiFetch(`/admin/users/${id}/toggle-active`, { method: 'PATCH' });
    showToast('User account status updated.');
    await loadAdminStats();
    await loadAdminTab();
  } catch (err) {
    showToast(err.message, 'danger');
  }
}

async function saveRule(id) {
  try {
    const val = Number(document.getElementById(`rule-val-${id}`).value);
    await apiFetch(`/admin/credit-rules/${id}`, { method: 'PUT', body: JSON.stringify({ creditAmount: val }) });
    showToast('Credit rule updated!');
  } catch (err) {
    showToast(err.message, 'danger');
  }
}

async function toggleCat(id) {
  try {
    await apiFetch(`/admin/categories/${id}/toggle`, { method: 'PATCH' });
    showToast('Category updated.');
    loadAdminTab();
  } catch (err) {
    showToast(err.message, 'danger');
  }
}

async function resolveRep(id, status, suspend) {
  try {
    await apiFetch(`/admin/reports/${id}/resolve`, {
      method: 'POST',
      body: JSON.stringify({ status, suspendReportedUser: suspend, adminNote: `Resolved as ${status}` })
    });
    showToast('Report updated.');
    await loadAdminStats();
    await loadAdminTab();
  } catch (err) {
    showToast(err.message, 'danger');
  }
}

async function reviewCmp(id, status, suspend) {
  try {
    const adminNote = document.getElementById(`cmp-note-${id}`)?.value || '';
    await apiFetch(`/admin/complaints/${id}/review`, {
      method: 'POST',
      body: JSON.stringify({ status, adminNote, suspendAgainstUser: suspend })
    });
    showToast('Complaint updated.');
    await loadAdminStats();
    await loadAdminTab();
  } catch (err) {
    showToast(err.message, 'danger');
  }
}

async function adminModHelp(id) {
  try {
    await apiFetch(`/admin/listings/help/${id}/cancel`, { method: 'PATCH' });
    showToast('Help listing cancelled.');
    loadAdminTab();
  } catch (err) { showToast(err.message, 'danger'); }
}

async function adminModSkill(id) {
  try {
    await apiFetch(`/admin/listings/skill/${id}/toggle`, { method: 'PATCH' });
    showToast('Skill listing updated.');
    loadAdminTab();
  } catch (err) { showToast(err.message, 'danger'); }
}

async function adminModRes(id) {
  try {
    await apiFetch(`/admin/listings/resource/${id}/toggle`, { method: 'PATCH' });
    showToast('Resource listing updated.');
    loadAdminTab();
  } catch (err) { showToast(err.message, 'danger'); }
}

async function approvePendingHelp(id) {
  try {
    await apiFetch(`/admin/help-requests/${id}/approve`, { method: 'POST' });
    showToast('Help request approved and published!');
    await loadAdminStats();
    await loadAdminTab();
  } catch (err) { showToast(err.message, 'danger'); }
}

async function rejectPendingHelp(id) {
  const input = document.getElementById(`help-reject-reason-${id}`);
  const reason = input ? input.value.trim() : '';
  if (reason.length < 5) {
    showToast('Please enter a clear rejection reason (at least 5 characters).', 'warning');
    if (input) input.focus();
    return;
  }
  try {
    await apiFetch(`/admin/help-requests/${id}/reject`, {
      method: 'POST',
      body: JSON.stringify({ reason })
    });
    showToast('Help request rejected and KindCredits refunded.');
    await loadAdminStats();
    await loadAdminTab();
  } catch (err) { showToast(err.message, 'danger'); }
}
