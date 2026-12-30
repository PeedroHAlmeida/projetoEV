/*
 * SteVe - SteckdosenVerwaltung - https://github.com/steve-community/steve
 * Copyright (C) 2013-2026 SteVe Community Team
 * All Rights Reserved.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package de.rwth.idsg.steve.notification.channel;

import org.springframework.stereotype.Service;

/**
 * pt-BR operational alert and driver notification message templates (D-16).
 */
@Service
public class OperationalAlertService {

    public String stationOfflineAlert(String chargeBoxId, String reason) {
        return "Alerta Operacional: a estação " + chargeBoxId + " ficou offline ("
            + (reason == null ? "sem heartbeat" : reason) + ").";
    }

    public String connectorFaultedAlert(String chargeBoxId, int connectorId, String errorCode) {
        return "Alerta de Falha: estação " + chargeBoxId + ", conector " + connectorId
            + " reportou erro " + (errorCode == null ? "desconhecido" : errorCode) + ".";
    }

    public String certificateExpiringAlert(String chargeBoxId, long daysRemaining) {
        return "Alerta PKI: o certificado da estação " + chargeBoxId + " vence em " + daysRemaining + " dia(s).";
    }

    public String chargingFinishedDriverMessage(int transactionPk, String totalBrl) {
        return "Recarga #" + transactionPk + " concluída! Valor total: R$ " + totalBrl
            + ". Confira seu recibo no aplicativo Projeto EV.";
    }
}
