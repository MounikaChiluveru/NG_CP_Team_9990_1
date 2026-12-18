document.addEventListener('DOMContentLoaded', async () => {
  await initLayout('community');
  await Promise.all([loadImpactStats(), loadCommunityPosts()]);

  document.getElementById('community-post-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    if (!requireAuth()) return;
    const btn = document.getElementById('cp-submit-btn');
    setButtonLoading(btn, true, 'Posting...');
    try {
      await apiFetch('/community/posts', {
        method: 'POST',
        body: JSON.stringify({
          category: document.getElementById('cp-category').value,
          title: document.getElementById('cp-title').value,
          content: document.getElementById('cp-content').value
        })
      });
      e.target.reset();
      showToast('Community update shared!');
      await Promise.all([loadImpactStats(), loadCommunityPosts()]);
    } catch (err) {
      showToast(err.message, 'danger');
    } finally {
      setButtonLoading(btn, false);
    }
  });
});

async function loadImpactStats() {
  try {
    const s = await apiFetch('/community/impact');
    document.getElementById('imp-help').textContent = s.helpCompleted ?? 0;
    document.getElementById('imp-skills').textContent = s.skillsShared ?? 0;
    document.getElementById('imp-resources').textContent = s.resourcesExchanged ?? 0;
    document.getElementById('imp-credits').textContent = s.creditsEarned ?? 0;
    document.getElementById('imp-spent').textContent = s.creditsSpent ?? 0;
  } catch {}
}

async function loadCommunityPosts() {
  const box = document.getElementById('community-feed-list');
  const me = AuthStorage.getUser();
  try {
    const posts = await apiFetch('/community/posts');
    if (!posts.length) {
      box.innerHTML = '<div class="kl-empty-state">No community updates shared yet. Share your first positive exchange story!</div>';
      return;
    }
    box.innerHTML = posts.map(p => {
      const canDelete = me && (me.id === p.authorId || me.role === 'ADMIN');
      return `
        <div class="border rounded-3 p-3 mb-3 bg-cream-soft">
          <div class="d-flex justify-content-between align-items-start gap-2 mb-2">
            <div class="d-flex align-items-center gap-2">
              ${renderAvatar(p.authorName, p.authorAvatarUrl, 36)}
              <div>
                <a href="#" class="fw-bold text-forest text-decoration-none" onclick="event.preventDefault();openUserProfileModal(${p.authorId})">${escapeHtml(p.authorName)}</a>
                <div class="small text-muted">${formatDateTime(p.createdAt)}</div>
              </div>
            </div>
            <span class="badge bg-sage-soft text-forest">${escapeHtml(p.category.replaceAll('_', ' '))}</span>
          </div>
          <h6 class="fw-bold mb-1">${escapeHtml(p.title)}</h6>
          <p class="small text-muted-kl mb-2">${escapeHtml(p.content)}</p>
          <div class="d-flex justify-content-end gap-2">
            ${canDelete ? `<button class="btn btn-sm btn-outline-danger py-0" onclick="deleteCommunityPost(${p.id})">Remove</button>` : ''}
            ${me && me.id !== p.authorId ? `<button class="btn btn-sm btn-link text-danger p-0 text-decoration-none" onclick="openReportModal('COMMUNITY_POST', ${p.id}, ${p.authorId})"><i class="bi bi-flag"></i> Report</button>` : ''}
          </div>
        </div>
      `;
    }).join('');
  } catch (err) {
    box.innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
  }
}

async function deleteCommunityPost(id) {
  try {
    await apiFetch(`/community/posts/${id}`, { method: 'DELETE' });
    showToast('Community update removed.');
    await Promise.all([loadImpactStats(), loadCommunityPosts()]);
  } catch (err) {
    showToast(err.message, 'danger');
  }
}
