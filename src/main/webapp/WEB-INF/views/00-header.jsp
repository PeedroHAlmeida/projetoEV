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
<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" trimDirectiveWhitespaces="true" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="http://www.springframework.org/tags" prefix="spring" %>
<%@ taglib uri="http://www.springframework.org/tags/form" prefix="form" %>
<%@ taglib uri="owasp.encoder.jakarta" prefix="encode" %>

<%@ include file="00-context.jsp" %>

<!DOCTYPE html>
<html lang="${pageContext.response.locale.toLanguageTag()}">
<head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <link rel="icon" href="${ctxPath}/static/images/favicon.ico" type="image/x-icon" />
    <link rel="shortcut icon" href="${ctxPath}/static/images/favicon.ico" type="image/x-icon" />
    <link rel="stylesheet" type="text/css" href="${ctxPath}/static/css/jquery-ui.min.css">
    <link rel="stylesheet" type="text/css" href="${ctxPath}/static/css/jquery-ui-timepicker-addon.min.css">
    <link rel="stylesheet" type="text/css" href="${ctxPath}/static/css/style.css">
    <script type="text/javascript" src="${ctxPath}/static/js/jquery-3.7.1.min.js"></script>
    <script type="text/javascript" src="${ctxPath}/static/js/jquery-ui.min.js"></script>
    <script type="text/javascript" src="${ctxPath}/static/js/jquery-ui-timepicker-addon.min.js"></script>
    <script type="text/javascript" src="${ctxPath}/static/js/script.js"></script>
    <script type="text/javascript" src="${ctxPath}/static/js/stupidtable.min.js"></script>
    <c:if test="${pageContext.response.locale.language == 'pt'}">
        <script type="text/javascript" src="${ctxPath}/static/js/i18n-pt-br.js" defer></script>
    </c:if>
    <script type="text/javascript" src="${ctxPath}/static/js/ui-enhance.js" defer></script>
    <title><spring:message code="app.title" text="Projeto EV — Painel Administrativo"/></title>
</head>
<body>
<div class="ev-shell">
    <aside id="ev-sidebar" class="ev-sidebar" aria-label="<spring:message code='app.title' text='Projeto EV — Painel Administrativo'/>">
        <a class="ev-sidebar-brand" href="${ctxPath}/manager/home">
            <span class="ev-brand-mark" aria-hidden="true">
                <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
                    <path d="M13 2 3 14h9l-1 8 10-12h-9l1-8z"/>
                </svg>
            </span>
            <span class="ev-brand-text">
                <span class="ev-brand-name">Projeto EV</span>
                <span class="ev-brand-tag">CSMS</span>
            </span>
        </a>

        <nav class="ev-sidebar-nav">
            <div class="ev-nav-group">
                <div class="ev-nav-group-title"><spring:message code="nav.group.overview" text="Visão Geral"/></div>
                <ul class="ev-nav-list">
                    <li>
                        <a class="ev-nav-link" href="${ctxPath}/manager/home">
                            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="3" y="3" width="7" height="9" rx="1"/><rect x="14" y="3" width="7" height="5" rx="1"/><rect x="14" y="12" width="7" height="9" rx="1"/><rect x="3" y="16" width="7" height="5" rx="1"/></svg>
                            <span class="ev-nav-label"><spring:message code="nav.home" text="Início"/></span>
                        </a>
                    </li>
                    <li>
                        <a class="ev-nav-link" href="${ctxPath}/manager/commercial">
                            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3 3v18h18"/><path d="m19 9-5 5-4-4-3 3"/></svg>
                            <span class="ev-nav-label"><spring:message code="nav.commercial" text="Comercial"/></span>
                        </a>
                    </li>
                </ul>
            </div>

            <div class="ev-nav-group">
                <div class="ev-nav-group-title"><spring:message code="nav.group.data" text="Gestão de Dados"/></div>
                <ul class="ev-nav-list">
                    <li>
                        <a class="ev-nav-link" href="${ctxPath}/manager/chargepoints">
                            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M14 13h2a2 2 0 0 1 2 2v2a2 2 0 0 0 4 0v-6.998a2 2 0 0 0-.59-1.42L18 5"/><path d="M14 21V5a2 2 0 0 0-2-2H5a2 2 0 0 0-2 2v16"/><path d="M2 21h13"/><path d="M3 9h11"/></svg>
                            <span class="ev-nav-label"><spring:message code="nav.chargepoints" text="Estações de Recarga"/></span>
                        </a>
                    </li>
                    <li>
                        <a class="ev-nav-link" href="${ctxPath}/manager/ocppTags">
                            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="2" y="5" width="20" height="14" rx="2"/><line x1="2" y1="10" x2="22" y2="10"/></svg>
                            <span class="ev-nav-label"><spring:message code="nav.ocppTags" text="Tags RFID / OCPP"/></span>
                        </a>
                    </li>
                    <li>
                        <a class="ev-nav-link" href="${ctxPath}/manager/users">
                            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M22 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/></svg>
                            <span class="ev-nav-label"><spring:message code="nav.users" text="Motoristas / Usuários"/></span>
                        </a>
                    </li>
                    <li>
                        <a class="ev-nav-link" href="${ctxPath}/manager/chargingProfiles">
                            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 20V10"/><path d="M18 20V4"/><path d="M6 20v-4"/></svg>
                            <span class="ev-nav-label"><spring:message code="nav.chargingProfiles" text="Perfis de Carga"/></span>
                        </a>
                    </li>
                    <li>
                        <a class="ev-nav-link" href="${ctxPath}/manager/reservations">
                            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="3" y="4" width="18" height="18" rx="2"/><line x1="16" y1="2" x2="16" y2="6"/><line x1="8" y1="2" x2="8" y2="6"/><line x1="3" y1="10" x2="21" y2="10"/></svg>
                            <span class="ev-nav-label"><spring:message code="nav.reservations" text="Reservas"/></span>
                        </a>
                    </li>
                    <li>
                        <a class="ev-nav-link" href="${ctxPath}/manager/transactions">
                            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><polyline points="22 12 18 12 15 21 9 3 6 12 2 12"/></svg>
                            <span class="ev-nav-label"><spring:message code="nav.transactions" text="Transações"/></span>
                        </a>
                    </li>
                </ul>
            </div>

            <div class="ev-nav-group">
                <div class="ev-nav-group-title"><spring:message code="nav.group.operations" text="Operações OCPP"/></div>
                <ul class="ev-nav-list">
                    <c:if test="${ocpp16Enabled}">
                        <li>
                            <a class="ev-nav-link" href="${ctxPath}/manager/operations/v1.6">
                                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><polyline points="4 17 10 11 4 5"/><line x1="12" y1="19" x2="20" y2="19"/></svg>
                                <span class="ev-nav-label">OCPP v1.6</span>
                            </a>
                        </li>
                    </c:if>
                    <c:if test="${ocpp15Enabled}">
                        <li>
                            <a class="ev-nav-link" href="${ctxPath}/manager/operations/v1.5">
                                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><polyline points="4 17 10 11 4 5"/><line x1="12" y1="19" x2="20" y2="19"/></svg>
                                <span class="ev-nav-label">OCPP v1.5</span>
                            </a>
                        </li>
                    </c:if>
                    <c:if test="${ocpp12Enabled}">
                        <li>
                            <a class="ev-nav-link" href="${ctxPath}/manager/operations/v1.2">
                                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><polyline points="4 17 10 11 4 5"/><line x1="12" y1="19" x2="20" y2="19"/></svg>
                                <span class="ev-nav-label">OCPP v1.2</span>
                            </a>
                        </li>
                    </c:if>
                    <li>
                        <a class="ev-nav-link" href="${ctxPath}/manager/operations/tasks">
                            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M9 11l3 3L22 4"/><path d="M21 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11"/></svg>
                            <span class="ev-nav-label"><spring:message code="nav.tasks" text="Tarefas OCPP"/></span>
                        </a>
                    </li>
                </ul>
            </div>

            <div class="ev-nav-group">
                <div class="ev-nav-group-title"><spring:message code="nav.group.security" text="Segurança e Eventos"/></div>
                <ul class="ev-nav-list">
                    <li>
                        <a class="ev-nav-link" href="${ctxPath}/manager/events/security">
                            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/></svg>
                            <span class="ev-nav-label"><spring:message code="nav.securityEvents" text="Eventos de Segurança"/></span>
                        </a>
                    </li>
                    <li>
                        <a class="ev-nav-link" href="${ctxPath}/manager/events/status">
                            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></svg>
                            <span class="ev-nav-label"><spring:message code="nav.statusEvents" text="Eventos de Status"/></span>
                        </a>
                    </li>
                    <li>
                        <a class="ev-nav-link" href="${ctxPath}/manager/certificates/installed">
                            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="3" y="11" width="18" height="11" rx="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/></svg>
                            <span class="ev-nav-label"><spring:message code="nav.installedCerts" text="Certificados Instalados"/></span>
                        </a>
                    </li>
                    <li>
                        <a class="ev-nav-link" href="${ctxPath}/manager/certificates/signed">
                            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/><path d="m9 15 2 2 4-4"/></svg>
                            <span class="ev-nav-label"><spring:message code="nav.signedCerts" text="Certificados Assinados"/></span>
                        </a>
                    </li>
                </ul>
            </div>

            <div class="ev-nav-group">
                <div class="ev-nav-group-title"><spring:message code="nav.group.system" text="Sistema"/></div>
                <ul class="ev-nav-list">
                    <li>
                        <a class="ev-nav-link" href="${ctxPath}/manager/settings">
                            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 0 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 0 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 0 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 0 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 0 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 0 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 0 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 0 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"/></svg>
                            <span class="ev-nav-label"><spring:message code="nav.settings" text="Configurações"/></span>
                        </a>
                    </li>
                    <li>
                        <a class="ev-nav-link" href="${ctxPath}/manager/log">
                            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/><line x1="16" y1="13" x2="8" y2="13"/><line x1="16" y1="17" x2="8" y2="17"/></svg>
                            <span class="ev-nav-label"><spring:message code="nav.log" text="Logs"/></span>
                        </a>
                    </li>
                    <li>
                        <a class="ev-nav-link" href="${ctxPath}/manager/about">
                            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="10"/><line x1="12" y1="16" x2="12" y2="12"/><line x1="12" y1="8" x2="12.01" y2="8"/></svg>
                            <span class="ev-nav-label"><spring:message code="nav.about" text="Sobre"/></span>
                        </a>
                    </li>
                    <li>
                        <a class="ev-nav-link" href="${ctxPath}/manager/swagger-ui/index.html">
                            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><polyline points="16 18 22 12 16 6"/><polyline points="8 6 2 12 8 18"/></svg>
                            <span class="ev-nav-label"><spring:message code="nav.apis" text="Documentação API"/></span>
                        </a>
                    </li>
                </ul>
            </div>
        </nav>
    </aside>
    <div id="ev-sidebar-backdrop" class="ev-sidebar-backdrop" aria-hidden="true"></div>

    <div class="ev-workspace">
        <header class="ev-topbar">
            <div class="ev-topbar-left">
                <button id="ev-mobile-menu-btn" class="ev-mobile-menu-btn" type="button"
                        aria-label="<spring:message code='nav.menuToggle' text='Abrir menu de navegação'/>"
                        aria-controls="ev-sidebar" aria-expanded="false">
                    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                        <line x1="3" y1="6" x2="21" y2="6"/><line x1="3" y1="12" x2="21" y2="12"/><line x1="3" y1="18" x2="21" y2="18"/>
                    </svg>
                </button>
                <span id="ev-topbar-title" class="ev-topbar-title"><spring:message code="app.title" text="Projeto EV — Painel Administrativo"/></span>
            </div>

            <div class="ev-topbar-right">
                <div class="ev-lang-switch" role="group" aria-label="<spring:message code='nav.lang' text='Idioma'/>">
                    <a href="?lang=pt-BR" class="${pageContext.response.locale.language == 'pt' ? 'is-active' : ''}" title="Português (BR)">PT</a>
                    <a href="?lang=en" class="${pageContext.response.locale.language != 'pt' ? 'is-active' : ''}" title="English (EN)">EN</a>
                </div>
                <form method="post" action="${ctxPath}/manager/signout" class="ev-signout-form">
                    <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                    <button type="submit" class="ev-topbar-action ev-signout">
                        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                            <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><polyline points="16 17 21 12 16 7"/><line x1="21" y1="12" x2="9" y2="12"/>
                        </svg>
                        <span><spring:message code="nav.signout" text="Sair"/></span>
                    </button>
                </form>
            </div>
        </header>

        <div class="main-wrapper">
