let skillTab = 'browse';
let cachedSkills = [];

document.addEventListener('DOMContentLoaded', async () => {
  await initLayout('skills');
  await loadSkillCategories();

  const urlParams = new URLSearchParams(window.location.search);
  if (urlParams.get('q')) {
    document.getElementById('skill-filter-kw').value = urlParams.get('q');
  }
  if (typeof initVoiceSearch === 'function') {
    initVoiceSearch({
      inputId: 'skill-filter-kw',
      buttonId: 'skill-voice-btn',
      statusId: 'skill-voice-status'
    });
  }
  await loadSkillTab();

  document.querySelectorAll('#skillTabs .nav-link').forEach(btn => {
    btn.addEventListener('click', () => {
      if (btn.dataset.tab !== 'browse' && !requireAuth()) return;
      document.querySelectorAll('#skillTabs .nav-link').forEach(b => b.classList.remove('active'));
      btn.classList.add('active');
      skillTab = btn.dataset.tab;
      document.getElementById('skill-filter-bar').classList.toggle('d-none', skillTab !== 'browse');
      loadSkillTab();
    });
  });

  document.getElementById('btn-search-skills').addEventListener('click', loadSkillTab);
  document.getElementById('skill-filter-kw').addEventListener('keydown', e => {
    if (e.key === 'Enter') loadSkillTab();
  });
  document.getElementById('skill-filter-mode').addEventListener('change', loadSkillTab);

  document.getElementById('btn-open-new-skill').addEventListener('click', () => {
    if (!requireAuth()) return;
    resetSkillModal();
    new bootstrap.Modal(document.getElementById('newSkillModal')).show();
  });

  const videoInput = document.getElementById('skill-video-file');
  const clearVideoBtn = document.getElementById('btn-clear-video-file');
  videoInput.addEventListener('change', () => {
    const file = videoInput.files[0];
    if (!file) return;
    const allowedMimes = ['video/mp4', 'video/webm', 'video/quicktime'];
    const extOk = /\.(mp4|webm|mov)$/i.test(file.name);
    if (!allowedMimes.includes((file.type || '').toLowerCase()) && !extOk) {
      showToast('Unsupported video format. Please choose an MP4, WebM, or MOV file.', 'danger');
      videoInput.value = '';
      return;
    }
    if (file.size > 25 * 1024 * 1024) {
      showToast('Video exceeds the 25 MB limit. Please upload a shorter clip.', 'danger');
      videoInput.value = '';
      return;
    }
    const previewWrap = document.getElementById('skill-video-preview-wrap');
    const previewEl = document.getElementById('skill-video-preview');
    previewEl.src = URL.createObjectURL(file);
    previewWrap.classList.remove('d-none');
    clearVideoBtn.classList.remove('d-none');
  });

  clearVideoBtn.addEventListener('click', () => {
    videoInput.value = '';
    const previewEl = document.getElementById('skill-video-preview');
    previewEl.pause();
    previewEl.removeAttribute('src');
    document.getElementById('skill-video-preview-wrap').classList.add('d-none');
    clearVideoBtn.classList.add('d-none');
  });

  document.getElementById('skill-thumb-file').addEventListener('change', (e) => {
    const file = e.target.files[0];
    if (!file) return;
    const err = validateImageFile(file, 5);
    if (err) {
      showToast(err, 'danger');
      e.target.value = '';
    }
  });

  // Pause video player cleanly when detail modal closes
  document.getElementById('skillDetailModal').addEventListener('hidden.bs.modal', () => {
    const v = document.querySelector('#sd-body video');
    if (v) v.pause();
  });

  document.getElementById('create-skill-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const btn = document.getElementById('skill-submit-btn');
    const editId = document.getElementById('skill-edit-id').value;
    setButtonLoading(btn, true, editId ? 'Saving...' : 'Publishing...');
    try {
      const payload = {
        title: document.getElementById('skill-title').value,
        category: document.getElementById('skill-category').value,
        proficiencyLevel: document.getElementById('skill-level').value,
        teachingMode: document.getElementById('skill-mode').value,
        teachingLanguage: document.getElementById('skill-language').value,
        sessionDuration: document.getElementById('skill-duration').value,
        skillsWantedInReturn: document.getElementById('skill-wanted').value,
        availability: document.getElementById('skill-availability').value,
        description: document.getElementById('skill-desc').value,
        videoTitle: document.getElementById('skill-video-title').value,
        videoVisible: document.getElementById('skill-video-visible').checked
      };

      const videoFile = document.getElementById('skill-video-file').files[0];
      const thumbFile = document.getElementById('skill-thumb-file').files[0];
      const url = editId ? `/skills/${editId}` : '/skills';
      const method = editId ? 'PUT' : 'POST';

      if (videoFile || thumbFile) {
        const fd = new FormData();
        fd.append('data', new Blob([JSON.stringify(payload)], { type: 'application/json' }));
        if (videoFile) fd.append('video', videoFile);
        if (thumbFile) fd.append('thumbnail', thumbFile);
        await apiFetch(url, { method, body: fd });
      } else {
        await apiFetch(url, { method, body: JSON.stringify(payload) });
      }

      bootstrap.Modal.getInstance(document.getElementById('newSkillModal')).hide();
      resetSkillModal();
      showToast(editId ? 'Skill listing updated!' : 'Skill listing published!');
      await loadSkillTab();
    } catch (err) {
      showToast(err.message, 'danger');
    } finally {
      setButtonLoading(btn, false);
    }
  });

  document.getElementById('request-skill-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const btn = e.target.querySelector('button[type="submit"]');
    const id = document.getElementById('req-skill-id').value;
    setButtonLoading(btn, true, 'Sending...');
    try {
      await apiFetch(`/skills/${id}/request`, {
        method: 'POST',
        body: JSON.stringify({
          preferredMode: document.getElementById('req-skill-mode').value,
          scheduledDate: document.getElementById('req-skill-date').value,
          offeredSkillNote: document.getElementById('req-skill-offer').value,
          message: document.getElementById('req-skill-msg').value
        })
      });
      bootstrap.Modal.getInstance(document.getElementById('requestSkillModal')).hide();
      e.target.reset();
      showToast('Skill session requested! KindCredits updated.');
      await initLayout('skills');
      await loadSkillTab();
    } catch (err) {
      showToast(err.message, 'danger');
    } finally {
      setButtonLoading(btn, false);
    }
  });
});

function resetSkillModal() {
  document.getElementById('create-skill-form').reset();
  document.getElementById('skill-edit-id').value = '';
  document.getElementById('skill-modal-title').innerHTML = '<i class="bi bi-mortarboard text-teal me-2"></i>Offer a Skill to Teach';
  document.getElementById('skill-submit-btn').textContent = 'Publish Skill';
  document.getElementById('skill-video-visible').checked = true;
  document.getElementById('skill-video-preview-wrap').classList.add('d-none');
  document.getElementById('btn-clear-video-file').classList.add('d-none');
}

function modeBadge(mode) {
  if (mode === 'ONLINE') return '<span class="badge bg-info-subtle text-info-emphasis border border-info-subtle"><i class="bi bi-camera-video me-1"></i>Online</span>';
  if (mode === 'OFFLINE') return '<span class="badge bg-warning-subtle text-warning-emphasis border border-warning-subtle"><i class="bi bi-geo-alt me-1"></i>Offline</span>';
  return '<span class="badge bg-sage-soft text-forest"><i class="bi bi-globe me-1"></i>Online &amp; Offline</span>';
}

async function loadSkillCategories() {
  try {
    const cats = await apiFetch('/categories?moduleType=SKILL');
    const filterSel = document.getElementById('skill-filter-cat');
    const formSel = document.getElementById('skill-category');
    cats.forEach(c => {
      filterSel.insertAdjacentHTML('beforeend', `<option value="${escapeHtml(c.name)}">${escapeHtml(c.name)}</option>`);
      formSel.insertAdjacentHTML('beforeend', `<option value="${escapeHtml(c.name)}">${escapeHtml(c.name)}</option>`);
    });
  } catch {}
}

async function loadSkillTab() {
  const area = document.getElementById('skill-content-area');
  const me = AuthStorage.getUser();
  area.innerHTML = '<div class="col-12 text-center py-4 text-muted">Loading...</div>';

  try {
    if (skillTab === 'browse') {
      const q = new URLSearchParams({
        keyword: document.getElementById('skill-filter-kw').value.trim(),
        category: document.getElementById('skill-filter-cat').value,
        teachingMode: document.getElementById('skill-filter-mode').value
      });
      const list = await apiFetch(`/skills?${q.toString()}`);
      cachedSkills = list;
      renderSkillCards(list, area, me, false);
    } else if (skillTab === 'myskills') {
      const list = await apiFetch('/skills/mine');
      cachedSkills = list;
      renderSkillCards(list, area, me, true);
    } else if (skillTab === 'teaching') {
      const list = await apiFetch('/skills/exchanges/teaching');
      renderExchangeCards(list, area, 'TEACHER');
    } else if (skillTab === 'learning') {
      const list = await apiFetch('/skills/exchanges/learning');
      renderExchangeCards(list, area, 'LEARNER');
    }
  } catch (err) {
    area.innerHTML = `<div class="col-12"><div class="alert alert-danger">${escapeHtml(err.message)}</div></div>`;
  }
}

function renderSkillCards(list, area, me, isMine) {
  if (!list.length) {
    area.innerHTML = '<div class="col-12"><div class="kl-empty-state">No skills found matching your filters.</div></div>';
    return;
  }

  area.innerHTML = list.map(s => {
    const ownSkill = me && me.id === s.teacherId;
    const hasVideo = !!s.videoUrl;
    const videoBanner = hasVideo ? `
      <div class="kl-video-banner mb-3" onclick="openSkillDetail(${s.id})">
        ${s.videoThumbnailUrl
          ? `<img src="${escapeHtml(resolveMediaUrl(s.videoThumbnailUrl))}" alt="${escapeHtml(s.videoTitle || s.title)}">`
          : `<div class="text-white-50 text-center px-3"><i class="bi bi-play-circle fs-1 d-block mb-1"></i><span class="small">${escapeHtml(s.videoTitle || 'Watch Demonstration')}</span></div>`}
        <span class="kl-video-play-pill"><i class="bi bi-play-fill me-1"></i>Watch Demo</span>
      </div>
    ` : '';

    return `
      <div class="col-md-6 col-lg-4">
        <div class="kl-card kl-card-hover p-4 h-100 d-flex flex-column">
          ${videoBanner}
          <div class="d-flex justify-content-between align-items-center flex-wrap gap-1 mb-2">
            <span class="badge bg-teal-soft text-teal">${escapeHtml(s.category)}</span>
            <div class="d-flex gap-1">
              ${modeBadge(s.teachingMode)}
              <span class="badge bg-light text-dark border">${escapeHtml(s.proficiencyLevel)}</span>
            </div>
          </div>
          <h5 class="fw-bold mb-2">${escapeHtml(s.title)}</h5>
          <p class="small text-muted-kl flex-grow-1">${escapeHtml(s.description)}</p>
          <div class="small mb-3">
            <div class="d-flex align-items-center gap-2 mb-2">
              ${renderAvatar(s.teacherName, s.teacherAvatarUrl, 30)}
              <div>
                <a href="#" class="fw-bold text-forest text-decoration-none" onclick="event.preventDefault();openUserProfileModal(${s.teacherId})">${escapeHtml(s.teacherName)}</a>
                <span class="text-muted">(&#9733; ${s.teacherRating.toFixed(1)})</span>
              </div>
            </div>
            <div class="text-muted-kl"><i class="bi bi-translate me-1"></i>Language: ${escapeHtml(s.teachingLanguage || 'English')} &bull; <i class="bi bi-hourglass-split me-1"></i>${escapeHtml(s.sessionDuration || '60 mins')}</div>
            <div class="text-muted-kl"><i class="bi bi-clock me-1"></i>${escapeHtml(s.availability || 'Flexible')}</div>
            ${s.skillsWantedInReturn ? `<div class="text-muted-kl"><i class="bi bi-arrow-left-right me-1"></i>Wants: ${escapeHtml(s.skillsWantedInReturn)}</div>` : ''}
          </div>
          <div class="d-flex flex-wrap gap-2 align-items-center pt-2 border-top">
            <button class="btn btn-sm btn-outline-sage" onclick="openSkillDetail(${s.id})">
              <i class="bi ${hasVideo ? 'bi-play-circle' : 'bi-info-circle'} me-1"></i>${hasVideo ? 'Watch Demo' : 'Details'}
            </button>
            <button class="btn btn-sm btn-light border" onclick="openUserProfileModal(${s.teacherId})">View Profile</button>
            ${!ownSkill ? `
              <button class="btn btn-sm btn-sage" onclick="openRequestSkillModal(${s.id})">Request Session (-10)</button>
              <button class="btn btn-sm btn-outline-teal btn-outline-sage" onclick="openChatWith(${s.teacherId}, 'SKILL', ${s.id})"><i class="bi bi-chat-dots me-1"></i>Message Teacher</button>
            ` : (isMine && s.active ? `
              <button class="btn btn-sm btn-outline-teal" onclick="openEditSkillModal(${s.id})">Edit</button>
              ${hasVideo ? `<button class="btn btn-sm btn-outline-secondary" onclick="toggleSkillVideoVis(${s.id})">${s.videoVisible ? 'Hide Video' : 'Show Video'}</button>` : ''}
              ${hasVideo ? `<button class="btn btn-sm btn-outline-warning" onclick="removeSkillVideo(${s.id})">Remove Video</button>` : ''}
              <button class="btn btn-sm btn-outline-danger" onclick="removeSkill(${s.id})">Remove</button>
            ` : `<span class="small text-muted">Your Skill</span>`)}
            ${me ? `<button class="btn btn-sm btn-light border" onclick="toggleBookmark('SKILL', ${s.id}, this)" title="Save listing"><i class="bi bi-bookmark"></i></button>` : ''}
            ${me && !ownSkill ? `<button class="btn btn-sm btn-link text-danger text-decoration-none ms-auto" onclick="openReportModal('SKILL', ${s.id}, ${s.teacherId})" title="Report"><i class="bi bi-flag"></i></button>` : ''}
          </div>
        </div>
      </div>
    `;
  }).join('');
}

async function openSkillDetail(skillId) {
  const modal = new bootstrap.Modal(document.getElementById('skillDetailModal'));
  const body = document.getElementById('sd-body');
  body.innerHTML = '<div class="text-center py-4 text-muted">Loading skill showcase...</div>';
  modal.show();

  try {
    const s = await apiFetch(`/skills/${skillId}`);
    const me = AuthStorage.getUser();
    const ownSkill = me && me.id === s.teacherId;
    document.getElementById('sd-title').textContent = s.title;

    const reviews = await apiFetch(`/reviews/user/${s.teacherId}`);
    const videoSection = s.videoUrl ? `
      <div class="mb-3">
        <div class="d-flex justify-content-between align-items-center mb-1">
          <span class="fw-bold small text-teal"><i class="bi bi-camera-video me-1"></i>${escapeHtml(s.videoTitle || 'Skill Demonstration Video')}</span>
          ${!s.videoVisible ? '<span class="badge bg-secondary">Hidden from learners</span>' : ''}
        </div>
        <video class="w-100 rounded-3 border bg-dark" style="max-height:320px;" controls ${s.videoThumbnailUrl ? `poster="${escapeHtml(resolveMediaUrl(s.videoThumbnailUrl))}"` : ''}>
          <source src="${escapeHtml(resolveMediaUrl(s.videoUrl))}">
          Your browser does not support HTML5 video playback.
        </video>
      </div>
    ` : '<div class="alert alert-light border small mb-3">No demonstration video uploaded for this skill yet.</div>';

    body.innerHTML = `
      ${videoSection}
      <div class="d-flex flex-wrap justify-content-between align-items-center gap-3 p-3 rounded-3 bg-cream-soft mb-3">
        <div class="d-flex align-items-center gap-3">
          ${renderAvatar(s.teacherName, s.teacherAvatarUrl, 48)}
          <div>
            <a href="#" class="fw-bold text-forest text-decoration-none fs-6" onclick="event.preventDefault();openUserProfileModal(${s.teacherId})">${escapeHtml(s.teacherName)}</a>
            <div class="small text-muted-kl">&#9733; ${s.teacherRating.toFixed(1)} &bull; ${escapeHtml(s.teacherLocation || 'Community Member')}</div>
          </div>
        </div>
        <div class="d-flex flex-wrap gap-2">
          <button class="btn btn-sm btn-outline-sage" onclick="openUserProfileModal(${s.teacherId})">View Teacher Profile</button>
          ${!ownSkill ? `<button class="btn btn-sm btn-outline-sage" onclick="openChatWith(${s.teacherId}, 'SKILL', ${s.id})"><i class="bi bi-chat-dots me-1"></i>Message Teacher</button>` : ''}
          ${!ownSkill ? `<button class="btn btn-sm btn-sage" onclick="bootstrap.Modal.getInstance(document.getElementById('skillDetailModal')).hide();openRequestSkillModal(${s.id})">Request a Session</button>` : ''}
        </div>
      </div>
      <div class="d-flex flex-wrap gap-2 mb-3">
        <span class="badge bg-teal-soft text-teal">${escapeHtml(s.category)}</span>
        ${modeBadge(s.teachingMode)}
        <span class="badge bg-light text-dark border">${escapeHtml(s.proficiencyLevel)}</span>
        <span class="badge bg-light text-dark border"><i class="bi bi-translate me-1"></i>${escapeHtml(s.teachingLanguage || 'English')}</span>
        <span class="badge bg-light text-dark border"><i class="bi bi-hourglass-split me-1"></i>${escapeHtml(s.sessionDuration || '60 mins')}</span>
      </div>
      <p class="small text-muted-kl">${escapeHtml(s.description)}</p>
      <div class="small mb-3">
        <div><strong>Availability:</strong> ${escapeHtml(s.availability || 'Flexible')}</div>
        ${s.skillsWantedInReturn ? `<div><strong>Skills wanted in return:</strong> ${escapeHtml(s.skillsWantedInReturn)}</div>` : ''}
      </div>
      <div class="pt-2 border-top">
        <h6 class="small fw-bold mb-2">Teacher Reviews (${reviews.length})</h6>
        ${reviews.length ? reviews.slice(0, 3).map(r => `
          <div class="small py-1 border-bottom">
            <strong>${escapeHtml(r.reviewerName)}</strong> <span class="text-warning">&#9733; ${r.rating}/5</span> — ${escapeHtml(r.comment || '')}
          </div>
        `).join('') : '<div class="small text-muted">No reviews yet.</div>'}
      </div>
    `;
  } catch (err) {
    body.innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
  }
}

function openEditSkillModal(skillId) {
  const s = cachedSkills.find(x => x.id === skillId);
  if (!s) return;
  resetSkillModal();
  document.getElementById('skill-edit-id').value = s.id;
  document.getElementById('skill-modal-title').innerHTML = '<i class="bi bi-pencil-square text-teal me-2"></i>Edit Skill &amp; Demonstration Video';
  document.getElementById('skill-submit-btn').textContent = 'Save Changes';
  document.getElementById('skill-title').value = s.title || '';
  document.getElementById('skill-category').value = s.category || '';
  document.getElementById('skill-level').value = s.proficiencyLevel || 'INTERMEDIATE';
  document.getElementById('skill-mode').value = s.teachingMode || 'BOTH';
  document.getElementById('skill-language').value = s.teachingLanguage || 'English';
  document.getElementById('skill-duration').value = s.sessionDuration || '60 mins';
  document.getElementById('skill-availability').value = s.availability || '';
  document.getElementById('skill-wanted').value = s.skillsWantedInReturn || '';
  document.getElementById('skill-desc').value = s.description || '';
  document.getElementById('skill-video-title').value = s.videoTitle || '';
  document.getElementById('skill-video-visible').checked = s.videoVisible !== false;
  if (s.videoUrl) {
    document.getElementById('skill-video-preview').src = resolveMediaUrl(s.videoUrl);
    document.getElementById('skill-video-preview-wrap').classList.remove('d-none');
  }
  new bootstrap.Modal(document.getElementById('newSkillModal')).show();
}

function renderExchangeCards(list, area, viewerRole) {
  if (!list.length) {
    area.innerHTML = '<div class="col-12"><div class="kl-empty-state">No skill exchange sessions yet.</div></div>';
    return;
  }

  area.innerHTML = list.map(ex => {
    let actions = '';
    if (viewerRole === 'TEACHER') {
      if (ex.status === 'PENDING') {
        actions += `<button class="btn btn-sm btn-sage" onclick="acceptSkillExchange(${ex.id}, '${escapeHtml(ex.scheduledDate || '')}')">Accept &amp; Schedule</button>`;
        actions += `<button class="btn btn-sm btn-outline-danger" onclick="skillExchangeAction(${ex.id}, 'reject')">Decline</button>`;
      }
      if ((ex.status === 'ACCEPTED' || ex.status === 'SCHEDULED') && !ex.teacherMarkedDone) {
        actions += `<button class="btn btn-sm btn-teal" onclick="skillExchangeAction(${ex.id}, 'mark-done')">Mark Session Taught</button>`;
      }
    } else {
      if (ex.status === 'ACCEPTED' || ex.status === 'SCHEDULED') {
        actions += `<button class="btn btn-sm btn-sage" onclick="skillExchangeAction(${ex.id}, 'confirm')">Confirm Session Completed</button>`;
      }
    }
    if (ex.status === 'ACCEPTED' || ex.status === 'SCHEDULED' || ex.status === 'COMPLETED') {
      const partnerId = viewerRole === 'TEACHER' ? ex.learnerId : ex.teacherId;
      const partnerName = viewerRole === 'TEACHER' ? ex.learnerName : ex.teacherName;
      const partnerAvatar = viewerRole === 'TEACHER' ? ex.learnerAvatarUrl : ex.teacherAvatarUrl;
      actions += `<button class="btn btn-sm btn-outline-sage" onclick="openChatWith(${partnerId}, 'SKILL', ${ex.skillId})"><i class="bi bi-chat-dots me-1"></i>Chat with Participant</button>`;
      actions += `<button class="btn btn-sm btn-outline-teal" onclick="startAudioCall('SKILL', ${ex.id}, '${escapeHtml(partnerName)}', '${escapeHtml(partnerAvatar || '')}')"><i class="bi bi-telephone me-1"></i>Audio Call</button>`;
      actions += `<a class="btn btn-sm btn-outline-danger" href="./complaints.html?type=SKILL&id=${ex.id}"><i class="bi bi-exclamation-triangle me-1"></i>Report Issue</a>`;
    }
    if (ex.status === 'COMPLETED') {
      const partnerName = viewerRole === 'TEACHER' ? ex.learnerName : ex.teacherName;
      actions += `<button class="btn btn-sm btn-outline-sage" onclick="openReviewModal('SKILL', ${ex.id}, '${escapeHtml(partnerName)}')"><i class="bi bi-star me-1"></i>Leave Review</button>`;
    }

    return `
      <div class="col-md-6">
        <div class="kl-card p-4 h-100">
          <div class="d-flex justify-content-between align-items-start mb-2">
            <div>
              <span class="badge bg-teal-soft text-teal mb-1">${escapeHtml(ex.skillCategory)}</span>
              ${modeBadge(ex.preferredMode || 'ONLINE')}
              <h5 class="fw-bold mb-0 mt-1">${escapeHtml(ex.skillTitle)}</h5>
            </div>
            <span class="badge-status status-${ex.status}">${ex.status}</span>
          </div>
          <div class="small text-muted-kl my-2">
            <div class="d-flex align-items-center gap-2 mb-1">
              ${renderAvatar(ex.teacherName, ex.teacherAvatarUrl, 24)}
              <span><strong>Teacher:</strong> ${escapeHtml(ex.teacherName)}</span>
              <span>&bull;</span>
              ${renderAvatar(ex.learnerName, ex.learnerAvatarUrl, 24)}
              <span><strong>Learner:</strong> ${escapeHtml(ex.learnerName)}</span>
            </div>
            ${ex.scheduledDate ? `<div><i class="bi bi-calendar-event me-1"></i><strong>Scheduled:</strong> ${escapeHtml(ex.scheduledDate)}</div>` : ''}
            ${ex.offeredSkillNote ? `<div><i class="bi bi-arrow-left-right me-1"></i>Offered in return: ${escapeHtml(ex.offeredSkillNote)}</div>` : ''}
            <div class="mt-1">${escapeHtml(ex.message)}</div>
          </div>
          <div class="d-flex flex-wrap gap-2 pt-2 border-top">
            ${actions || `<span class="small text-muted">Status: ${ex.status}</span>`}
          </div>
        </div>
      </div>
    `;
  }).join('');
}

function openRequestSkillModal(skillId) {
  if (!requireAuth()) return;
  const skill = cachedSkills.find(x => x.id === skillId);
  document.getElementById('req-skill-id').value = skillId;
  const modeSel = document.getElementById('req-skill-mode');
  const hint = document.getElementById('req-mode-hint');
  const onlineOpt = modeSel.querySelector('option[value="ONLINE"]');
  const offlineOpt = modeSel.querySelector('option[value="OFFLINE"]');

  onlineOpt.disabled = false;
  offlineOpt.disabled = false;
  if (skill && skill.teachingMode === 'ONLINE') {
    offlineOpt.disabled = true;
    modeSel.value = 'ONLINE';
    hint.textContent = 'This teacher offers Online sessions only.';
  } else if (skill && skill.teachingMode === 'OFFLINE') {
    onlineOpt.disabled = true;
    modeSel.value = 'OFFLINE';
    hint.textContent = 'This teacher offers Offline (in-person) sessions only.';
  } else {
    modeSel.value = 'ONLINE';
    hint.textContent = 'Teacher supports both Online and Offline modes.';
  }
  new bootstrap.Modal(document.getElementById('requestSkillModal')).show();
}

async function toggleSkillVideoVis(id) {
  try {
    await apiFetch(`/skills/${id}/video-visibility`, { method: 'PATCH' });
    showToast('Video visibility updated.');
    loadSkillTab();
  } catch (err) {
    showToast(err.message, 'danger');
  }
}

async function removeSkillVideo(id) {
  try {
    await apiFetch(`/skills/${id}/video`, { method: 'DELETE' });
    showToast('Demonstration video removed.');
    loadSkillTab();
  } catch (err) {
    showToast(err.message, 'danger');
  }
}

async function removeSkill(id) {
  try {
    await apiFetch(`/skills/${id}`, { method: 'DELETE' });
    showToast('Skill listing removed.');
    loadSkillTab();
  } catch (err) {
    showToast(err.message, 'danger');
  }
}

async function acceptSkillExchange(exchangeId, currentDate) {
  const scheduledDate = prompt('Confirm or update session date/time:', currentDate || 'This Saturday 11:00 AM');
  if (scheduledDate === null) return;
  try {
    await apiFetch(`/skills/exchanges/${exchangeId}/accept`, {
      method: 'POST',
      body: JSON.stringify({ scheduledDate })
    });
    showToast('Skill session scheduled!');
    loadSkillTab();
  } catch (err) {
    showToast(err.message, 'danger');
  }
}

async function skillExchangeAction(exchangeId, action) {
  try {
    await apiFetch(`/skills/exchanges/${exchangeId}/${action}`, { method: 'POST' });
    showToast('Skill exchange updated!');
    await initLayout('skills');
    await loadSkillTab();
  } catch (err) {
    showToast(err.message, 'danger');
  }
}
