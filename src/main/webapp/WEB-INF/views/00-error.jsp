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
<div class="error">
    <h3><spring:message code="error.heading" text="Erro:"/></h3>
    <p><c:out value="${exception}"/></p>
    <c:if test="${not empty exception.cause}">
        <h3><spring:message code="error.reason" text="Motivo:"/></h3>
        <p><c:out value="${exception.cause}"/></p>
    </c:if>
    <br>
    <p>
        <spring:message code="error.youCan" text="Você pode"/>
        <a href="javascript:window.history.back()"><spring:message code="error.goBack" text="voltar à página anterior"/></a>
        <spring:message code="error.orMoreDetail" text="ou, para mais detalhes,"/>
        <a href="${ctxPath}/manager/log"><spring:message code="error.viewLog" text="visualizar os logs"/></a>.
    </p>
</div>
<%@ include file="00-footer.jsp" %>
