let pendingAvatarFile = null;
let currentProfile = null;

document.addEventListener('DOMContentLoaded', async () => {
  if (!requireAuth()) return;
  await initLayout('profile');
  await loadProfileData();

  const fileInput = document.getElementById('avatar-file');
  fileInput.addEventListener('change', (e) => {
    const file = e.target.files[0];
    if (!file) return;
    const err = validateImageFile(file, 5);
    if (err) {
      showToast(err, 'danger');
      fileInput.value = '';
      return;
    }
    pendingAvatarFile = file;
    const previewUrl = URL.createObjectURL(file);
    document.getElementById('prof-avatar-box').innerHTML =
      `<img src="${previewUrl}" class="kl-avatar kl-avatar-lg border border-2 border-success" alt="Avatar Preview">`;
    document.getElementById('avatar-preview-actions').classList.remove('d-none');
  });

  document.getElementById('btn-cancel-avatar').addEventListener('click', () => {
    pendingAvatarFile = null;
    fileInput.value = '';
    document.getElementById('avatar-preview-actions').classList.add('d-none');
    if (currentProfile) renderProfileAvatar(currentProfile);
  });

  document.getElementById('btn-save-avatar').addEventListener('click', async () => {
    if (!pendingAvatarFile) return;
    const btn = document.getElementById('btn-save-avatar');
    setButtonLoading(btn, true, 'Uploading...');
    const fd = new FormData();
    fd.append('file', pendingAvatarFile);
    try {
      await apiFetch('/users/profile/avatar', { method: 'POST', body: fd });
      pendingAvatarFile = null;
      fileInput.value = '';
      document.getElementById('avatar-preview-actions').classList.add('d-none');
      showToast('Profile photograph updated!');
      await initLayout('profile');
      await loadProfileData();
    } catch (err) {
      showToast(err.message, 'danger');
    } finally {
      setButtonLoading(btn, false);
    }
  });

  document.getElementById('btn-remove-avatar').addEventListener('click', async () => {
    const btn = document.getElementById('btn-remove-avatar');
    setButtonLoading(btn, true, 'Removing...');
    try {
      await apiFetch('/users/profile/avatar', { method: 'DELETE' });
      showToast('Profile picture removed.');
      await initLayout('profile');
      await loadProfileData();
    } catch (err) {
      showToast(err.message, 'danger');
    } finally {
      setButtonLoading(btn, false);
    }
  });

  document.getElementById('profile-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const btn = e.target.querySelector('button[type="submit"]');
    setButtonLoading(btn, true, 'Saving...');
    try {
      await apiFetch('/users/profile', {
        method: 'PUT',
        body: JSON.stringify({
          fullName: document.getElementById('p-fullname').value,
          username: document.getElementById('p-username').value,
          location: document.getElementById('p-location').value,
          phone: document.getElementById('p-phone').value,
          languages: document.getElementById('p-languages').value,
          availability: document.getElementById('p-availability').value,
          skillsCanTeach: document.getElementById('p-skills-teach').value,
          skillsWanted: document.getElementById('p-skills-wanted').value,
          experience: document.getElementById('p-experience').value,
          portfolioSummary: document.getElementById('p-portfolio').value,
          bio: document.getElementById('p-bio').value,
          volunteerEnabled: document.getElementById('p-volunteer').checked
        })
      });
      showToast('Profile saved successfully!');
      await initLayout('profile');
      await loadProfileData();
    } catch (err) {
      showToast(err.message, 'danger');
    } finally {
      setButtonLoading(btn, false);
    }
  });

  document.getElementById('cert-file').addEventListener('change', async (e) => {
    const file = e.target.files[0];
    if (!file) return;
    const allowed = ['image/png', 'image/jpeg', 'image/jpg', 'image/webp', 'application/pdf'];
    if (!allowed.includes((file.type || '').toLowerCase())) {
      showToast('Only PNG, JPG, WEBP, or PDF files are allowed.', 'danger');
      e.target.value = '';
      return;
    }
    if (file.size > 5 * 1024 * 1024) {
      showToast('Certificate file must be 5 MB or smaller.', 'danger');
      e.target.value = '';
      return;
    }
    const fd = new FormData();
    fd.append('file', file);
    try {
      await apiFetch('/users/profile/certificate', { method: 'POST', body: fd });
      showToast('Certificate uploaded!');
      e.target.value = '';
      await loadProfileData();
    } catch (err) {
      showToast(err.message, 'danger');
    }
  });

  document.getElementById('btn-remove-cert').addEventListener('click', async () => {
    try {
      await apiFetch('/users/profile/certificate', { method: 'DELETE' });
      showToast('Certificate removed.');
      await loadProfileData();
    } catch (err) {
      showToast(err.message, 'danger');
    }
  });

  document.getElementById('password-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const btn = e.target.querySelector('button[type="submit"]');
    setButtonLoading(btn, true, 'Updating...');
    try {
      await apiFetch('/auth/change-password', {
        method: 'POST',
        body: JSON.stringify({
          currentPassword: document.getElementById('pwd-current').value,
          newPassword: document.getElementById('pwd-new').value
        })
      });
      e.target.reset();
      showToast('Password updated!');
    } catch (err) {
      showToast(err.message, 'danger');
    } finally {
      setButtonLoading(btn, false);
    }
  });
});

function renderProfileAvatar(p) {
  const avatarBox = document.getElementById('prof-avatar-box');
  avatarBox.innerHTML = renderAvatar(p.fullName, p.avatarUrl, 96);
  const removeBtn = document.getElementById('btn-remove-avatar');
  if (removeBtn) {
    removeBtn.classList.toggle('d-none', !p.avatarUrl);
  }
}

async function loadProfileData() {
  try {
    const p = await apiFetch('/users/profile');
    currentProfile = p;
    document.getElementById('prof-name').textContent = p.fullName;
    document.getElementById('prof-username').textContent = p.username ? `@${p.username}` : '';
    document.getElementById('prof-role-loc').textContent = `${p.role} • ${p.location || 'KindLink Community'}`;
    document.getElementById('prof-credits').textContent = p.creditBalance ?? 0;
    document.getElementById('prof-rating').textContent = p.averageRating.toFixed(1);
    document.getElementById('prof-rev-count').textContent = p.totalReviews;
    document.getElementById('prof-contrib').textContent = p.completedContributions;

    renderProfileAvatar(p);

    document.getElementById('p-fullname').value = p.fullName || '';
    document.getElementById('p-username').value = p.username || '';
    document.getElementById('p-email').value = p.email || '';
    document.getElementById('p-location').value = p.location || '';
    document.getElementById('p-phone').value = p.phone || '';
    document.getElementById('p-languages').value = p.languages || '';
    document.getElementById('p-availability').value = p.availability || '';
    document.getElementById('p-skills-teach').value = p.skillsCanTeach || '';
    document.getElementById('p-skills-wanted').value = p.skillsWanted || '';
    document.getElementById('p-experience').value = p.experience || '';
    document.getElementById('p-portfolio').value = p.portfolioSummary || '';
    document.getElementById('p-bio').value = p.bio || '';
    document.getElementById('p-volunteer').checked = !!p.volunteerEnabled;

    const certBox = document.getElementById('cert-status-box');
    const certRemoveBtn = document.getElementById('btn-remove-cert');
    if (p.certificateUrl) {
      certBox.innerHTML = `<a href="${escapeHtml(resolveMediaUrl(p.certificateUrl))}" target="_blank" class="btn btn-sm btn-light border"><i class="bi bi-file-earmark-check text-success me-1"></i>View Uploaded Certificate</a>`;
      certRemoveBtn.classList.remove('d-none');
    } else {
      certBox.textContent = 'No certificate uploaded yet.';
      certRemoveBtn.classList.add('d-none');
    }

    const reviews = await apiFetch(`/reviews/user/${p.userId}`);
    const revBox = document.getElementById('prof-reviews');
    revBox.innerHTML = reviews.length ? reviews.map(r => `
      <div class="py-2 border-bottom small">
        <div class="d-flex justify-content-between">
          <strong>${escapeHtml(r.reviewerName)}</strong>
          <span class="text-warning fw-bold">&#9733; ${r.rating}/5</span>
        </div>
        <div class="text-muted-kl">${escapeHtml(r.comment)}</div>
      </div>
    `).join('') : '<div class="text-muted small">No reviews received yet.</div>';
  } catch (err) {
    showToast(err.message, 'danger');
  }
}
