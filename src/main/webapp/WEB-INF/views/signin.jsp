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

<%@ include file="00-context.jsp" %>

<!DOCTYPE html>
<html lang="${pageContext.response.locale.toLanguageTag()}">
<head>
	<link rel="icon" href="${ctxPath}/static/images/favicon.ico" type="image/x-icon" />
	<link rel="shortcut icon" href="${ctxPath}/static/images/favicon.ico" type="image/x-icon" />
	<link rel="stylesheet" type="text/css" href="${ctxPath}/static/css/style.css">
	<title><spring:message code="app.title" text="Projeto EV — Painel Administrativo"/></title>
</head>
<body>
<div class="main">
<div class="top-banner"><div class="container"><a href="${ctxPath}/manager/home"><img src="${ctxPath}/static/images/logo2.png" height="80"></a></div></div>
<div class="top-menu">
    <div class="container">
        <ul class="navigation">
            <li><a href="?lang=pt-BR">Português (BR)</a></li>
            <li><a href="?lang=en">English (EN)</a></li>
        </ul>
    </div>
</div>
<div class="main-wrapper">
    <c:if test="${param.error != null}">
        <div class="error"><spring:message code="auth.signin.error" text="Usuário ou senha incorretos."/></div>
    </c:if>
    <div class="content">
        <section><span><spring:message code="auth.signin.title" text="Entrar no Painel"/></span></section>
        <form method="POST" action="${ctxPath}/manager/signin">
            <table class="userInput">
                <tr><td><spring:message code="auth.signin.username" text="Usuário"/>:</td><td><input type="text" name="username" id="username" required /></td></tr>
                <tr><td><spring:message code="auth.signin.password" text="Senha"/>:</td><td><input type="password" name="password" id="password" required /></td></tr>
                <tr><td></td><td id="add_space"><input type="submit" value="<spring:message code='auth.signin.submit' text='Entrar'/>"></td></tr>
            </table>
            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
        </form>
    </div>
<%@ include file="00-footer.jsp" %>
