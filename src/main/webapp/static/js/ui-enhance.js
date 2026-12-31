/*
 * SteVe - SteckdosenVerwaltung - https://github.com/steve-community/steve
 * Copyright (C) 2013-2026 SteVe Community Team
 * All Rights Reserved.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
/* Progressive SaaS UI enhancements for Projeto EV / SteVe admin panel (locale-agnostic). */
(function () {
  const STATUS_BADGE_MAP = {
    'available': 'success',
    'disponível': 'success',
    'accepted': 'success',
    'aceita': 'success',
    'aceito': 'success',
    'operative': 'success',
    'operacional': 'success',
    'charging': 'info',
    'carregando': 'info',
    'preparing': 'warn',
    'preparando': 'warn',
    'finishing': 'info',
    'finalizando': 'info',
    'reserved': 'warn',
    'reservado': 'warn',
    'waiting': 'warn',
    'aguardando': 'warn',
    'pending': 'warn',
    'pendente': 'warn',
    'suspendedev': 'warn',
    'suspendedevse': 'warn',
    'suspenso (veículo)': 'warn',
    'suspenso (estação)': 'warn',
    'occupied': 'info',
    'ocupado': 'info',
    'faulted': 'danger',
    'com falha': 'danger',
    'rejected': 'danger',
    'rejeitado': 'danger',
    'cancelled': 'neutral',
    'cancelada': 'neutral',
    'expired': 'neutral',
    'expirada': 'neutral',
    'unavailable': 'neutral',
    'indisponível': 'neutral',
    'inoperative': 'neutral',
    'inoperante': 'neutral',
    'used': 'neutral',
    'utilizada': 'neutral'
  };

  function highlightActiveNav() {
    const path = window.location.pathname.replace(/\/+$/, '');
    const links = Array.from(document.querySelectorAll('.ev-nav-link[href]'));
    let best = null;
    let bestLen = -1;

    links.forEach((link) => {
      try {
        const linkPath = new URL(link.href, window.location.origin).pathname.replace(/\/+$/, '');
        if (!linkPath || linkPath.includes('swagger-ui')) return;
        const exact = path === linkPath;
        const prefix = path.startsWith(linkPath + '/');
        if ((exact || prefix) && linkPath.length > bestLen) {
          best = link;
          bestLen = linkPath.length;
        }
      } catch (_e) {
        // Ignore malformed URLs
      }
    });

    // Default /manager -> /manager/home
    if (!best && /\/manager$/.test(path)) {
      best = links.find((l) => /\/manager\/home$/.test(new URL(l.href, window.location.origin).pathname));
    }

    if (best) {
      best.classList.add('is-active');
      best.setAttribute('aria-current', 'page');
      const titleEl = document.getElementById('ev-topbar-title');
      const labelSpan = best.querySelector('.ev-nav-label');
      if (titleEl && labelSpan) {
        titleEl.textContent = labelSpan.textContent.trim();
      }
    }
  }

  function setupMobileSidebar() {
    const toggle = document.getElementById('ev-mobile-menu-btn');
    const sidebar = document.getElementById('ev-sidebar');
    const backdrop = document.getElementById('ev-sidebar-backdrop');
    if (!toggle || !sidebar || !backdrop) return;

    function closeDrawer() {
      sidebar.classList.remove('is-open');
      backdrop.classList.remove('is-visible');
      toggle.setAttribute('aria-expanded', 'false');
    }

    toggle.addEventListener('click', () => {
      const opening = !sidebar.classList.contains('is-open');
      sidebar.classList.toggle('is-open', opening);
      backdrop.classList.toggle('is-visible', opening);
      toggle.setAttribute('aria-expanded', String(opening));
    });

    backdrop.addEventListener('click', closeDrawer);
    document.addEventListener('keydown', (ev) => {
      if (ev.key === 'Escape' && sidebar.classList.contains('is-open')) {
        closeDrawer();
      }
    });
  }

  function upgradeTooltipIcons() {
    const svgIcon =
      '<svg class="ev-info-svg" width="15" height="15" viewBox="0 0 24 24" fill="none" ' +
      'stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' +
      '<circle cx="12" cy="12" r="10"/><path d="M12 16v-4"/><path d="M12 8h.01"/></svg>';

    document.querySelectorAll('a.tooltip img[src*="info.png"]').forEach((img) => {
      const holder = document.createElement('span');
      holder.className = 'ev-tooltip-trigger';
      holder.innerHTML = svgIcon;
      img.replaceWith(holder);
    });
  }

  function wrapDataTables() {
    document.querySelectorAll('table.res').forEach((tbl) => {
      if (tbl.closest('.table-responsive, .ev-table-wrap, .connectorPanel')) return;
      const wrap = document.createElement('div');
      wrap.className = 'ev-table-wrap';
      tbl.parentNode.insertBefore(wrap, tbl);
      wrap.appendChild(tbl);
    });
  }

  function enhanceStatusBadges() {
    document.querySelectorAll('table.res tbody td').forEach((td) => {
      if (td.children.length > 0) return;
      const raw = (td.textContent || '').trim();
      if (!raw || raw.length > 26) return;
      const variant = STATUS_BADGE_MAP[raw.toLowerCase()];
      if (!variant) return;
      const badge = document.createElement('span');
      badge.className = 'ev-badge ev-badge-' + variant;
      badge.textContent = raw;
      td.textContent = '';
      td.appendChild(badge);
    });
  }

  function renderDashboardDonut() {
    const container = document.getElementById('ev-connector-donut');
    if (!container) return;
    const rows = Array.from(document.querySelectorAll('#ev-connector-legend .ev-legend-item'));
    const total = rows.reduce((acc, row) => acc + (parseInt(row.dataset.count, 10) || 0), 0);

    const COLOR_MAP = {
      Available: '#0f766e',
      Charging: '#0284c7',
      Preparing: '#d97706',
      Reserved: '#d97706',
      Finishing: '#0d9488',
      SuspendedEV: '#b45309',
      SuspendedEVSE: '#b45309',
      Occupied: '#0284c7',
      Faulted: '#dc2626',
      Unavailable: '#94a3b8'
    };

    const r = 58;
    const cx = 76;
    const cy = 76;
    const circ = 2 * Math.PI * r;
    let offset = 0;

    let segments = '';
    if (total === 0) {
      segments =
        '<circle cx="' + cx + '" cy="' + cy + '" r="' + r +
        '" fill="none" stroke="#e2e8f0" stroke-width="14"/>';
    } else {
      rows.forEach((row) => {
        const key = row.dataset.status || '';
        const count = parseInt(row.dataset.count, 10) || 0;
        const color = COLOR_MAP[key] || '#64748b';
        const dot = row.querySelector('.ev-dot');
        if (dot) dot.style.backgroundColor = color;
        const pctEl = row.querySelector('.ev-legend-pct');
        if (pctEl) pctEl.textContent = Math.round((count / total) * 100) + '%';
        if (count <= 0) return;

        const len = (count / total) * circ;
        const gap = rows.length > 1 ? Math.min(2.5, len * 0.25) : 0;
        segments +=
          '<circle cx="' + cx + '" cy="' + cy + '" r="' + r + '" fill="none" stroke="' + color +
          '" stroke-width="14" stroke-dasharray="' + Math.max(1, len - gap).toFixed(2) + ' ' + circ.toFixed(2) +
          '" stroke-dashoffset="' + (-offset).toFixed(2) + '" transform="rotate(-90 ' + cx + ' ' + cy + ')"/>';
        offset += len;
      });
    }

    const totalLabel = container.dataset.totalLabel || 'conectores';
    container.innerHTML =
      '<svg class="ev-donut-svg" viewBox="0 0 152 152" width="152" height="152" role="img" aria-label="' +
      total + ' ' + totalLabel + '">' +
      '<circle cx="' + cx + '" cy="' + cy + '" r="' + r + '" fill="none" stroke="#f1f5f9" stroke-width="14"/>' +
      segments +
      '<text x="' + cx + '" y="' + (cy - 4) + '" text-anchor="middle" class="ev-donut-total">' + total + '</text>' +
      '<text x="' + cx + '" y="' + (cy + 16) + '" text-anchor="middle" class="ev-donut-caption">' + totalLabel + '</text>' +
      '</svg>';
  }

  function renderHeartbeatBars() {
    const bars = Array.from(document.querySelectorAll('.ev-hb-row'));
    if (bars.length === 0) return;
    const total = bars.reduce((acc, el) => acc + (parseInt(el.dataset.count, 10) || 0), 0);
    bars.forEach((el) => {
      const count = parseInt(el.dataset.count, 10) || 0;
      const pct = total > 0 ? Math.round((count / total) * 100) : 0;
      const fill = el.querySelector('.ev-meter-fill');
      const pctNode = el.querySelector('.ev-hb-pct');
      if (fill) fill.style.width = pct + '%';
      if (pctNode) pctNode.textContent = pct + '%';
    });
  }

  function enhanceDestructiveConfirmations() {
    const isPt = (document.documentElement.lang || '').toLowerCase().startsWith('pt');
    document.querySelectorAll('form').forEach((form) => {
      const dangerBtn = form.querySelector('input.redSubmit, button.redSubmit');
      if (!dangerBtn) return;
      const inlineOnClick = dangerBtn.getAttribute('onclick') || '';
      if (inlineOnClick.includes('confirm(')) return;

      const action = (form.getAttribute('action') || '').toLowerCase();
      let msg;
      if (action.includes('/stop')) {
        msg = isPt
          ? 'Tem certeza que deseja encerrar manualmente esta transação?'
          : 'Are you sure you want to manually stop this transaction?';
      } else if (action.includes('/disconnect')) {
        msg = isPt
          ? 'Tem certeza que deseja desconectar esta estação de recarga?'
          : 'Are you sure you want to disconnect this charging station?';
      } else {
        msg = isPt
          ? 'Tem certeza que deseja excluir este registro? Esta ação não pode ser desfeita.'
          : 'Are you sure you want to delete this record? This action cannot be undone.';
      }

      form.addEventListener('submit', (ev) => {
        if (!window.confirm(msg)) {
          ev.preventDefault();
          ev.stopImmediatePropagation();
        }
      });
    });
  }

  function enhanceFormSubmits() {
    document.querySelectorAll('form').forEach((form) => {
      form.addEventListener('submit', (ev) => {
        if (ev.defaultPrevented) return;
        // Never disable named submit inputs synchronously or Spring MVC loses the button parameter name.
        const method = (form.getAttribute('method') || 'get').toLowerCase();
        if (method === 'post') {
          form.classList.add('is-submitting');
        }
      });
    });
  }

  function init() {
    highlightActiveNav();
    setupMobileSidebar();
    upgradeTooltipIcons();
    wrapDataTables();
    renderDashboardDonut();
    renderHeartbeatBars();
    // Run badge styling slightly after DOMContentLoaded so i18n-pt-br.js finishes translating cell text first.
    setTimeout(() => {
      enhanceStatusBadges();
    }, 0);
    enhanceDestructiveConfirmations();
    enhanceFormSubmits();
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
  } else {
    init();
  }
})();
