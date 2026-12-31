const API_BASE = window.PROJETO_EV_API_BASE || '/api/v1';

const state = {
  accessToken: sessionStorage.getItem('pev_access_token') || '',
  refreshToken: sessionStorage.getItem('pev_refresh_token') || '',
  activeTxPk: null
};

if ('serviceWorker' in navigator) {
  window.addEventListener('load', () => navigator.serviceWorker.register('./sw.js').catch(() => {}));
}

function showBanner(message, isError = false) {
  const el = document.getElementById('status-banner');
  el.textContent = message;
  el.classList.toggle('error', isError);
  el.classList.remove('hidden');
}

async function apiFetch(path, options = {}) {
  const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
  if (state.accessToken) {
    headers.Authorization = `Bearer ${state.accessToken}`;
  }
  const res = await fetch(`${API_BASE}${path}`, { ...options, headers });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || err.detail || `Erro HTTP ${res.status}`);
  }
  return res.json();
}

function renderAuthState() {
  const loggedIn = Boolean(state.accessToken);
  document.getElementById('auth-section').classList.toggle('hidden', loggedIn);
  document.getElementById('app-section').classList.toggle('hidden', !loggedIn);
  document.getElementById('btn-logout').classList.toggle('hidden', !loggedIn);
  if (loggedIn) {
    loadWallet();
    loadCurrentSession();
  }
}

async function loadWallet() {
  try {
    const data = await apiFetch('/me/wallet');
    document.getElementById('wallet-balance').textContent = `R$ ${data.balance.amount}`;
    const list = document.getElementById('wallet-entries');
    list.innerHTML = '';
    (data.entries || []).forEach((e) => {
      const li = document.createElement('li');
      li.textContent = `${e.entryType} · R$ ${e.amount} — ${e.description}`;
      list.appendChild(li);
    });
  } catch (err) {
    showBanner(err.message, true);
  }
}

async function loadCurrentSession() {
  try {
    const data = await apiFetch('/me/sessions/current');
    const box = document.getElementById('live-session');
    if (data.active && data.session) {
      state.activeTxPk = data.session.transactionPk;
      document.getElementById('live-session-details').textContent =
        `Transação #${data.session.transactionPk} · Estação ${data.session.chargeBoxId} (Conector ${data.session.connectorId})`;
      box.classList.remove('hidden');
    } else {
      state.activeTxPk = null;
      box.classList.add('hidden');
    }
  } catch {
    // Ignore transient polling errors
  }
}

document.getElementById('login-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  try {
    const email = document.getElementById('login-email').value;
    const password = document.getElementById('login-password').value;
    const res = await apiFetch('/auth/login', { method: 'POST', body: JSON.stringify({ email, password }) });
    state.accessToken = res.accessToken;
    state.refreshToken = res.refreshToken;
    sessionStorage.setItem('pev_access_token', res.accessToken);
    sessionStorage.setItem('pev_refresh_token', res.refreshToken);
    showBanner('Login realizado com sucesso!');
    renderAuthState();
  } catch (err) {
    showBanner(err.message, true);
  }
});

document.getElementById('register-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  try {
    const email = document.getElementById('reg-email').value;
    const password = document.getElementById('reg-password').value;
    const res = await apiFetch('/auth/register', { method: 'POST', body: JSON.stringify({ email, password }) });
    showBanner(res.message || 'Cadastro criado! Verifique seu e-mail.');
  } catch (err) {
    showBanner(err.message, true);
  }
});

document.getElementById('btn-logout').addEventListener('click', async () => {
  if (state.refreshToken) {
    await apiFetch('/auth/logout', { method: 'POST', body: JSON.stringify({ refreshToken: state.refreshToken }) }).catch(() => {});
  }
  state.accessToken = '';
  state.refreshToken = '';
  sessionStorage.clear();
  showBanner('Sessão encerrada.');
  renderAuthState();
});

document.getElementById('start-charge-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  try {
    const chargeBoxId = document.getElementById('chargebox-id').value.trim();
    const connectorId = Number(document.getElementById('connector-id').value);
    const res = await apiFetch('/me/sessions/start', { method: 'POST', body: JSON.stringify({ chargeBoxId, connectorId }) });
    showBanner(`Comando enviado à estação ${res.chargeBoxId} (status: ${res.status}).`);
    loadCurrentSession();
  } catch (err) {
    showBanner(err.message, true);
  }
});

document.getElementById('btn-stop-charge').addEventListener('click', async () => {
  if (!state.activeTxPk) return;
  try {
    await apiFetch(`/me/sessions/${state.activeTxPk}/stop`, { method: 'POST' });
    showBanner('Solicitação de parada enviada à estação.');
    loadCurrentSession();
  } catch (err) {
    showBanner(err.message, true);
  }
});

document.getElementById('topup-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  try {
    const amount = Number(document.getElementById('topup-amount').value);
    const res = await apiFetch('/me/wallet/topups', { method: 'POST', body: JSON.stringify({ amount, method: 'PIX' }) });
    document.getElementById('pix-code').textContent = res.pixQrCode || '';
    document.getElementById('pix-box').classList.remove('hidden');
    showBanner(`Pix gerado (pagamento ${res.paymentId}).`);
  } catch (err) {
    showBanner(err.message, true);
  }
});

document.getElementById('receipt-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const btn = e.submitter || e.target.querySelector('button[type="submit"]');
  const tx = document.getElementById('receipt-tx').value;
  if (btn) btn.disabled = true;
  try {
    const res = await fetch(`${API_BASE}/me/receipts/${encodeURIComponent(tx)}/pdf`, {
      headers: state.accessToken ? { Authorization: `Bearer ${state.accessToken}` } : {}
    });
    if (!res.ok) throw new Error(`Falha ao baixar recibo (HTTP ${res.status})`);
    const blob = await res.blob();
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `recibo-${tx}.pdf`;
    a.click();
    URL.revokeObjectURL(url);
    showBanner(`Recibo #${tx} baixado com sucesso.`);
  } catch (err) {
    showBanner(err.message, true);
  } finally {
    if (btn) btn.disabled = false;
  }
});

document.getElementById('btn-export-data').addEventListener('click', async () => {
  try {
    const data = await apiFetch('/me/privacy/export');
    const blob = new Blob([JSON.stringify(data, null, 2)], { type: 'application/json' });
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = 'meus-dados-projetoev-lgpd.json';
    a.click();
    showBanner('Exportação LGPD concluída.');
  } catch (err) {
    showBanner(err.message, true);
  }
});

document.getElementById('btn-delete-account').addEventListener('click', async () => {
  if (!confirm('Deseja anonimizar sua conta? Registros fiscais exigidos por lei serão preservados.')) return;
  try {
    const res = await apiFetch('/me/privacy/account', { method: 'DELETE' });
    state.accessToken = '';
    state.refreshToken = '';
    sessionStorage.clear();
    showBanner(res.message);
    renderAuthState();
  } catch (err) {
    showBanner(err.message, true);
  }
});

document.querySelectorAll('.tab').forEach((btn) => {
  btn.addEventListener('click', () => {
    document.querySelectorAll('.tab').forEach((b) => b.classList.remove('active'));
    document.querySelectorAll('.tab-panel').forEach((p) => p.classList.add('hidden'));
    btn.classList.add('active');
    document.getElementById(`tab-${btn.dataset.tab}`).classList.remove('hidden');
  });
});

renderAuthState();
