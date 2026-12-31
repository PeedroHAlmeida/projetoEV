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
<div class="ev-error-card" role="alert">
    <div class="ev-error-header">
        <span class="ev-error-icon" aria-hidden="true">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><line x1="12" y1="8" x2="12" y2="12"/><line x1="12" y1="16" x2="12.01" y2="16"/></svg>
        </span>
        <div>
            <h2 style="margin:0;font-size:17px;">
                <spring:message code="error.heading" text="Erro na operação"/>
                <c:if test="${not empty errorStatus}"> (<c:out value="${errorStatus}"/>)</c:if>
            </h2>
        </div>
    </div>

    <div class="ev-error-detail">
        <c:choose>
            <c:when test="${not empty errorMessage}"><c:out value="${errorMessage}"/></c:when>
            <c:otherwise><spring:message code="error.generic" text="Ocorreu um erro ao processar sua solicitação."/></c:otherwise>
        </c:choose>
    </div>

    <c:if test="${not empty errorRefId}">
        <div class="ev-sub-heading"><spring:message code="error.refId" text="Código de referência"/></div>
        <div class="ev-error-detail"><code><c:out value="${errorRefId}"/></code></div>
    </c:if>

    <div class="ev-page-actions">
        <a class="ev-btn ev-btn-secondary" href="javascript:window.history.back()"><spring:message code="error.goBack" text="Voltar à página anterior"/></a>
        <a class="ev-btn ev-btn-primary" href="${ctxPath}/manager/home"><spring:message code="nav.home" text="Início"/></a>
    </div>
</div>
<%@ include file="00-footer.jsp" %>
