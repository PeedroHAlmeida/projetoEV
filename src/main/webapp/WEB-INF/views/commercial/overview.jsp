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
<%@ include file="../00-header.jsp" %>
<div class="content">
    <div class="ev-page-header" style="margin-bottom: 20px;">
        <div>
            <h1 class="ev-page-title"><spring:message code="commercial.title" text="Painel Comercial — Projeto EV"/></h1>
            <p class="ev-page-subtitle"><spring:message code="commercial.subtitle" text="Indicadores consolidados de tarifas, motoristas, carteiras, cobranças e locais ativos"/></p>
        </div>
    </div>

    <div class="commercial-grid" aria-label="<spring:message code='commercial.kpis' text='Indicadores comerciais'/>">
        <div class="commercial-card">
            <h3><spring:message code="commercial.tariffs" text="Tarifas cadastradas"/></h3>
            <div class="commercial-metric"><c:out value="${tariffCount}"/></div>
        </div>
        <div class="commercial-card">
            <h3><spring:message code="commercial.customers" text="Motoristas cadastrados"/></h3>
            <div class="commercial-metric"><c:out value="${customerCount}"/></div>
        </div>
        <div class="commercial-card">
            <h3><spring:message code="commercial.wallets" text="Carteiras pré-pagas"/></h3>
            <div class="commercial-metric"><c:out value="${walletCount}"/></div>
        </div>
        <div class="commercial-card">
            <h3><spring:message code="commercial.charges" text="Cobranças processadas"/></h3>
            <div class="commercial-metric"><c:out value="${chargeCount}"/></div>
        </div>
        <div class="commercial-card is-highlight">
            <h3><spring:message code="commercial.paymentsToday" text="Pagamentos confirmados hoje"/></h3>
            <div class="commercial-metric"><c:out value="${confirmedAmountFormatted}"/></div>
            <small class="commercial-sub">
                <c:out value="${reconciliation.totalConfirmed()}"/>&nbsp;<spring:message code="commercial.confirmed" text="confirmado(s)"/> &middot;
                <c:out value="${reconciliation.totalPending()}"/>&nbsp;<spring:message code="commercial.pending" text="pendente(s)"/>
            </small>
        </div>
    </div>

    <section><span><spring:message code="commercial.locationsTitle" text="Locais de Recarga"/></span></section>
    <div class="table-responsive">
        <table class="res">
            <thead>
            <tr>
                <th>ID</th>
                <th><spring:message code="commercial.col.name" text="Nome"/></th>
                <th><spring:message code="commercial.col.hours" text="Horário de Funcionamento"/></th>
                <th><spring:message code="commercial.col.access" text="Tipo de Acesso"/></th>
                <th><spring:message code="commercial.col.maxPower" text="Potência Máx. (kW)"/></th>
            </tr>
            </thead>
            <tbody>
            <c:forEach var="loc" items="${locations}">
                <tr>
                    <td><c:out value="${loc.locationId()}"/></td>
                    <td style="font-weight: 500;"><c:out value="${loc.name()}"/></td>
                    <td><c:out value="${loc.openingHours()}"/></td>
                    <td>
                        <c:choose>
                            <c:when test="${loc.accessType().name() == 'PUBLIC'}"><span class="ev-badge ev-badge-success"><spring:message code="commercial.access.public" text="Público"/></span></c:when>
                            <c:when test="${loc.accessType().name() == 'PRIVATE'}"><span class="ev-badge ev-badge-neutral"><spring:message code="commercial.access.private" text="Privado"/></span></c:when>
                            <c:otherwise><span class="ev-badge ev-badge-neutral"><c:out value="${loc.accessType()}"/></span></c:otherwise>
                        </c:choose>
                    </td>
                    <td style="font-family: var(--ev-font-mono);"><c:out value="${loc.maxPowerKw()}"/>&nbsp;kW</td>
                </tr>
            </c:forEach>
            <c:if test="${empty locations}">
                <tr>
                    <td colspan="5" style="color: var(--ev-ink-muted);"><spring:message code="commercial.locationsEmpty" text="Nenhum local cadastrado até o momento."/></td>
                </tr>
            </c:if>
            </tbody>
        </table>
    </div>
</div>
<%@ include file="../00-footer.jsp" %>
