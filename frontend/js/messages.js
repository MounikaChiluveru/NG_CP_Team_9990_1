let activePartnerId = null;
let activePartnerMeta = null;
let chatContextType = null;
let chatContextId = null;
let chatPollTimer = null;

document.addEventListener('DOMContentLoaded', async () => {
  if (!requireAuth()) return;
  await initLayout('messages');

  const params = new URLSearchParams(window.location.search);
  const targetUser = params.get('userId');
  chatContextType = params.get('context');
  chatContextId = params.get('contextId');

  await loadConversations();
  if (targetUser) {
    await selectPartner(Number(targetUser));
  }

  document.getElementById('btn-refresh-chats').addEventListener('click', () => {
    loadConversations();
    if (activePartnerId) loadMessages(activePartnerId, true);
  });

  const imgInput = document.getElementById('chat-image-input');
  imgInput.addEventListener('change', () => {
    const file = imgInput.files[0];
    const preview = document.getElementById('chat-attach-preview');
    if (!file) {
      preview.classList.add('d-none');
      return;
    }
    const err = validateImageFile(file, 5);
    if (err) {
      showToast(err, 'danger');
      imgInput.value = '';
      preview.classList.add('d-none');
      return;
    }
    preview.innerHTML = `<i class="bi bi-paperclip me-1"></i>Attached: ${escapeHtml(file.name)} <button type="button" class="btn btn-sm btn-link text-danger p-0 ms-2" onclick="clearChatAttachment()">Remove</button>`;
    preview.classList.remove('d-none');
  });

  document.getElementById('chat-send-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    if (!activePartnerId) return;
    const textInput = document.getElementById('chat-msg-input');
    const content = textInput.value.trim();
    const file = imgInput.files[0];
    if (!content && !file) {
      showToast('Please enter a message or attach an image.', 'warning');
      return;
    }

    const btn = document.getElementById('chat-send-btn');
    setButtonLoading(btn, true, 'Sending...');
    try {
      const payload = {
        content,
        contextType: chatContextType,
        contextId: chatContextId ? Number(chatContextId) : null
      };
      if (file) {
        const fd = new FormData();
        fd.append('data', new Blob([JSON.stringify(payload)], { type: 'application/json' }));
        fd.append('image', file);
        await apiFetch(`/chat/messages/${activePartnerId}`, { method: 'POST', body: fd });
      } else {
        await apiFetch(`/chat/messages/${activePartnerId}`, { method: 'POST', body: JSON.stringify(payload) });
      }
      textInput.value = '';
      clearChatAttachment();
      await loadMessages(activePartnerId, true);
      await loadConversations();
    } catch (err) {
      showToast(err.message, 'danger');
    } finally {
      setButtonLoading(btn, false);
    }
  });

  document.getElementById('chat-report-btn').addEventListener('click', () => {
    if (!activePartnerId) return;
    openReportModal('USER', activePartnerId, activePartnerId);
  });

  document.getElementById('chat-block-btn').addEventListener('click', async () => {
    if (!activePartnerId || !activePartnerMeta) return;
    try {
      if (activePartnerMeta.blockedByMe) {
        await apiFetch(`/chat/block/${activePartnerId}`, { method: 'DELETE' });
        showToast('User unblocked.');
      } else {
        await apiFetch(`/chat/block/${activePartnerId}`, { method: 'POST' });
        showToast('User blocked.');
      }
      await selectPartner(activePartnerId);
      await loadConversations();
    } catch (err) {
      showToast(err.message, 'danger');
    }
  });

  chatPollTimer = setInterval(() => {
    if (activePartnerId) loadMessages(activePartnerId, false);
    loadConversations();
    loadHeaderChatUnread();
  }, 5000);
});

function clearChatAttachment() {
  document.getElementById('chat-image-input').value = '';
  const preview = document.getElementById('chat-attach-preview');
  preview.innerHTML = '';
  preview.classList.add('d-none');
}

async function loadConversations() {
  const listEl = document.getElementById('chat-conv-list');
  try {
    const convs = await apiFetch('/chat/conversations');
    if (!convs.length) {
      listEl.innerHTML = `
        <div class="p-4 text-center text-muted small">
          <div class="mb-2">No conversations yet.</div>
          <div>Use <strong>Message Teacher</strong> or <strong>Chat with Participant</strong> on any Help, Skill, or Resource listing to start talking!</div>
        </div>
      `;
      return;
    }

    listEl.innerHTML = convs.map(c => `
      <button type="button" class="list-group-item list-group-item-action kl-conv-item ${activePartnerId === c.partnerId ? 'active' : ''}" onclick="selectPartner(${c.partnerId})">
        <div class="d-flex align-items-center gap-2">
          ${renderAvatar(c.partnerName, c.partnerAvatarUrl, 38)}
          <div class="flex-grow-1 min-w-0 text-start">
            <div class="d-flex justify-content-between align-items-center">
              <strong class="text-forest text-truncate">${escapeHtml(c.partnerName)}</strong>
              ${c.unreadCount > 0 ? `<span class="badge rounded-pill bg-danger">${c.unreadCount}</span>` : ''}
            </div>
            <div class="small text-muted text-truncate">${escapeHtml(c.lastMessage || '')}</div>
          </div>
        </div>
      </button>
    `).join('');
  } catch (err) {
    listEl.innerHTML = `<div class="p-3 text-danger small">${escapeHtml(err.message)}</div>`;
  }
}

async function selectPartner(partnerId) {
  activePartnerId = partnerId;
  try {
    const partner = await apiFetch(`/chat/partner/${partnerId}`);
    activePartnerMeta = partner;

    const header = document.getElementById('chat-header');
    header.classList.remove('d-none');
    header.classList.add('d-flex');

    document.getElementById('chat-partner-avatar').innerHTML = renderAvatar(partner.partnerName, partner.partnerAvatarUrl, 40);
    const nameEl = document.getElementById('chat-partner-name');
    nameEl.textContent = partner.partnerName;
    nameEl.onclick = (e) => { e.preventDefault(); openUserProfileModal(partner.partnerId); };
    document.getElementById('chat-partner-role').textContent = partner.partnerRole;

    const blockBtn = document.getElementById('chat-block-btn');
    blockBtn.innerHTML = partner.blockedByMe
      ? '<i class="bi bi-check-circle"></i> Unblock'
      : '<i class="bi bi-slash-circle"></i> Block';

    const banner = document.getElementById('chat-blocked-banner');
    const form = document.getElementById('chat-send-form');
    if (partner.blockedByMe) {
      banner.textContent = 'You have blocked this user. Unblock them to send messages.';
      banner.classList.remove('d-none');
      form.classList.add('d-none');
    } else if (partner.blockedMe) {
      banner.textContent = 'You cannot send messages to this user.';
      banner.classList.remove('d-none');
      form.classList.add('d-none');
    } else {
      banner.classList.add('d-none');
      form.classList.remove('d-none');
    }

    await loadMessages(partnerId, true);
    await loadConversations();
    await loadHeaderChatUnread();
  } catch (err) {
    showToast(err.message, 'danger');
  }
}

async function loadMessages(partnerId, scrollBottom) {
  const box = document.getElementById('chat-messages-box');
  const me = AuthStorage.getUser();
  try {
    const msgs = await apiFetch(`/chat/messages/${partnerId}`);
    if (!msgs.length) {
      box.innerHTML = '<div class="m-auto text-center text-muted small p-4">No messages yet. Say hello and coordinate your exchange!</div>';
      return;
    }

    box.innerHTML = msgs.map(m => {
      const mine = me && m.senderId === me.id;
      return `
        <div class="d-flex align-items-end gap-2 ${mine ? 'justify-content-end' : 'justify-content-start'}">
          ${!mine ? renderAvatar(m.senderName, m.senderAvatarUrl, 28) : ''}
          <div class="kl-msg-bubble ${mine ? 'kl-msg-mine' : 'kl-msg-theirs'} shadow-sm">
            ${m.content ? `<div class="small">${escapeHtml(m.content)}</div>` : ''}
            ${m.attachmentUrl ? `<a href="${escapeHtml(resolveMediaUrl(m.attachmentUrl))}" target="_blank" class="d-block mt-1"><img src="${escapeHtml(resolveMediaUrl(m.attachmentUrl))}" class="rounded-2 img-fluid" style="max-height:200px;" alt="Attachment"></a>` : ''}
            <div class="mt-1 ${mine ? 'text-white-50' : 'text-muted'}" style="font-size:0.68rem;">${formatDateTime(m.createdAt)}</div>
          </div>
          ${mine ? renderAvatar(m.senderName, m.senderAvatarUrl, 28) : ''}
        </div>
      `;
    }).join('');

    if (scrollBottom) {
      box.scrollTop = box.scrollHeight;
    }
  } catch (err) {
    box.innerHTML = `<div class="alert alert-danger m-3">${escapeHtml(err.message)}</div>`;
  }
}
