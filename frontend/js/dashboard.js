document.addEventListener('DOMContentLoaded', async () => {
  if (!requireAuth()) return;
  await initLayout('dashboard');
  await loadDashboard();

  document.getElementById('dash-mark-read').addEventListener('click', async () => {
    await apiFetch('/notifications/read-all', { method: 'POST' });
    loadDashboard();
    loadHeaderNotifications();
  });
});

async function loadDashboard() {
  try {
    const d = await apiFetch('/dashboard');
    const p = d.profile;

    document.getElementById('dash-welcome').textContent = `Welcome back, ${p.fullName}!`;
    document.getElementById('dash-subtitle').textContent = `${p.role} • ${p.location || 'KindLink Community'} • ${d.unreadNotifications} unread notification(s)`;

    document.getElementById('dash-balance').textContent = d.creditBalance;
    document.getElementById('dash-earned').textContent = d.totalEarned;
    document.getElementById('dash-spent').textContent = d.totalSpent;

    document.getElementById('dash-help-count').textContent = d.myHelpRequests.length;
    document.getElementById('dash-assigned-count').textContent = d.volunteerAssignments.length;
    document.getElementById('dash-skill-count').textContent = d.skillExchanges.length;
    document.getElementById('dash-contrib-count').textContent = p.completedContributions;
    document.getElementById('dash-rating').textContent = p.averageRating.toFixed(1);

    // Help & Volunteer List
    const helpItems = [
      ...d.myHelpRequests.map(h => ({ ...h, kind: 'My Request' })),
      ...d.volunteerAssignments.map(h => ({ ...h, kind: 'Volunteering' }))
    ].slice(0, 5);

    const helpContainer = document.getElementById('dash-help-list');
    helpContainer.innerHTML = helpItems.length ? helpItems.map(h => `
      <div class="d-flex justify-content-between align-items-center py-2 border-bottom">
        <div>
          <span class="badge bg-light text-dark border me-2">${h.kind}</span>
          <strong class="text-forest">${escapeHtml(h.title)}</strong>
          <div class="small text-muted-kl">${escapeHtml(h.category)} &bull; ${escapeHtml(h.location)}</div>
        </div>
        <span class="badge-status status-${h.status}">${h.status}</span>
      </div>
    `).join('') : '<div class="kl-empty-state py-3">No active help requests or volunteer tasks yet.</div>';

    // Skill & Resource Exchanges
    const exchangeHtml = [];
    d.skillExchanges.slice(0, 3).forEach(sx => {
      exchangeHtml.push(`
        <div class="d-flex justify-content-between align-items-center py-2 border-bottom">
          <div>
            <span class="badge bg-teal-soft text-teal me-2">Skill</span>
            <strong>${escapeHtml(sx.skillTitle)}</strong>
            <div class="small text-muted-kl">Teacher: ${escapeHtml(sx.teacherName)} &bull; Learner: ${escapeHtml(sx.learnerName)}</div>
          </div>
          <span class="badge-status status-${sx.status}">${sx.status}</span>
        </div>
      `);
    });
    d.borrowingActivities.slice(0, 3).forEach(br => {
      exchangeHtml.push(`
        <div class="d-flex justify-content-between align-items-center py-2 border-bottom">
          <div>
            <span class="badge bg-sage-soft text-forest me-2">Resource</span>
            <strong>${escapeHtml(br.resourceTitle)}</strong>
            <div class="small text-muted-kl">Return by ${escapeHtml(br.expectedReturnDate)} ${br.overdue ? '<span class="text-danger fw-bold">(OVERDUE)</span>' : ''}</div>
          </div>
          <span class="badge-status status-${br.overdue ? 'OVERDUE' : br.status}">${br.overdue ? 'OVERDUE' : br.status}</span>
        </div>
      `);
    });
    document.getElementById('dash-exchange-list').innerHTML = exchangeHtml.length
      ? exchangeHtml.join('')
      : '<div class="kl-empty-state py-3">No skill sessions or borrowing requests yet.</div>';

    // Recommended Opportunities
    const recCards = [];
    d.recommendedHelp.slice(0, 2).forEach(h => {
      recCards.push(`
        <div class="col-md-6">
          <div class="border rounded-3 p-3 h-100 bg-cream-soft">
            <div class="small fw-bold text-sage mb-1">Help Needed (+${h.creditReward} Credits)</div>
            <div class="fw-bold">${escapeHtml(h.title)}</div>
            <div class="small text-muted-kl mb-2">${escapeHtml(h.location)}</div>
            <a href="./help.html" class="btn btn-sm btn-outline-sage">Offer Help</a>
          </div>
        </div>
      `);
    });
    d.recommendedSkills.slice(0, 2).forEach(s => {
      recCards.push(`
        <div class="col-md-6">
          <div class="border rounded-3 p-3 h-100 bg-cream-soft">
            <div class="small fw-bold text-teal mb-1">Skill to Learn</div>
            <div class="fw-bold">${escapeHtml(s.title)}</div>
            <div class="small text-muted-kl mb-2">By ${escapeHtml(s.teacherName)}</div>
            <a href="./skills.html" class="btn btn-sm btn-outline-sage">View Skill</a>
          </div>
        </div>
      `);
    });
    document.getElementById('dash-recommended-grid').innerHTML = recCards.length
      ? recCards.join('')
      : '<div class="col-12"><div class="kl-empty-state py-3">Check the modules to explore community listings!</div></div>';

    // Recent Transactions
    const txEl = document.getElementById('dash-tx-list');
    txEl.innerHTML = d.recentTransactions.length ? d.recentTransactions.map(tx => `
      <div class="d-flex justify-content-between align-items-center py-2 border-bottom small">
        <div>
          <div class="fw-semibold">${escapeHtml(tx.description)}</div>
          <div class="text-muted">${formatDateTime(tx.createdAt)}</div>
        </div>
        <span class="fw-bold ${tx.amount >= 0 ? 'text-success' : 'text-danger'}">
          ${tx.amount >= 0 ? '+' : ''}${tx.amount}
        </span>
      </div>
    `).join('') : '<div class="text-muted small">No transactions yet.</div>';

    // Recent Notifications
    const notifEl = document.getElementById('dash-notif-list');
    notifEl.innerHTML = d.recentNotifications.length ? d.recentNotifications.map(n => `
      <div class="p-2 rounded-3 mb-2 ${n.read ? 'bg-light' : 'bg-sage-soft'} small d-flex align-items-start gap-2">
        ${renderAvatar(n.title, n.actorAvatarUrl, 28)}
        <div>
          <div class="fw-bold">${escapeHtml(n.title)}</div>
          <div class="text-muted-kl">${escapeHtml(n.message)}</div>
        </div>
      </div>
    `).join('') : '<div class="text-muted small">No recent notifications.</div>';

    // Saved Bookmarks
    const bmEl = document.getElementById('dash-bookmarks-list');
    if (bmEl) {
      try {
        const bms = await apiFetch('/community/bookmarks');
        bmEl.innerHTML = bms.length ? bms.map(b => `
          <div class="d-flex justify-content-between align-items-center py-2 border-bottom small">
            <div>
              <span class="badge bg-sage-soft text-forest me-1">${escapeHtml(b.listingType)}</span>
              <strong>${escapeHtml(b.title || ('Listing #' + b.listingId))}</strong>
              ${b.subtitle ? `<div class="text-muted">${escapeHtml(b.subtitle)}</div>` : ''}
            </div>
            <a href="${escapeHtml(b.url || './index.html')}" class="btn btn-sm btn-outline-sage py-0">Open</a>
          </div>
        `).join('') : '<div class="text-muted small">No saved listings yet. Click the bookmark icon on any Help, Skill, or Resource listing.</div>';
      } catch {
        bmEl.innerHTML = '<div class="text-muted small">Unable to load bookmarks.</div>';
      }
    }
  } catch (err) {
    showToast(err.message, 'danger');
  }
}
