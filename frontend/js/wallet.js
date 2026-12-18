document.addEventListener('DOMContentLoaded', async () => {
  if (!requireAuth()) return;
  await initLayout('wallet');

  try {
    const w = await apiFetch('/wallet');
    document.getElementById('w-balance').textContent = w.balance;
    document.getElementById('w-earned').textContent = w.totalEarned;
    document.getElementById('w-spent').textContent = w.totalSpent;

    const tbody = document.getElementById('w-tx-body');
    if (!w.transactions.length) {
      tbody.innerHTML = '<tr><td colspan="5" class="text-center text-muted py-4">No credit transactions recorded yet.</td></tr>';
    } else {
      tbody.innerHTML = w.transactions.map(tx => `
        <tr>
          <td class="small text-muted">${formatDateTime(tx.createdAt)}</td>
          <td><span class="badge bg-light text-dark border">${escapeHtml(tx.transactionType)}</span></td>
          <td class="small">${escapeHtml(tx.description)}</td>
          <td class="text-end fw-bold ${tx.amount >= 0 ? 'text-success' : 'text-danger'}">
            ${tx.amount >= 0 ? '+' : ''}${tx.amount}
          </td>
          <td class="text-end fw-semibold">${tx.balanceAfter}</td>
        </tr>
      `).join('');
    }

    const rulesEl = document.getElementById('w-rules-list');
    rulesEl.innerHTML = w.rules.map(r => `
      <div class="d-flex justify-content-between align-items-center py-2 border-bottom">
        <div>
          <div class="fw-semibold text-forest">${escapeHtml(r.label)}</div>
          <div class="text-muted" style="font-size:0.78rem">${escapeHtml(r.description)}</div>
        </div>
        <span class="badge bg-sage-soft text-forest fs-6">${r.creditAmount}</span>
      </div>
    `).join('');
  } catch (err) {
    showToast(err.message, 'danger');
  }
});
