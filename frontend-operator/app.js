const API_BASE = window.PROJETO_EV_API_BASE || '/api/v1';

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
    kpiTenant: 'Tenant Selecionado'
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
    kpiTenant: 'Selected Tenant'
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
    kpiTenant: 'Tenant Seleccionado'
  }
};

let currentTenant = '1';

function applyLanguage(lang) {
  const dict = I18N[lang] || I18N['pt-BR'];
  document.documentElement.lang = lang;
  document.querySelectorAll('[data-i18n]').forEach((el) => {
    const key = el.dataset.i18n;
    if (dict[key]) el.textContent = dict[key];
  });
}

async function loadLocations() {
  try {
    const res = await fetch(`${API_BASE}/locations`, { headers: { 'X-Tenant-Id': currentTenant } });
    if (!res.ok) return;
    const data = await res.json();
    const items = data.items || data || [];
    document.getElementById('kpi-locations').textContent = String(items.length);
    const ul = document.getElementById('locations-list');
    ul.innerHTML = '';
    items.forEach((loc) => {
      const li = document.createElement('li');
      li.textContent = `${loc.name} — ${loc.city}/${loc.state} (${loc.maxPowerKw} kW)`;
      ul.appendChild(li);
    });
  } catch {
    // Offline or unauthenticated preview mode
  }
}

function connectRealtime() {
  const statusEl = document.getElementById('sse-status');
  const feed = document.getElementById('sse-feed');
  try {
    const es = new EventSource(`${API_BASE}/realtime/events`);
    es.onopen = () => { statusEl.textContent = 'Online'; };
    es.onerror = () => { statusEl.textContent = 'Reconectando...'; };
    ['station.availability', 'transaction.finalized', 'reservation.changed'].forEach((evt) => {
      es.addEventListener(evt, (msg) => {
        const li = document.createElement('li');
        li.textContent = `[${new Date().toISOString()}] ${evt}: ${msg.data}`;
        feed.prepend(li);
      });
    });
  } catch {
    statusEl.textContent = 'Indisponível';
  }
}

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
});

document.getElementById('ocpp-reset-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const btn = e.submitter || e.target.querySelector('button[type="submit"]');
  const feedback = document.getElementById('op-feedback');
  const cbid = document.getElementById('op-cbid').value.trim();
  const type = document.getElementById('op-type').value;
  if (btn) btn.disabled = true;
  feedback.textContent = `Enviando comando ${type} para ${cbid}...`;
  try {
    const res = await fetch(`${API_BASE}/operations/v1.6/reset`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'X-Tenant-Id': currentTenant },
      body: JSON.stringify({ chargeBoxIdList: [cbid], resetType: type })
    });
    if (!res.ok) throw new Error(`Falha HTTP ${res.status}`);
    feedback.textContent = `Comando ${type} aceito para ${cbid}.`;
  } catch (err) {
    feedback.textContent = `Erro ao enviar comando OCPP: ${err.message}`;
  } finally {
    if (btn) btn.disabled = false;
  }
});

applyLanguage('pt-BR');
loadLocations();
connectRealtime();
