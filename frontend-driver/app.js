const API_BASE = window.PROJETO_EV_API_BASE
  || ((window.location.port === '3001' || window.location.port === '3002')
    ? `${window.location.protocol}//${window.location.hostname}:8080/api/v1`
    : '/api/v1');

const STORAGE_ACCESS_KEY = 'pev_access_token';
const STORAGE_REFRESH_KEY = 'pev_refresh_token';

const BRL_FORMAT = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });
const ENTRY_TYPE_LABELS = {
  CREDIT: 'Crédito',
  DEBIT: 'Débito',
  REFUND: 'Estorno'
};

const state = {
  accessToken: sessionStorage.getItem(STORAGE_ACCESS_KEY) || '',
  refreshToken: sessionStorage.getItem(STORAGE_REFRESH_KEY) || '',
  activeTxPk: null
};

function registerServiceWorker() {
  if ('serviceWorker' in navigator) {
    navigator.serviceWorker.register('./sw.js').catch(() => {});
  }
}
if (document.readyState === 'complete') {
  registerServiceWorker();
} else {
  window.addEventListener('load', registerServiceWorker);
}

function formatBrl(value) {
  const num = Number(value);
  return Number.isFinite(num) ? BRL_FORMAT.format(num) : 'R$ 0,00';
}

function showBanner(message, isError = false) {
  const el = document.getElementById('status-banner');
  el.textContent = message;
  el.classList.toggle('error', isError);
  el.classList.remove('hidden');
}

function clearAuthSession() {
  state.accessToken = '';
  state.refreshToken = '';
  state.activeTxPk = null;
  sessionStorage.removeItem(STORAGE_ACCESS_KEY);
  sessionStorage.removeItem(STORAGE_REFRESH_KEY);
}

function validatePasswordStrength(password) {
  if (!password || password.length < 12) {
    return 'A senha deve ter pelo menos 12 caracteres.';
  }
  if (!/[A-Z]/.test(password) || !/[a-z]/.test(password) || !/\d/.test(password)) {
    return 'Inclua ao menos uma letra maiúscula, uma minúscula e um número.';
  }
  return '';
}

async function withBusyButton(btn, loadingText, fn) {
  if (!btn) return fn();
  if (btn.disabled) return;
  const original = btn.textContent;
  btn.disabled = true;
  if (loadingText) btn.textContent = loadingText;
  try {
    return await fn();
  } finally {
    btn.disabled = false;
    btn.textContent = original;
  }
}

async function tryRefreshTokens() {
  if (!state.refreshToken) return false;
  try {
    const res = await fetch(`${API_BASE}/auth/refresh`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ refreshToken: state.refreshToken })
    });
    if (!res.ok) return false;
    const tokens = await res.json();
    state.accessToken = tokens.accessToken;
    state.refreshToken = tokens.refreshToken;
    sessionStorage.setItem(STORAGE_ACCESS_KEY, tokens.accessToken);
    sessionStorage.setItem(STORAGE_REFRESH_KEY, tokens.refreshToken);
    return true;
  } catch {
    return false;
  }
}

async function apiFetch(path, options = {}, allowRefresh = true) {
  const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
  if (state.accessToken) {
    headers.Authorization = `Bearer ${state.accessToken}`;
  }
  const res = await fetch(`${API_BASE}${path}`, { ...options, headers });
  if (res.status === 401 && allowRefresh && state.refreshToken && !path.startsWith('/auth/')) {
    const refreshed = await tryRefreshTokens();
    if (refreshed) {
      return apiFetch(path, options, false);
    }
    clearAuthSession();
    renderAuthState();
    throw new Error('Sua sessão expirou. Faça login novamente.');
  }
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    const fieldMsg = Array.isArray(err.errors) && err.errors.length > 0 ? ` (${err.errors[0].message})` : '';
    throw new Error((err.detail || err.message || `Erro HTTP ${res.status}`) + fieldMsg);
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
    document.getElementById('wallet-balance').textContent = formatBrl(data.balance?.amount);
    const list = document.getElementById('wallet-entries');
    list.innerHTML = '';
    const entries = data.entries || [];
    if (entries.length === 0) {
      const li = document.createElement('li');
      li.textContent = 'Nenhuma movimentação registrada.';
      list.appendChild(li);
      return;
    }
    entries.forEach((e) => {
      const li = document.createElement('li');
      const label = ENTRY_TYPE_LABELS[e.entryType] || e.entryType;
      li.textContent = `${label} · ${formatBrl(e.amount)} — ${e.description}`;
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
  } catch (err) {
    showBanner(`Não foi possível consultar sessão ativa: ${err.message}`, true);
  }
}

const regPasswordInput = document.getElementById('reg-password');
const regPasswordHint = document.getElementById('reg-password-hint');
regPasswordInput.addEventListener('input', () => {
  const err = validatePasswordStrength(regPasswordInput.value);
  regPasswordHint.textContent = err || 'Senha forte atendendo todos os critérios de segurança.';
  regPasswordHint.classList.toggle('hint-error', Boolean(err));
  regPasswordHint.classList.toggle('hint-ok', !err);
});

document.getElementById('login-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const btn = e.submitter || e.target.querySelector('button[type="submit"]');
  await withBusyButton(btn, 'Entrando...', async () => {
    try {
      const email = document.getElementById('login-email').value.trim();
      const password = document.getElementById('login-password').value;
      const res = await apiFetch('/auth/login', { method: 'POST', body: JSON.stringify({ email, password }) }, false);
      state.accessToken = res.accessToken;
      state.refreshToken = res.refreshToken;
      sessionStorage.setItem(STORAGE_ACCESS_KEY, res.accessToken);
      sessionStorage.setItem(STORAGE_REFRESH_KEY, res.refreshToken);
      showBanner('Login realizado com sucesso!');
      renderAuthState();
    } catch (err) {
      showBanner(err.message, true);
    }
  });
});

document.getElementById('register-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const email = document.getElementById('reg-email').value.trim();
  const password = regPasswordInput.value;
  const strengthErr = validatePasswordStrength(password);
  if (strengthErr) {
    regPasswordHint.textContent = strengthErr;
    regPasswordHint.classList.add('hint-error');
    showBanner(strengthErr, true);
    return;
  }
  const btn = e.submitter || e.target.querySelector('button[type="submit"]');
  await withBusyButton(btn, 'Criando conta...', async () => {
    try {
      const res = await apiFetch('/auth/register', { method: 'POST', body: JSON.stringify({ email, password }) }, false);
      showBanner(res.message || 'Cadastro criado! Verifique seu e-mail.');
      document.getElementById('verify-panel').open = true;
    } catch (err) {
      showBanner(err.message, true);
    }
  });
});

document.getElementById('verify-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const btn = e.submitter || e.target.querySelector('button[type="submit"]');
  await withBusyButton(btn, 'Verificando...', async () => {
    try {
      const token = document.getElementById('verify-token').value.trim();
      const res = await apiFetch('/auth/verify-email', { method: 'POST', body: JSON.stringify({ token }) }, false);
      showBanner(res.message || 'E-mail verificado com sucesso! Agora você pode entrar.');
    } catch (err) {
      showBanner(err.message, true);
    }
  });
});

document.getElementById('forgot-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const btn = e.submitter || e.target.querySelector('button[type="submit"]');
  await withBusyButton(btn, 'Enviando...', async () => {
    try {
      const email = document.getElementById('forgot-email').value.trim();
      const res = await apiFetch('/auth/forgot-password', { method: 'POST', body: JSON.stringify({ email }) }, false);
      showBanner(res.message || 'Instruções enviadas ao seu e-mail.');
    } catch (err) {
      showBanner(err.message, true);
    }
  });
});

document.getElementById('reset-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const newPassword = document.getElementById('reset-password').value;
  const strengthErr = validatePasswordStrength(newPassword);
  if (strengthErr) {
    showBanner(strengthErr, true);
    return;
  }
  const btn = e.submitter || e.target.querySelector('button[type="submit"]');
  await withBusyButton(btn, 'Redefinindo...', async () => {
    try {
      const token = document.getElementById('reset-token').value.trim();
      const res = await apiFetch('/auth/reset-password', {
        method: 'POST',
        body: JSON.stringify({ token, newPassword })
      }, false);
      showBanner(res.message || 'Senha redefinida com sucesso!');
    } catch (err) {
      showBanner(err.message, true);
    }
  });
});

document.getElementById('btn-logout').addEventListener('click', async () => {
  if (state.refreshToken) {
    await apiFetch('/auth/logout', { method: 'POST', body: JSON.stringify({ refreshToken: state.refreshToken }) }, false).catch(() => {});
  }
  clearAuthSession();
  showBanner('Sessão encerrada.');
  renderAuthState();
});

document.getElementById('start-charge-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const btn = e.submitter || e.target.querySelector('button[type="submit"]');
  await withBusyButton(btn, 'Enviando comando...', async () => {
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
});

document.getElementById('btn-stop-charge').addEventListener('click', async (e) => {
  if (!state.activeTxPk) return;
  await withBusyButton(e.currentTarget, 'Encerrando...', async () => {
    try {
      await apiFetch(`/me/sessions/${state.activeTxPk}/stop`, { method: 'POST' });
      showBanner('Solicitação de parada enviada à estação.');
      loadCurrentSession();
    } catch (err) {
      showBanner(err.message, true);
    }
  });
});

document.getElementById('topup-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const btn = e.submitter || e.target.querySelector('button[type="submit"]');
  await withBusyButton(btn, 'Gerando Pix...', async () => {
    try {
      const amount = Number(document.getElementById('topup-amount').value);
      const res = await apiFetch('/me/wallet/topups', { method: 'POST', body: JSON.stringify({ amount, method: 'PIX' }) });
      document.getElementById('pix-code').textContent = res.pixQrCode || '';
      document.getElementById('pix-box').classList.remove('hidden');
      showBanner(`Pix gerado (${formatBrl(res.amount)} · pagamento ${res.paymentId}).`);
    } catch (err) {
      showBanner(err.message, true);
    }
  });
});

document.getElementById('btn-copy-pix').addEventListener('click', async () => {
  const code = document.getElementById('pix-code').textContent;
  if (!code) return;
  try {
    await navigator.clipboard.writeText(code);
    showBanner('Código Pix copiado para a área de transferência!');
  } catch {
    showBanner('Não foi possível copiar automaticamente. Selecione e copie o código manualmente.', true);
  }
});

document.getElementById('receipt-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const btn = e.submitter || e.target.querySelector('button[type="submit"]');
  const tx = document.getElementById('receipt-tx').value;
  await withBusyButton(btn, 'Baixando...', async () => {
    try {
      const res = await fetch(`${API_BASE}/me/receipts/${encodeURIComponent(tx)}/pdf`, {
        headers: state.accessToken ? { Authorization: `Bearer ${state.accessToken}` } : {}
      });
      if (!res.ok) {
        const err = await res.json().catch(() => ({}));
        throw new Error(err.detail || err.message || `Falha ao baixar recibo (HTTP ${res.status})`);
      }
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
    }
  });
});

document.getElementById('btn-export-data').addEventListener('click', async (e) => {
  await withBusyButton(e.currentTarget, 'Exportando...', async () => {
    try {
      const data = await apiFetch('/me/privacy/export');
      const blob = new Blob([JSON.stringify(data, null, 2)], { type: 'application/json' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = 'meus-dados-projetoev-lgpd.json';
      a.click();
      URL.revokeObjectURL(url);
      showBanner('Exportação LGPD concluída.');
    } catch (err) {
      showBanner(err.message, true);
    }
  });
});

document.getElementById('btn-delete-account').addEventListener('click', async (e) => {
  if (!confirm('Deseja anonimizar sua conta? Registros fiscais exigidos por lei serão preservados e seu acesso será revogado imediatamente.')) return;
  await withBusyButton(e.currentTarget, 'Anonimizando...', async () => {
    try {
      const res = await apiFetch('/me/privacy/account', { method: 'DELETE' });
      clearAuthSession();
      showBanner(res.message);
      renderAuthState();
    } catch (err) {
      showBanner(err.message, true);
    }
  });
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
