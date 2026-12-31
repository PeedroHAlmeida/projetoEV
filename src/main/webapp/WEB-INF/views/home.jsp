<%--

    SteVe - SteckdosenVerwaltung - https://github.com/steve-community/steve
    Copyright (C) 2013-2026 SteVe Community Team
    All Rights Reserved.

    This program is free software: you can redistribute it and/or modify
    it under the terms of the GNU General Public License as published by
    the Free Software Foundation, either version 3 of the License, or
    (at your option) any later version.

    This program is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
    GNU General Public License for more details.

    You should have received a copy of the GNU General Public License
    along with this program.  If not, see <https://www.gnu.org/licenses/>.

--%>
<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ include file="00-header.jsp" %>
<div class="content ev-dashboard-content">
    <div class="ev-page-header">
        <div>
            <h1 class="ev-page-title"><spring:message code="home.title" text="Visão Geral da Rede"/></h1>
            <p class="ev-page-subtitle"><spring:message code="home.subtitle" text="Monitoramento operacional da infraestrutura de recarga OCPP"/></p>
        </div>
        <div class="ev-page-actions">
            <a class="ev-btn ev-btn-secondary" href="${ctxPath}/manager/commercial">
                <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3 3v18h18"/><path d="m19 9-5 5-4-4-3 3"/></svg>
                <span><spring:message code="home.openCommercial" text="Painel Comercial"/></span>
            </a>
            <a class="ev-btn ev-btn-primary" href="${ctxPath}/manager/chargepoints/add">
                <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/></svg>
                <span><spring:message code="home.newStation" text="Nova Estação"/></span>
            </a>
        </div>
    </div>

    <div class="ev-kpi-grid">
        <a class="ev-kpi-card is-accent" href="${ctxPath}/manager/transactions">
            <div class="ev-kpi-top">
                <span class="ev-kpi-label"><spring:message code="home.numTransactions" text="Carregamentos Ativos"/></span>
                <span class="ev-kpi-icon" aria-hidden="true">
                    <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M13 2 3 14h9l-1 8 10-12h-9l1-8z"/></svg>
                </span>
            </div>
            <div class="ev-kpi-value-row">
                <span class="ev-kpi-value"><c:out value="${stats.numTransactions}"/></span>
                <c:if test="${stats.numTransactions > 0}"><span class="ev-live-dot" aria-hidden="true"></span></c:if>
            </div>
        </a>

        <a class="ev-kpi-card" href="${ctxPath}/manager/chargepoints">
            <div class="ev-kpi-top">
                <span class="ev-kpi-label"><spring:message code="home.numChargePoints" text="Estações de Recarga"/></span>
                <span class="ev-kpi-icon" aria-hidden="true">
                    <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M14 13h2a2 2 0 0 1 2 2v2a2 2 0 0 0 4 0v-6.998a2 2 0 0 0-.59-1.42L18 5"/><path d="M14 21V5a2 2 0 0 0-2-2H5a2 2 0 0 0-2 2v16"/><path d="M2 21h13"/></svg>
                </span>
            </div>
            <div class="ev-kpi-value-row">
                <span class="ev-kpi-value"><c:out value="${stats.numChargeBoxes}"/></span>
            </div>
        </a>

        <a class="ev-kpi-card" href="${ctxPath}/manager/reservations">
            <div class="ev-kpi-top">
                <span class="ev-kpi-label"><spring:message code="home.numReservations" text="Reservas Ativas"/></span>
                <span class="ev-kpi-icon" aria-hidden="true">
                    <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="18" rx="2"/><line x1="16" y1="2" x2="16" y2="6"/><line x1="8" y1="2" x2="8" y2="6"/><line x1="3" y1="10" x2="21" y2="10"/></svg>
                </span>
            </div>
            <div class="ev-kpi-value-row">
                <span class="ev-kpi-value"><c:out value="${stats.numReservations}"/></span>
            </div>
        </a>

        <a class="ev-kpi-card" href="${ctxPath}/manager/users">
            <div class="ev-kpi-top">
                <span class="ev-kpi-label"><spring:message code="home.numUsers" text="Usuários"/></span>
                <span class="ev-kpi-icon" aria-hidden="true">
                    <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/></svg>
                </span>
            </div>
            <div class="ev-kpi-value-row">
                <span class="ev-kpi-value"><c:out value="${stats.numUsers}"/></span>
            </div>
        </a>

        <a class="ev-kpi-card" href="${ctxPath}/manager/ocppTags">
            <div class="ev-kpi-top">
                <span class="ev-kpi-label"><spring:message code="home.numOcppTags" text="Tags OCPP / RFID"/></span>
                <span class="ev-kpi-icon" aria-hidden="true">
                    <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="5" width="20" height="14" rx="2"/><line x1="2" y1="10" x2="22" y2="10"/></svg>
                </span>
            </div>
            <div class="ev-kpi-value-row">
                <span class="ev-kpi-value"><c:out value="${stats.numOcppTags}"/></span>
            </div>
        </a>
    </div>

    <div class="ev-analytics-grid">
        <div class="ev-panel">
            <div class="ev-panel-header">
                <h2 class="ev-panel-title"><spring:message code="home.connectorStatus" text="Status dos Conectores"/></h2>
                <a class="ev-panel-link" href="${ctxPath}/manager/home/connectorStatus">
                    <span><spring:message code="home.viewAll" text="Ver detalhes"/></span>
                    <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><polyline points="9 18 15 12 9 6"/></svg>
                </a>
            </div>
            <div class="ev-donut-layout">
                <div id="ev-connector-donut" class="ev-donut-holder"
                     data-total-label="<spring:message code='home.totalConnectors' text='conectores'/>"></div>
                <ul id="ev-connector-legend" class="ev-legend-list">
                    <c:forEach items="${stats.statusCountMap}" var="it">
                        <li class="ev-legend-item" data-status="<c:out value='${it.key}'/>" data-count="<c:out value='${it.value}'/>">
                            <span class="ev-dot" aria-hidden="true"></span>
                            <span class="ev-legend-name"><c:out value="${it.key}"/></span>
                            <span class="ev-legend-count"><c:out value="${it.value}"/></span>
                            <span class="ev-legend-pct">0%</span>
                        </li>
                    </c:forEach>
                    <c:if test="${empty stats.statusCountMap}">
                        <li style="color: var(--ev-ink-muted); font-size: 13px;">
                            <spring:message code="home.noConnectors" text="Nenhum conector reportado até o momento."/>
                        </li>
                    </c:if>
                </ul>
            </div>
        </div>

        <div class="ev-panel">
            <div class="ev-panel-header">
                <h2 class="ev-panel-title"><spring:message code="home.networkHealth" text="Saúde da Rede e Conectividade"/></h2>
                <a class="ev-panel-link" href="${ctxPath}/manager/home/ocppJsonStatus">
                    <span><spring:message code="home.viewConnections" text="Ver conexões"/></span>
                    <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><polyline points="9 18 15 12 9 6"/></svg>
                </a>
            </div>

            <div class="ev-sub-heading"><spring:message code="home.heartbeats" text="Heartbeats Recebidos"/></div>
            <div class="ev-meter-list">
                <div class="ev-hb-row" data-count="<c:out value='${stats.heartbeatToday}'/>">
                    <span class="ev-hb-label"><spring:message code="home.today" text="Hoje"/></span>
                    <div class="ev-meter-track"><div class="ev-meter-fill"></div></div>
                    <span class="ev-hb-count"><c:out value="${stats.heartbeatToday}"/></span>
                    <span class="ev-hb-pct">0%</span>
                </div>
                <div class="ev-hb-row is-secondary" data-count="<c:out value='${stats.heartbeatYesterday}'/>">
                    <span class="ev-hb-label"><spring:message code="home.yesterday" text="Ontem"/></span>
                    <div class="ev-meter-track"><div class="ev-meter-fill"></div></div>
                    <span class="ev-hb-count"><c:out value="${stats.heartbeatYesterday}"/></span>
                    <span class="ev-hb-pct">0%</span>
                </div>
                <div class="ev-hb-row is-muted" data-count="<c:out value='${stats.heartbeatEarlier}'/>">
                    <span class="ev-hb-label"><spring:message code="home.earlier" text="Anteriores"/></span>
                    <div class="ev-meter-track"><div class="ev-meter-fill"></div></div>
                    <span class="ev-hb-count"><c:out value="${stats.heartbeatEarlier}"/></span>
                    <span class="ev-hb-pct">0%</span>
                </div>
            </div>

            <hr class="ev-panel-divider" />

            <div class="ev-sub-heading"><spring:message code="home.connectedJson" text="Conexões WebSocket / JSON"/></div>
            <div class="ev-proto-grid">
                <div class="ev-proto-chip">
                    <span class="ev-proto-label">OCPP 1.6</span>
                    <span class="ev-proto-value"><c:out value="${stats.numOcpp16JChargeBoxes}"/></span>
                </div>
                <div class="ev-proto-chip">
                    <span class="ev-proto-label">OCPP 1.5</span>
                    <span class="ev-proto-value"><c:out value="${stats.numOcpp15JChargeBoxes}"/></span>
                </div>
                <div class="ev-proto-chip">
                    <span class="ev-proto-label">OCPP 1.2</span>
                    <span class="ev-proto-value"><c:out value="${stats.numOcpp12JChargeBoxes}"/></span>
                </div>
            </div>
        </div>
    </div>

    <div class="ev-qa-section-title"><spring:message code="home.quickActions" text="Acesso Rápido Operacional"/></div>
    <div class="ev-qa-grid">
        <a class="ev-qa-card" href="${ctxPath}/manager/operations/v1.6">
            <span class="ev-qa-icon" aria-hidden="true">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="4 17 10 11 4 5"/><line x1="12" y1="19" x2="20" y2="19"/></svg>
            </span>
            <span>
                <span class="ev-qa-title"><spring:message code="home.qa.opsTitle" text="Operações OCPP v1.6"/></span>
                <span class="ev-qa-desc"><spring:message code="home.qa.opsDesc" text="Comandos remotos, reinicialização e configuração"/></span>
            </span>
        </a>
        <a class="ev-qa-card" href="${ctxPath}/manager/commercial">
            <span class="ev-qa-icon" aria-hidden="true">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 3v18h18"/><path d="m19 9-5 5-4-4-3 3"/></svg>
            </span>
            <span>
                <span class="ev-qa-title"><spring:message code="home.qa.commercialTitle" text="Painel Comercial"/></span>
                <span class="ev-qa-desc"><spring:message code="home.qa.commercialDesc" text="Tarifas, carteiras, locais e conciliação diária"/></span>
            </span>
        </a>
        <a class="ev-qa-card" href="${ctxPath}/manager/log">
            <span class="ev-qa-icon" aria-hidden="true">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/><line x1="16" y1="13" x2="8" y2="13"/><line x1="16" y1="17" x2="8" y2="17"/></svg>
            </span>
            <span>
                <span class="ev-qa-title"><spring:message code="home.qa.logsTitle" text="Logs do Sistema"/></span>
                <span class="ev-qa-desc"><spring:message code="home.qa.logsDesc" text="Diagnóstico e monitoramento de eventos do servidor"/></span>
            </span>
        </a>
        <a class="ev-qa-card" href="${ctxPath}/manager/settings">
            <span class="ev-qa-icon" aria-hidden="true">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 0 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 0 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 0 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 0 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 0 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 0 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 0 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 0 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"/></svg>
            </span>
            <span>
                <span class="ev-qa-title"><spring:message code="home.qa.settingsTitle" text="Configurações"/></span>
                <span class="ev-qa-desc"><spring:message code="home.qa.settingsDesc" text="Intervalo de heartbeat, cache local e alertas"/></span>
            </span>
        </a>
    </div>
</div>
<%@ include file="00-footer.jsp" %>
