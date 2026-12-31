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
            <div class="ev-log-toolbar">
                <div class="ev-log-search-group">
                    <input id="log-filter" type="search"
                           placeholder="<spring:message code='log.filterPlaceholder' text='Filtrar linhas do log...'/>" />
                    <span id="log-line-count" class="ev-log-count"
                          data-label="<spring:message code='log.linesShown' text='linhas exibidas'/>"></span>
                </div>
                <div class="ev-page-actions">
                    <a class="ev-btn ev-btn-secondary" href="${ctxPath}/manager/log">
                        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><polyline points="23 4 23 10 17 10"/><path d="M20.49 15a9 9 0 1 1-2.12-9.36L23 10"/></svg>
                        <span><spring:message code="log.refresh" text="Atualizar"/></span>
                    </a>
                    <a class="ev-btn ev-btn-primary" href="${ctxPath}/manager/log/raw" target="_blank">
                        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="7 10 12 15 17 10"/><line x1="12" y1="15" x2="12" y2="3"/></svg>
                        <span><spring:message code="log.downloadRaw" text="Abrir log completo (.txt)"/></span>
                    </a>
                </div>
            </div>

            <div class="ev-log-shell">
                <div class="ev-log-shell-bar">
                    <span><strong><spring:message code="log.fileLabel" text="Arquivo de log:"/></strong>&nbsp;<c:out value="${logFilePath}"/></span>
                    <span><spring:message code="log.tailHint" text="Exibindo as últimas 500 linhas."/></span>
                </div>
                <pre id="log-viewer" class="ev-log-pre"><c:out value="${logLines}"/></pre>
            </div>
            <script type="text/javascript">
                (function () {
                    var input = document.getElementById('log-filter');
                    var pre = document.getElementById('log-viewer');
                    var countEl = document.getElementById('log-line-count');
                    if (!input || !pre) return;
                    var originalLines = pre.textContent.split('\n');
                    var label = countEl ? (countEl.getAttribute('data-label') || '') : '';
                    function updateCount(n) {
                        if (countEl) countEl.textContent = n + ' ' + label;
                    }
                    updateCount(originalLines.length);
                    input.addEventListener('input', function () {
                        var q = input.value.trim().toLowerCase();
                        var filtered = q
                            ? originalLines.filter(function (l) { return l.toLowerCase().indexOf(q) !== -1; })
                            : originalLines;
                        pre.textContent = filtered.join('\n');
                        updateCount(filtered.length);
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
