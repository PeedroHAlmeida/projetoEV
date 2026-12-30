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
<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="pt-BR">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Painel Comercial — Projeto EV</title>
    <style>
        :root { --bg: #0f172a; --card: #1e293b; --text: #f8fafc; --muted: #94a3b8; --accent: #10b981; --border: #334155; }
        body { font-family: system-ui, -apple-system, sans-serif; background: var(--bg); color: var(--text); margin: 0; padding: 1.5rem; line-height: 1.5; }
        header { display: flex; flex-wrap: wrap; justify-content: space-between; align-items: center; border-bottom: 1px solid var(--border); padding-bottom: 1rem; margin-bottom: 1.5rem; }
        h1 { margin: 0; font-size: 1.5rem; }
        nav a { color: var(--accent); text-decoration: none; margin-left: 1rem; font-weight: 600; }
        nav a:focus, nav a:hover { text-decoration: underline; }
        .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 1rem; margin-bottom: 2rem; }
        .card { background: var(--card); border: 1px solid var(--border); border-radius: 0.75rem; padding: 1.25rem; }
        .card h2 { margin: 0 0 0.5rem; font-size: 0.95rem; color: var(--muted); font-weight: 600; }
        .metric { font-size: 1.75rem; font-weight: 700; color: var(--accent); }
        table { width: 100%; border-collapse: collapse; background: var(--card); border-radius: 0.75rem; overflow: hidden; }
        th, td { text-align: left; padding: 0.75rem 1rem; border-bottom: 1px solid var(--border); }
        th { color: var(--muted); font-size: 0.85rem; text-transform: uppercase; }
    </style>
</head>
<body>
<header>
    <h1>Painel Comercial — Projeto EV</h1>
    <nav aria-label="Navegação do painel">
        <a href="${pageContext.request.contextPath}/manager/home">Início OCPP</a>
        <a href="${pageContext.request.contextPath}/manager/chargepoints">Estações</a>
        <a href="${pageContext.request.contextPath}/manager/transactions">Transações</a>
        <a href="${pageContext.request.contextPath}/manager/commercial">Comercial</a>
    </nav>
</header>

<main>
    <section aria-label="Indicadores comerciais" class="grid">
        <article class="card">
            <h2>Tarifas cadastradas</h2>
            <div class="metric"><c:out value="${tariffCount}"/></div>
        </article>
        <article class="card">
            <h2>Motoristas cadastrados</h2>
            <div class="metric"><c:out value="${customerCount}"/></div>
        </article>
        <article class="card">
            <h2>Carteiras pré-pagas</h2>
            <div class="metric"><c:out value="${walletCount}"/></div>
        </article>
        <article class="card">
            <h2>Cobranças processadas</h2>
            <div class="metric"><c:out value="${chargeCount}"/></div>
        </article>
        <article class="card">
            <h2>Pagamentos confirmados hoje</h2>
            <div class="metric">R$ <c:out value="${reconciliation.confirmedAmountBrl()}"/></div>
            <small><c:out value="${reconciliation.totalConfirmed()}"/> confirmados · <c:out value="${reconciliation.totalPending()}"/> pendentes</small>
        </article>
    </section>

    <section aria-label="Locais de recarga">
        <h2>Locais de Recarga</h2>
        <table>
            <thead>
            <tr>
                <th>ID</th>
                <th>Nome</th>
                <th>Cidade / UF</th>
                <th>Acesso</th>
                <th>Potência Máx. (kW)</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach var="loc" items="${locations}">
                <tr>
                    <td><c:out value="${loc.locationId()}"/></td>
                    <td><c:out value="${loc.name()}"/></td>
                    <td><c:out value="${loc.city()}"/> / <c:out value="${loc.state()}"/></td>
                    <td><c:out value="${loc.accessType()}"/></td>
                    <td><c:out value="${loc.maxPowerKw()}"/></td>
                </tr>
            </c:forEach>
            <c:if test="${empty locations}">
                <tr>
                    <td colspan="5">Nenhum local cadastrado até o momento.</td>
                </tr>
            </c:if>
            </tbody>
        </table>
    </section>
</main>
</body>
</html>
