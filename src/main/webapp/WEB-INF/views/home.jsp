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
<%@ include file="00-header.jsp" %>
<div class="content">
<div class="tileWrapper">
	<a class="tileRow1" href="${ctxPath}/manager/chargepoints">
		<spring:message code="home.numChargePoints" htmlEscape="false" text="Total de<br>Estações de Recarga"/>
		<span class="base formatNumber">${stats.numChargeBoxes}</span>
	</a>
	<a class="tileRow1" href="${ctxPath}/manager/ocppTags">
		<spring:message code="home.numOcppTags" htmlEscape="false" text="Total de<br>Tags OCPP / RFID"/>
		<span class="base formatNumber">${stats.numOcppTags}</span>
	</a>
	<a class="tileRow1" href="${ctxPath}/manager/users">
		<spring:message code="home.numUsers" htmlEscape="false" text="Total de<br>Usuários"/>
		<span class="base formatNumber">${stats.numUsers}</span>
	</a>
	<a class="tileRow1" href="${ctxPath}/manager/reservations">
		<spring:message code="home.numReservations" htmlEscape="false" text="Total de<br>Reservas Ativas"/>
		<span class="base formatNumber">${stats.numReservations}</span>
	</a>
	<a class="tileRow1" href="${ctxPath}/manager/transactions">
		<spring:message code="home.numTransactions" htmlEscape="false" text="Total de<br>Transações Ativas"/>
		<span class="base formatNumber">${stats.numTransactions}</span>
	</a>
	<a class="tileRow1" href="${ctxPath}/manager/home/ocppJsonStatus">
		<spring:message code="home.connectedJson" htmlEscape="false" text="Estações JSON<br>Conectadas"/>
		<span class="baseTable">
			<span class="baseRow">
				<span class="baseCell">OCPP 1.2 :</span>
				<span class="baseCell formatNumber">${stats.numOcpp12JChargeBoxes}</span>
			</span>
			<span class="baseRow">
				<span class="baseCell">OCPP 1.5 :</span>
				<span class="baseCell formatNumber">${stats.numOcpp15JChargeBoxes}</span>
			</span>
			<span class="baseRow">
				<span class="baseCell">OCPP 1.6 :</span>
				<span class="baseCell formatNumber">${stats.numOcpp16JChargeBoxes}</span>
			</span>
		</span>
	</a>
	<a class="tileRow1" href="${ctxPath}/manager/chargepoints">
		<spring:message code="home.heartbeats" text="Heartbeats Recebidos"/>
		<span class="baseTable">
			<span class="baseRow">
				<span class="baseCell"><spring:message code="home.today" text="Hoje :"/></span>
				<span class="baseCell formatNumber">${stats.heartbeatToday}</span>
			</span>
			<span class="baseRow">
				<span class="baseCell"><spring:message code="home.yesterday" text="Ontem :"/></span>
				<span class="baseCell formatNumber">${stats.heartbeatYesterday}</span>
			</span>
			<span class="baseRow">
				<span class="baseCell"><spring:message code="home.earlier" text="Anteriores :"/></span>
				<span class="baseCell formatNumber">${stats.heartbeatEarlier}</span>
			</span>
		</span>
	</a>
	<a class="tileRow1" href="${ctxPath}/manager/home/connectorStatus">
		<spring:message code="home.connectorStatus" text="Status dos Conectores"/>
		<span class="baseTable">
			<c:forEach items="${stats.statusCountMap}" var="it">
				<span class="baseRow">
					<span class="baseCell">${it.key} :</span>
					<span class="baseCell formatNumber">${it.value}</span>
				</span>
			</c:forEach>
		</span>
	</a>
</div></div>
<%@ include file="00-footer.jsp" %>
