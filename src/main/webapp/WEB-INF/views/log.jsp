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
<div class="content">
    <section><span><spring:message code="log.title" text="Logs do Sistema"/></span></section>

    <c:choose>
        <c:when test="${logAvailable}">
            <div class="info">
                <strong><spring:message code="log.fileLabel" text="Arquivo de log:"/></strong>
                <c:out value="${logFilePath}"/>
                — <spring:message code="log.tailHint" text="Exibindo as últimas 500 linhas."/>
            </div>
            <div style="display:flex;gap:8px;align-items:center;margin-bottom:10px;flex-wrap:wrap;">
                <input id="log-filter" type="text" style="width:280px;"
                       placeholder="<spring:message code='log.filterPlaceholder' text='Filtrar linhas do log...'/>" />
                <a class="blueSubmit" style="display:inline-block;padding:5px 12px;background:#397079;color:#fff;text-decoration:none;border-radius:3px;"
                   href="${ctxPath}/manager/log"><spring:message code="log.refresh" text="Atualizar"/></a>
                <a style="display:inline-block;padding:5px 12px;background:#397ac2;color:#fff;text-decoration:none;border-radius:3px;"
                   href="${ctxPath}/manager/log/raw" target="_blank"><spring:message code="log.downloadRaw" text="Abrir log completo (.txt)"/></a>
            </div>
            <pre id="log-viewer" style="background:#0f172a;color:#e2e8f0;padding:12px;border-radius:4px;max-height:540px;overflow:auto;font-family:Consolas,monospace;font-size:11px;line-height:1.45;white-space:pre-wrap;word-break:break-word;"><c:out value="${logLines}"/></pre>
            <script type="text/javascript">
                (function () {
                    var input = document.getElementById('log-filter');
                    var pre = document.getElementById('log-viewer');
                    if (!input || !pre) return;
                    var originalLines = pre.textContent.split('\n');
                    input.addEventListener('input', function () {
                        var q = input.value.trim().toLowerCase();
                        pre.textContent = q
                            ? originalLines.filter(function (l) { return l.toLowerCase().indexOf(q) !== -1; }).join('\n')
                            : originalLines.join('\n');
                    });
                })();
            </script>
        </c:when>
        <c:otherwise>
            <div class="info">
                <spring:message code="log.stdoutNotice"
                    text="Os logs não estão disponíveis nesta tela porque o servidor está configurado para gravar diretamente no console/stdout (padrão em containers)."/>
            </div>
        </c:otherwise>
    </c:choose>
</div>
<%@ include file="00-footer.jsp" %>
