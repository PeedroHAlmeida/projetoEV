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
    <section><span><spring:message code="commercial.title" text="Painel Comercial — Projeto EV"/></span></section>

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
        <div class="commercial-card">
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
                    <td><c:out value="${loc.name()}"/></td>
                    <td><c:out value="${loc.openingHours()}"/></td>
                    <td>
                        <c:choose>
                            <c:when test="${loc.accessType().name() == 'PUBLIC'}"><spring:message code="commercial.access.public" text="Público"/></c:when>
                            <c:when test="${loc.accessType().name() == 'PRIVATE'}"><spring:message code="commercial.access.private" text="Privado"/></c:when>
                            <c:otherwise><c:out value="${loc.accessType()}"/></c:otherwise>
                        </c:choose>
                    </td>
                    <td><c:out value="${loc.maxPowerKw()}"/></td>
                </tr>
            </c:forEach>
            <c:if test="${empty locations}">
                <tr>
                    <td colspan="5"><spring:message code="commercial.locationsEmpty" text="Nenhum local cadastrado até o momento."/></td>
                </tr>
            </c:if>
            </tbody>
        </table>
    </div>
</div>
<%@ include file="../00-footer.jsp" %>
