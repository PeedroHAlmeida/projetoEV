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
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <link rel="icon" href="${ctxPath}/static/images/favicon.ico" type="image/x-icon" />
    <link rel="shortcut icon" href="${ctxPath}/static/images/favicon.ico" type="image/x-icon" />
    <link rel="stylesheet" type="text/css" href="${ctxPath}/static/css/style.css">
    <title><spring:message code="app.title" text="Projeto EV — Painel Administrativo"/></title>
</head>
<body class="ev-auth-page">
    <main class="ev-auth-card">
        <div class="ev-auth-brand">
            <div class="ev-auth-brand-left">
                <span class="ev-brand-mark" aria-hidden="true">
                    <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
                        <path d="M13 2 3 14h9l-1 8 10-12h-9l1-8z"/>
                    </svg>
                </span>
                <span class="ev-auth-brand-name">Projeto EV</span>
            </div>
            <div class="ev-lang-switch" role="group" aria-label="<spring:message code='nav.lang' text='Idioma'/>">
                <a href="?lang=pt-BR" class="${pageContext.response.locale.language == 'pt' ? 'is-active' : ''}">PT</a>
                <a href="?lang=en" class="${pageContext.response.locale.language != 'pt' ? 'is-active' : ''}">EN</a>
            </div>
        </div>

        <h1 class="ev-auth-heading"><spring:message code="auth.signin.title" text="Entrar no Painel"/></h1>
        <p class="ev-auth-subtitle"><spring:message code="auth.signin.subtitle" text="Plataforma de gerenciamento de recarga de veículos elétricos"/></p>

        <c:if test="${param.error != null}">
            <div class="error" role="alert"><spring:message code="auth.signin.error" text="Usuário ou senha incorretos."/></div>
        </c:if>
        <c:if test="${param.rateLimited != null}">
            <div class="error" role="alert"><spring:message code="auth.signin.rateLimited" text="Muitas tentativas de login. Aguarde 1 minuto antes de tentar novamente."/></div>
        </c:if>
        <c:if test="${param.logout != null}">
            <div class="info" role="status"><spring:message code="auth.signin.logout" text="Sessão encerrada com segurança."/></div>
        </c:if>

        <form method="POST" action="${ctxPath}/manager/signin">
            <div class="ev-field">
                <label for="username"><spring:message code="auth.signin.username" text="Usuário"/></label>
                <input type="text" name="username" id="username" autocomplete="username" required autofocus />
            </div>
            <div class="ev-field">
                <label for="password"><spring:message code="auth.signin.password" text="Senha"/></label>
                <input type="password" name="password" id="password" autocomplete="current-password" required />
            </div>
            <input type="submit" class="ev-auth-submit" value="<spring:message code='auth.signin.submit' text='Entrar'/>">
            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
        </form>
    </main>
</body>
</html>
