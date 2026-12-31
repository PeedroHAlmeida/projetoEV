const API_BASE = window.PROJETO_EV_API_BASE
  || ((window.location.port === '3001' || window.location.port === '3002')
    ? `${window.location.protocol}//${window.location.hostname}:8080/api/v1`
    : '/api/v1');

const STORAGE_BASIC_KEY = 'pev_op_basic_auth';

const I18N = {
  'pt-BR': {
    title: 'Projeto EV — Painel do Operador',
    subtitle: 'Gestão multi-tenant de estações OCPP, tarifas, frotas e SLA em tempo real',
    navDashboard: 'Visão Geral',
    navStations: 'Console OCPP',
    navLocations: 'Locais & Tarifas',
    navSla: 'SLA & Tempo Real',
    kpiRealtime: 'Stream SSE',
    kpiLocations: 'Locais Ativos',
    kpiStations: 'Estações OCPP',
    kpiTenant: 'Tenant Selecionado',
    authTitle: 'Autenticação da API do Operador',
    authHelp: 'Informe seu usuário operador e chave de API para consultar locais, relatórios e enviar comandos OCPP.',
    authUser: 'Usuário operador',
    authSecret: 'Chave de API',
    authSubmit: 'Conectar ao CSMS',
    btnLogout: 'Sair',
    resetTypeLabel: 'Tipo de Reset',
    sendCommand: 'Enviar comando OCPP',
    searchLocations: 'Filtrar locais por nome',
    locationsEmpty: 'Nenhum local encontrado para este tenant.',
    slaReportTitle: 'Resumo Operacional (Últimos 30 dias)',
    slaEmpty: 'Nenhuma sessão faturada no período.',
    liveEventsTitle: 'Eventos em Tempo Real (SSE)',
    sseEmpty: 'Aguardando eventos das estações...',
    btnRefresh: 'Atualizar',
    btnReconnect: 'Reconectar SSE',
    sseOnline: 'Online',
    sseConnecting: 'Conectando...',
    sseReconnecting: 'Reconectando...',
    sseDisconnected: 'Desconectado',
    sseAuthRequired: 'Requer login',
    accessPublic: 'Público',
    accessPrivate: 'Privado'
  },
  en: {
    title: 'Projeto EV — Operator Console',
    subtitle: 'Multi-tenant OCPP station, tariff, fleet and realtime SLA management',
    navDashboard: 'Overview',
    navStations: 'OCPP Console',
    navLocations: 'Locations & Tariffs',
    navSla: 'SLA & Realtime',
    kpiRealtime: 'SSE Stream',
    kpiLocations: 'Active Locations',
    kpiStations: 'OCPP Stations',
    kpiTenant: 'Selected Tenant',
    authTitle: 'Operator API Authentication',
    authHelp: 'Enter your operator username and API key to load locations, reports, and send OCPP commands.',
    authUser: 'Operator username',
    authSecret: 'API Key',
    authSubmit: 'Connect to CSMS',
    btnLogout: 'Sign out',
    resetTypeLabel: 'Reset Type',
    sendCommand: 'Send OCPP Command',
    searchLocations: 'Filter locations by name',
    locationsEmpty: 'No locations found for this tenant.',
    slaReportTitle: 'Operational Summary (Last 30 days)',
    slaEmpty: 'No billed sessions in period.',
    liveEventsTitle: 'Realtime Events (SSE)',
    sseEmpty: 'Waiting for station events...',
    btnRefresh: 'Refresh',
    btnReconnect: 'Reconnect SSE',
    sseOnline: 'Online',
    sseConnecting: 'Connecting...',
    sseReconnecting: 'Reconnecting...',
    sseDisconnected: 'Disconnected',
    sseAuthRequired: 'Auth required',
    accessPublic: 'Public',
    accessPrivate: 'Private'
  },
  es: {
    title: 'Projeto EV — Panel del Operador',
    subtitle: 'Gestión multi-tenant de estaciones OCPP, tarifas, flotas y SLA en tiempo real',
    navDashboard: 'Resumen',
    navStations: 'Consola OCPP',
    navLocations: 'Sitios y Tarifas',
    navSla: 'SLA y Tiempo Real',
    kpiRealtime: 'Stream SSE',
    kpiLocations: 'Sitios Activos',
    kpiStations: 'Estaciones OCPP',
    kpiTenant: 'Tenant Seleccionado',
    authTitle: 'Autenticación de API del Operador',
    authHelp: 'Ingrese su usuario operador y clave API para consultar sitios, reportes y enviar comandos OCPP.',
    authUser: 'Usuario operador',
    authSecret: 'Clave API',
    authSubmit: 'Conectar al CSMS',
    btnLogout: 'Salir',
    resetTypeLabel: 'Tipo de Reset',
    sendCommand: 'Enviar comando OCPP',
    searchLocations: 'Filtrar sitios por nombre',
    locationsEmpty: 'No se encontraron sitios para este tenant.',
    slaReportTitle: 'Resumen Operativo (Últimos 30 días)',
    slaEmpty: 'No hay sesiones facturadas en el período.',
    liveEventsTitle: 'Eventos en Tiempo Real (SSE)',
    sseEmpty: 'Esperando eventos de estaciones...',
    btnRefresh: 'Actualizar',
    btnReconnect: 'Reconectar SSE',
    sseOnline: 'En línea',
    sseConnecting: 'Conectando...',
    sseReconnecting: 'Reconectando...',
    sseDisconnected: 'Desconectado',
    sseAuthRequired: 'Requiere login',
    accessPublic: 'Público',
    accessPrivate: 'Privado'
  }
};

let currentLang = 'pt-BR';
let currentTenant = '1';
let basicAuthHeader = sessionStorage.getItem(STORAGE_BASIC_KEY) || '';
let cachedLocations = [];
let sseStatusKey = 'sseAuthRequired';
let sseAbortController = null;

function t(key) {
  return (I18N[currentLang] && I18N[currentLang][key]) || I18N['pt-BR'][key] || key;
}

function showAlert(el, message, type = 'info') {
  el.textContent = message;
  el.className = `alert alert-${type}`;
}

function setSseStatus(key, cssClass) {
  sseStatusKey = key;
  const el = document.getElementById('sse-status');
  el.textContent = t(key);
  el.className = cssClass;
}

function applyLanguage(lang) {
  currentLang = I18N[lang] ? lang : 'pt-BR';
  document.documentElement.lang = currentLang;
  document.querySelectorAll('[data-i18n]').forEach((el) => {
    const key = el.dataset.i18n;
    if (I18N[currentLang][key]) {
      el.textContent = I18N[currentLang][key];
    }
  });
  document.getElementById('sse-status').textContent = t(sseStatusKey);
  renderLocations(cachedLocations);
}

function authHeaders(extra = {}) {
  const headers = { 'X-Tenant-Id': currentTenant, ...extra };
  if (basicAuthHeader) {
    headers.Authorization = basicAuthHeader;
  }
  return headers;
}

function updateAuthUi() {
  const connected = Boolean(basicAuthHeader);
  document.getElementById('auth-card').classList.toggle('hidden', connected);
  document.getElementById('btn-op-logout').classList.toggle('hidden', !connected);
  if (connected) {
    loadLocations();
    loadStatistics();
    loadSlaReport();
    connectRealtime();
  } else {
    disconnectRealtime();
    setSseStatus('sseAuthRequired', 'status-warn');
    document.getElementById('kpi-locations').textContent = '—';
    document.getElementById('kpi-stations').textContent = '—';
  }
}

function renderLocations(items) {
  const filter = (document.getElementById('location-search').value || '').trim().toLowerCase();
  const filtered = items.filter((loc) => !filter || (loc.name || '').toLowerCase().includes(filter));
  const ul = document.getElementById('locations-list');
  ul.innerHTML = '';
  if (filtered.length === 0) {
    const li = document.createElement('li');
    li.className = 'muted';
    li.textContent = t('locationsEmpty');
    ul.appendChild(li);
    return;
  }
  filtered.forEach((loc) => {
    const li = document.createElement('li');
    const access = loc.accessType === 'PRIVATE' ? t('accessPrivate') : t('accessPublic');
    const power = loc.maxPowerKw != null ? `${loc.maxPowerKw} kW` : 'N/D';
    const hours = loc.openingHours || '24/7';
    li.textContent = `${loc.name} · ${access} · ${hours} · ${power}`;
    ul.appendChild(li);
  });
}

async function loadLocations() {
  if (!basicAuthHeader) return;
  try {
    const res = await fetch(`${API_BASE}/locations`, { headers: authHeaders() });
    if (res.status === 401 || res.status === 403) {
      throw new Error(`Acesso não autorizado (HTTP ${res.status}). Verifique usuário e chave de API.`);
    }
    if (!res.ok) {
      throw new Error(`Falha ao carregar locais (HTTP ${res.status}).`);
    }
    const data = await res.json();
    cachedLocations = data.items || (Array.isArray(data) ? data : []);
    document.getElementById('kpi-locations').textContent = String(data.total ?? cachedLocations.length);
    renderLocations(cachedLocations);
  } catch (err) {
    showAlert(document.getElementById('global-alert'), err.message, 'error');
  }
}

async function loadStatistics() {
  if (!basicAuthHeader) return;
  try {
    const res = await fetch(`${API_BASE}/statistics`, { headers: authHeaders() });
    if (!res.ok) return;
    const stats = await res.json();
    if (stats && stats.numChargeBoxes != null) {
      document.getElementById('kpi-stations').textContent = String(stats.numChargeBoxes);
    }
  } catch {
    // Non-blocking KPI refresh
  }
}

async function loadSlaReport() {
  if (!basicAuthHeader) return;
  const ul = document.getElementById('sla-summary-list');
  try {
    const to = new Date();
    const from = new Date(to.getTime() - 30 * 24 * 60 * 60 * 1000);
    const qs = `from=${encodeURIComponent(from.toISOString())}&to=${encodeURIComponent(to.toISOString())}`;
    const res = await fetch(`${API_BASE}/reports/summary?${qs}`, { headers: authHeaders() });
    if (!res.ok) {
      throw new Error(`Falha ao consultar resumo operacional (HTTP ${res.status}).`);
    }
    const rows = await res.json();
    ul.innerHTML = '';
    if (!Array.isArray(rows) || rows.length === 0) {
      const li = document.createElement('li');
      li.className = 'muted';
      li.textContent = t('slaEmpty');
      ul.appendChild(li);
      return;
    }
    const brl = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });
    rows.forEach((row) => {
      const li = document.createElement('li');
      li.textContent = `${row.locationName}: ${row.sessions} sessões · ${row.totalEnergyKwh} kWh · ${brl.format(row.totalRevenueBrl)}`;
      ul.appendChild(li);
    });
  } catch (err) {
    ul.innerHTML = '';
    const li = document.createElement('li');
    li.className = 'status-error';
    li.textContent = err.message;
    ul.appendChild(li);
  }
}

function disconnectRealtime() {
  if (sseAbortController) {
    sseAbortController.abort();
    sseAbortController = null;
  }
}

/**
 * Uses fetch() streaming instead of EventSource so Authorization: Basic + X-Tenant-Id headers work natively (AF-006).
 */
async function connectRealtime() {
  if (!basicAuthHeader) {
    setSseStatus('sseAuthRequired', 'status-warn');
    return;
  }
  disconnectRealtime();
  sseAbortController = new AbortController();
  setSseStatus('sseConnecting', 'status-warn');
  const feed = document.getElementById('sse-feed');

  try {
    const res = await fetch(`${API_BASE}/realtime/events`, {
      headers: authHeaders({ Accept: 'text/event-stream' }),
      signal: sseAbortController.signal
    });
    if (!res.ok || !res.body) {
      setSseStatus('sseDisconnected', 'status-error');
      return;
    }
    setSseStatus('sseOnline', 'status-online');
    const reader = res.body.getReader();
    const decoder = new TextDecoder();
    let buffer = '';
    while (true) {
      const { value, done } = await reader.read();
      if (done) break;
      buffer += decoder.decode(value, { stream: true });
      const frames = buffer.split('\n\n');
      buffer = frames.pop() || '';
      for (const frame of frames) {
        const lines = frame.split('\n');
        let evtName = 'message';
        let dataLine = '';
        for (const line of lines) {
          if (line.startsWith('event:')) evtName = line.slice(6).trim();
          if (line.startsWith('data:')) dataLine += line.slice(5).trim();
        }
        if (dataLine) {
          if (feed.firstElementChild && feed.firstElementChild.classList.contains('muted')) {
            feed.innerHTML = '';
          }
          const li = document.createElement('li');
          li.textContent = `[${new Date().toISOString()}] ${evtName}: ${dataLine}`;
          feed.prepend(li);
        }
      }
    }
    setSseStatus('sseDisconnected', 'status-error');
  } catch (err) {
    if (err.name !== 'AbortError') {
      setSseStatus('sseReconnecting', 'status-warn');
    }
  }
}

document.getElementById('op-auth-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const btn = e.submitter || e.target.querySelector('button[type="submit"]');
  const user = document.getElementById('op-user').value.trim();
  const secret = document.getElementById('op-secret').value;
  if (!user || !secret) return;

  btn.disabled = true;
  try {
    const candidate = `Basic ${btoa(`${user}:${secret}`)}`;
    const res = await fetch(`${API_BASE}/locations`, {
      headers: { Authorization: candidate, 'X-Tenant-Id': currentTenant }
    });
    if (!res.ok) {
      const err = await res.json().catch(() => ({}));
      throw new Error(err.detail || err.message || `Credenciais inválidas (HTTP ${res.status}).`);
    }
    basicAuthHeader = candidate;
    sessionStorage.setItem(STORAGE_BASIC_KEY, candidate);
    showAlert(document.getElementById('global-alert'), 'Conectado ao CSMS com sucesso.', 'success');
    updateAuthUi();
  } catch (err) {
    showAlert(document.getElementById('global-alert'), err.message, 'error');
  } finally {
    btn.disabled = false;
  }
});

document.getElementById('btn-op-logout').addEventListener('click', () => {
  basicAuthHeader = '';
  cachedLocations = [];
  sessionStorage.removeItem(STORAGE_BASIC_KEY);
  document.getElementById('global-alert').className = 'alert hidden';
  updateAuthUi();
});

document.querySelectorAll('.nav-btn').forEach((btn) => {
  btn.addEventListener('click', () => {
    document.querySelectorAll('.nav-btn').forEach((b) => b.classList.remove('active'));
    document.querySelectorAll('.view').forEach((v) => v.classList.add('hidden'));
    btn.classList.add('active');
    document.getElementById(`view-${btn.dataset.view}`).classList.remove('hidden');
  });
});

document.getElementById('lang-select').addEventListener('change', (e) => applyLanguage(e.target.value));
document.getElementById('tenant-select').addEventListener('change', (e) => {
  currentTenant = e.target.value;
  document.getElementById('kpi-tenant').textContent = currentTenant;
  loadLocations();
  loadSlaReport();
  connectRealtime();
});

document.getElementById('location-search').addEventListener('input', () => renderLocations(cachedLocations));
document.getElementById('btn-refresh-sla').addEventListener('click', () => loadSlaReport());
document.getElementById('btn-reconnect-sse').addEventListener('click', () => connectRealtime());

document.getElementById('ocpp-reset-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const btn = e.submitter || e.target.querySelector('button[type="submit"]');
  const feedback = document.getElementById('op-feedback');
  const cbid = document.getElementById('op-cbid').value.trim();
  const type = document.getElementById('op-type').value;

  if (!basicAuthHeader) {
    showAlert(feedback, 'Autentique-se como operador antes de enviar comandos OCPP.', 'error');
    return;
  }

  if (btn) btn.disabled = true;
  showAlert(feedback, `Enviando comando Reset (${type}) para ${cbid}...`, 'info');
  try {
    // AF-006: Corrected route (/operations/Reset) and ResetType enum value ("Soft" / "Hard")
    const res = await fetch(`${API_BASE}/operations/Reset`, {
      method: 'POST',
      headers: authHeaders({ 'Content-Type': 'application/json' }),
      body: JSON.stringify({ chargeBoxIdList: [cbid], resetType: type })
    });
    const payload = await res.json().catch(() => ({}));
    if (!res.ok) {
      throw new Error(payload.detail || payload.message || `Falha HTTP ${res.status}`);
    }
    showAlert(feedback, `Comando Reset (${type}) aceito para ${cbid}.`, 'success');
  } catch (err) {
    showAlert(feedback, `Erro ao enviar comando OCPP: ${err.message}`, 'error');
  } finally {
    if (btn) btn.disabled = false;
  }
});

applyLanguage('pt-BR');
updateAuthUi();
