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
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <link rel="icon" href="${ctxPath}/static/images/favicon.ico" type="image/x-icon" />
    <link rel="shortcut icon" href="${ctxPath}/static/images/favicon.ico" type="image/x-icon" />
    <link rel="stylesheet" type="text/css" href="${ctxPath}/static/css/style.css">
    <link rel="stylesheet" type="text/css" href="${ctxPath}/static/css/jquery-ui.min.css">
    <link rel="stylesheet" type="text/css" href="${ctxPath}/static/css/jquery-ui-timepicker-addon.min.css">
    <script type="text/javascript" src="${ctxPath}/static/js/jquery-3.7.1.min.js" ></script>
    <script type="text/javascript" src="${ctxPath}/static/js/jquery-ui.min.js" ></script>
    <script type="text/javascript" src="${ctxPath}/static/js/jquery-ui-timepicker-addon.min.js" ></script>
    <script type="text/javascript" src="${ctxPath}/static/js/script.js" ></script>
    <script type="text/javascript" src="${ctxPath}/static/js/stupidtable.min.js" ></script>
    <c:if test="${pageContext.response.locale.language == 'pt'}">
        <script type="text/javascript" src="${ctxPath}/static/js/i18n-pt-br.js" defer></script>
    </c:if>
    <title><spring:message code="app.title" text="Projeto EV — Painel Administrativo"/></title>
</head>
<body>
<div class="main">
    <div class="top-banner">
        <div class="container">
            <a href="${ctxPath}/manager/home"><img src="${ctxPath}/static/images/logo2.png" height="80"></a>
        </div>
    </div>
    <div class="top-menu">
        <div class="container">
                <ul class="navigation">
                    <li><a href="${ctxPath}/manager/home"><spring:message code="nav.home" text="INÍCIO"/></a></li>
                    <li><a href="${ctxPath}/manager/commercial"><spring:message code="nav.commercial" text="COMERCIAL"/></a></li>
                    <li><a><spring:message code="nav.dataManagement" text="GESTÃO DE DADOS"/> &raquo;</a>
                        <ul>
                            <li><a href="${ctxPath}/manager/chargepoints"><spring:message code="nav.chargepoints" text="ESTAÇÕES DE RECARGA"/></a></li>
                            <li><a href="${ctxPath}/manager/ocppTags"><spring:message code="nav.ocppTags" text="TAGS RFID / OCPP"/></a></li>
                            <li><a href="${ctxPath}/manager/users"><spring:message code="nav.users" text="MOTORISTAS / USUÁRIOS"/></a></li>
                            <li><a href="${ctxPath}/manager/chargingProfiles"><spring:message code="nav.chargingProfiles" text="PERFIS DE CARGA"/></a></li>
                            <li><a href="${ctxPath}/manager/reservations"><spring:message code="nav.reservations" text="RESERVAS"/></a></li>
                            <li><a href="${ctxPath}/manager/transactions"><spring:message code="nav.transactions" text="TRANSAÇÕES"/></a></li>
                        </ul>
                    </li>
                    <li><a><spring:message code="nav.eventsCerts" text="EVENTOS E CERTIFICADOS"/> &raquo;</a>
                        <ul>
                            <li><a href="${ctxPath}/manager/events/security"><spring:message code="nav.securityEvents" text="EVENTOS DE SEGURANÇA"/></a></li>
                            <li><a href="${ctxPath}/manager/events/status"><spring:message code="nav.statusEvents" text="EVENTOS DE STATUS"/></a></li>
                            <li><a href="${ctxPath}/manager/certificates/installed"><spring:message code="nav.installedCerts" text="CERTIFICADOS INSTALADOS"/></a></li>
                            <li><a href="${ctxPath}/manager/certificates/signed"><spring:message code="nav.signedCerts" text="CERTIFICADOS ASSINADOS"/></a></li>
                        </ul>
                    </li>
                    <li><a><spring:message code="nav.operations" text="OPERAÇÕES OCPP"/> &raquo;</a>
                        <ul>
                            <c:if test="${ocpp12Enabled}"><li><a href="${ctxPath}/manager/operations/v1.2">OCPP v1.2</a></li></c:if>
                            <c:if test="${ocpp15Enabled}"><li><a href="${ctxPath}/manager/operations/v1.5">OCPP v1.5</a></li></c:if>
                            <c:if test="${ocpp16Enabled}"><li><a href="${ctxPath}/manager/operations/v1.6">OCPP v1.6</a></li></c:if>
                            <li><a href="${ctxPath}/manager/operations/tasks"><spring:message code="nav.tasks" text="Tarefas"/></a></li>
                        </ul>
                    </li>
                    <li><a href="${ctxPath}/manager/settings"><spring:message code="nav.settings" text="CONFIGURAÇÕES"/></a></li>
                    <li><a href="${ctxPath}/manager/log"><spring:message code="nav.log" text="LOGS"/></a></li>
                    <li><a href="${ctxPath}/manager/about"><spring:message code="nav.about" text="SOBRE"/></a></li>
                    <li><a href="${ctxPath}/manager/swagger-ui/index.html"><spring:message code="nav.apis" text="APIs"/></a></li>
                    <li><a><spring:message code="nav.lang" text="IDIOMA"/> &raquo;</a>
                        <ul>
                            <li><a href="?lang=pt-BR">Português (BR)</a></li>
                            <li><a href="?lang=en">English (EN)</a></li>
                        </ul>
                    </li>
                    <li><a href="${ctxPath}/manager/signout"><spring:message code="nav.signout" text="SAIR"/></a></li>
                </ul>
            </div>
        </div>
    <div class="main-wrapper">
