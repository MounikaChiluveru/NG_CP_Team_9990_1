let currentTab = 'browse';

document.addEventListener('DOMContentLoaded', async () => {
  await initLayout('help');
  await loadHelpCategories();

  const urlParams = new URLSearchParams(window.location.search);
  if (urlParams.get('q')) {
    document.getElementById('filter-keyword').value = urlParams.get('q');
  }
  if (urlParams.get('draft') === '1' && sessionStorage.getItem('kl_help_draft')) {
    try {
      const draft = JSON.parse(sessionStorage.getItem('kl_help_draft'));
      sessionStorage.removeItem('kl_help_draft');
      if (AuthStorage.isLoggedIn()) {
        document.getElementById('help-title').value = draft.title || '';
        document.getElementById('help-desc').value = draft.description || '';
        if (draft.category) document.getElementById('help-category').value = draft.category;
        new bootstrap.Modal(document.getElementById('newHelpModal')).show();
      }
    } catch {}
  }
  if (typeof initVoiceSearch === 'function') {
    initVoiceSearch({
      inputId: 'filter-keyword',
      buttonId: 'help-voice-btn',
      statusId: 'help-voice-status'
    });
  }
  await loadCurrentTab();

  document.querySelectorAll('#helpTabs .nav-link').forEach(btn => {
    btn.addEventListener('click', () => {
      if (btn.dataset.tab !== 'browse' && !requireAuth()) return;
      document.querySelectorAll('#helpTabs .nav-link').forEach(b => b.classList.remove('active'));
      btn.classList.add('active');
      currentTab = btn.dataset.tab;
      document.getElementById('help-filter-bar').classList.toggle('d-none', currentTab !== 'browse');
      loadCurrentTab();
    });
  });

  document.getElementById('btn-search-help').addEventListener('click', loadCurrentTab);
  document.getElementById('filter-keyword').addEventListener('keydown', e => {
    if (e.key === 'Enter') loadCurrentTab();
  });

  document.getElementById('btn-open-new-help').addEventListener('click', () => {
    if (!requireAuth()) return;
    new bootstrap.Modal(document.getElementById('newHelpModal')).show();
  });

  document.getElementById('create-help-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const btn = e.target.querySelector('button[type="submit"]');
    setButtonLoading(btn, true, 'Posting...');
    try {
      await apiFetch('/help-requests', {
        method: 'POST',
        body: JSON.stringify({
          title: document.getElementById('help-title').value,
          category: document.getElementById('help-category').value,
          priority: document.getElementById('help-priority').value,
          location: document.getElementById('help-location').value,
          description: document.getElementById('help-desc').value
        })
      });
      bootstrap.Modal.getInstance(document.getElementById('newHelpModal')).hide();
      e.target.reset();
      showToast('Help request submitted for Admin approval! View status under "My Help Requests".');
      currentTab = 'mine';
      document.querySelectorAll('#helpTabs .nav-link').forEach(b => b.classList.toggle('active', b.dataset.tab === 'mine'));
      document.getElementById('help-filter-bar').classList.add('d-none');
      await initLayout('help');
      await loadCurrentTab();
    } catch (err) {
      showToast(err.message, 'danger');
    } finally {
      setButtonLoading(btn, false);
    }
  });

  document.getElementById('apply-help-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const btn = e.target.querySelector('button[type="submit"]');
    const id = document.getElementById('apply-help-id').value;
    setButtonLoading(btn, true, 'Sending...');
    try {
      await apiFetch(`/help-requests/${id}/apply`, {
        method: 'POST',
        body: JSON.stringify({ message: document.getElementById('apply-message').value })
      });
      bootstrap.Modal.getInstance(document.getElementById('applyHelpModal')).hide();
      e.target.reset();
      showToast('Application sent to requester!');
      await loadCurrentTab();
    } catch (err) {
      showToast(err.message, 'danger');
    } finally {
      setButtonLoading(btn, false);
    }
  });
});

async function loadHelpCategories() {
  try {
    const cats = await apiFetch('/categories?moduleType=HELP');
    const filterSel = document.getElementById('filter-category');
    const formSel = document.getElementById('help-category');
    cats.forEach(c => {
      filterSel.insertAdjacentHTML('beforeend', `<option value="${escapeHtml(c.name)}">${escapeHtml(c.name)}</option>`);
      formSel.insertAdjacentHTML('beforeend', `<option value="${escapeHtml(c.name)}">${escapeHtml(c.name)}</option>`);
    });
  } catch {}
}

async function loadCurrentTab() {
  const area = document.getElementById('help-content-area');
  const me = AuthStorage.getUser();
  area.innerHTML = '<div class="col-12 text-center py-4 text-muted">Loading...</div>';

  try {
    if (currentTab === 'browse') {
      const q = new URLSearchParams({
        keyword: document.getElementById('filter-keyword').value.trim(),
        category: document.getElementById('filter-category').value,
        status: document.getElementById('filter-status').value,
        priority: document.getElementById('filter-priority').value
      });
      const list = await apiFetch(`/help-requests?${q.toString()}`);
      renderHelpCards(list, area, me, false);
    } else if (currentTab === 'mine') {
      const list = await apiFetch('/help-requests/mine');
      renderHelpCards(list, area, me, true);
    } else if (currentTab === 'assigned') {
      const list = await apiFetch('/help-requests/assigned');
      renderHelpCards(list, area, me, false);
    } else if (currentTab === 'applications') {
      const apps = await apiFetch('/help-requests/my-applications');
      if (!apps.length) {
        area.innerHTML = '<div class="col-12"><div class="kl-empty-state">You have not applied to any help requests yet.</div></div>';
        return;
      }
      area.innerHTML = apps.map(a => `
        <div class="col-md-6">
          <div class="kl-card p-3">
            <div class="d-flex justify-content-between align-items-center mb-2">
              <span class="fw-bold">Request #${a.helpRequestId}</span>
              <span class="badge-status status-${a.status}">${a.status}</span>
            </div>
            <p class="small text-muted-kl mb-1">${escapeHtml(a.message)}</p>
            <small class="text-muted">Applied on ${formatDateTime(a.createdAt)}</small>
          </div>
        </div>
      `).join('');
    }
  } catch (err) {
    area.innerHTML = `<div class="col-12"><div class="alert alert-danger">${escapeHtml(err.message)}</div></div>`;
  }
}

function renderHelpCards(list, area, me, showApplications) {
  if (!list || !list.length) {
    area.innerHTML = '<div class="col-12"><div class="kl-empty-state">No help requests found matching your criteria.</div></div>';
    return;
  }

  area.innerHTML = list.map(h => {
    const isRequester = me && me.id === h.requesterId;
    const isVolunteer = me && me.id === h.assignedVolunteerId;
    const canApply = (!me || (!isRequester && !isVolunteer)) && (h.status === 'OPEN' || h.status === 'PENDING');

    let actions = '';
    if (canApply) {
      actions += `<button class="btn btn-sm btn-sage" onclick="openApplyModal(${h.id})"><i class="bi bi-hand-thumbs-up me-1"></i>Offer Help (+${h.creditReward})</button>`;
    }
    if (isVolunteer && h.status === 'ACCEPTED') {
      actions += `<button class="btn btn-sm btn-teal" onclick="helpAction(${h.id}, 'start')">Start Task</button>`;
    }
    if (isVolunteer && (h.status === 'ACCEPTED' || h.status === 'IN_PROGRESS') && !h.volunteerMarkedDone) {
      actions += `<button class="btn btn-sm btn-sage" onclick="helpAction(${h.id}, 'mark-done')">Mark Completed</button>`;
    }
    if (isRequester && (h.status === 'ACCEPTED' || h.status === 'IN_PROGRESS')) {
      actions += `<button class="btn btn-sm btn-sage" onclick="helpAction(${h.id}, 'confirm')">Confirm Completion &amp; Pay Credits</button>`;
    }
    if (isRequester && (h.status === 'PENDING_REVIEW' || h.status === 'OPEN' || h.status === 'PENDING' || h.status === 'ACCEPTED')) {
      actions += `<button class="btn btn-sm btn-outline-danger" onclick="helpAction(${h.id}, 'cancel')">Cancel</button>`;
    }
    if ((isRequester || isVolunteer) && (h.status === 'ACCEPTED' || h.status === 'IN_PROGRESS' || h.status === 'COMPLETED') && h.assignedVolunteerId) {
      const chatPartnerId = isRequester ? h.assignedVolunteerId : h.requesterId;
      const partnerName = isRequester ? h.assignedVolunteerName : h.requesterName;
      const partnerAvatar = isRequester ? h.assignedVolunteerAvatarUrl : h.requesterAvatarUrl;
      actions += `<button class="btn btn-sm btn-outline-sage" onclick="openChatWith(${chatPartnerId}, 'HELP', ${h.id})"><i class="bi bi-chat-dots me-1"></i>Chat with Participant</button>`;
      actions += `<button class="btn btn-sm btn-outline-teal" onclick="startAudioCall('HELP', ${h.id}, '${escapeHtml(partnerName)}', '${escapeHtml(partnerAvatar || '')}')"><i class="bi bi-telephone me-1"></i>Audio Call</button>`;
      actions += `<a class="btn btn-sm btn-outline-danger" href="./complaints.html?type=HELP&id=${h.id}"><i class="bi bi-exclamation-triangle me-1"></i>Report Issue</a>`;
    }
    if ((isRequester || isVolunteer) && h.status === 'COMPLETED') {
      const partnerName = isRequester ? h.assignedVolunteerName : h.requesterName;
      actions += `<button class="btn btn-sm btn-outline-sage" onclick="openReviewModal('HELP', ${h.id}, '${escapeHtml(partnerName)}')"><i class="bi bi-star me-1"></i>Leave Review</button>`;
    }
    if (me) {
      actions += `<button class="btn btn-sm btn-light border" onclick="toggleBookmark('HELP', ${h.id}, this)" title="Save listing"><i class="bi bi-bookmark"></i></button>`;
    }
    if (me && !isRequester) {
      actions += `<button class="btn btn-sm btn-link text-danger text-decoration-none ms-auto" onclick="openReportModal('HELP_REQUEST', ${h.id}, ${h.requesterId})"><i class="bi bi-flag"></i></button>`;
    }

    let appsHtml = '';
    if (showApplications && h.applications && h.applications.length && (h.status === 'OPEN' || h.status === 'PENDING')) {
      appsHtml = `
        <div class="mt-3 pt-3 border-top">
          <div class="small fw-bold mb-2">Volunteer Applications (${h.applications.length}):</div>
          ${h.applications.map(app => `
            <div class="d-flex justify-content-between align-items-center bg-cream-soft rounded-3 p-2 mb-2 small">
              <div class="d-flex align-items-center gap-2">
                ${renderAvatar(app.volunteerName, app.volunteerAvatarUrl, 32)}
                <div>
                  <a href="#" class="fw-bold text-forest text-decoration-none" onclick="event.preventDefault();openUserProfileModal(${app.volunteerId})">${escapeHtml(app.volunteerName)}</a>
                  <span class="text-muted">(&#9733; ${app.volunteerRating.toFixed(1)})</span>
                  <div class="text-muted-kl">${escapeHtml(app.message)}</div>
                </div>
              </div>
              ${app.status === 'PENDING' ? `
                <div class="d-flex gap-1">
                  <button class="btn btn-sm btn-sage py-0 px-2" onclick="decideApplication(${h.id}, ${app.id}, 'accept')">Accept</button>
                  <button class="btn btn-sm btn-outline-secondary py-0 px-2" onclick="decideApplication(${h.id}, ${app.id}, 'reject')">Decline</button>
                </div>
              ` : `<span class="badge-status status-${app.status}">${app.status}</span>`}
            </div>
          `).join('')}
        </div>
      `;
    }

    const statusLabel = h.status === 'PENDING_REVIEW'
      ? 'Pending Admin Approval'
      : (h.status === 'OPEN' && h.adminDecision === 'APPROVED' ? 'Approved &amp; Open' : h.status);

    let reviewNoteHtml = '';
    if (h.status === 'PENDING_REVIEW') {
      reviewNoteHtml = `<div class="alert alert-warning py-2 px-3 small mb-2"><i class="bi bi-hourglass-split me-1"></i>Pending Admin Approval (waiting ${escapeHtml(h.waitingLabel || 'just now')}). Requests are reviewed before appearing publicly; urgent requests are prioritized.</div>`;
    } else if (h.status === 'REJECTED') {
      reviewNoteHtml = `<div class="alert alert-danger py-2 px-3 small mb-2"><strong>Rejected by Admin${h.reviewedByName ? ' (' + escapeHtml(h.reviewedByName) + ')' : ''}:</strong> ${escapeHtml(h.rejectionReason || 'Did not meet community help guidelines.')}<div class="mt-1 text-muted">Your ${h.creditCost} KindCredits were refunded.</div></div>`;
    }

    return `
      <div class="col-md-6">
        <div class="kl-card p-4 h-100 d-flex flex-column">
          <div class="d-flex justify-content-between align-items-start gap-2 mb-2">
            <span class="badge bg-sage-soft text-forest">${escapeHtml(h.category)}</span>
            <div class="d-flex gap-1">
              <span class="badge ${h.priority === 'URGENT' ? 'bg-danger text-white' : 'bg-light text-dark border'}">${h.priority}</span>
              <span class="badge-status status-${h.status}">${statusLabel}</span>
            </div>
          </div>
          <h5 class="fw-bold mb-2">${escapeHtml(h.title)}</h5>
          <p class="small text-muted-kl flex-grow-1">${escapeHtml(h.description)}</p>
          ${reviewNoteHtml}
          <div class="small text-muted-kl mb-3">
            <div class="d-flex align-items-center gap-2 mb-1">
              ${renderAvatar(h.requesterName, h.requesterAvatarUrl, 28)}
              <span>Requested by <a href="#" class="fw-bold text-forest text-decoration-none" onclick="event.preventDefault();openUserProfileModal(${h.requesterId})">${escapeHtml(h.requesterName)}</a> &bull; <i class="bi bi-geo-alt me-1"></i>${escapeHtml(h.location)}</span>
            </div>
            ${h.assignedVolunteerName ? `<div class="d-flex align-items-center gap-2 mt-1">${renderAvatar(h.assignedVolunteerName, h.assignedVolunteerAvatarUrl, 24)}<span>Volunteer: <a href="#" class="fw-bold text-teal text-decoration-none" onclick="event.preventDefault();openUserProfileModal(${h.assignedVolunteerId})">${escapeHtml(h.assignedVolunteerName)}</a> ${h.volunteerMarkedDone && h.status !== 'COMPLETED' ? '<span class="badge bg-warning text-dark">Marked Done - Awaiting Confirmation</span>' : ''}</span></div>` : ''}
          </div>
          <div class="d-flex flex-wrap gap-2 align-items-center pt-2 border-top">
            ${actions || `<span class="small text-muted">Applications: ${h.applicationCount}</span>`}
          </div>
          ${appsHtml}
        </div>
      </div>
    `;
  }).join('');
}

function openApplyModal(helpId) {
  if (!requireAuth()) return;
  document.getElementById('apply-help-id').value = helpId;
  new bootstrap.Modal(document.getElementById('applyHelpModal')).show();
}

async function decideApplication(helpId, appId, decision) {
  try {
    await apiFetch(`/help-requests/${helpId}/applications/${appId}/${decision}`, { method: 'POST' });
    showToast(decision === 'accept' ? 'Volunteer assigned!' : 'Application declined.');
    await loadCurrentTab();
  } catch (err) {
    showToast(err.message, 'danger');
  }
}

async function helpAction(helpId, action) {
  try {
    await apiFetch(`/help-requests/${helpId}/${action}`, { method: 'POST' });
    showToast('Help request updated!');
    await initLayout('help');
    await loadCurrentTab();
  } catch (err) {
    showToast(err.message, 'danger');
  }
}
