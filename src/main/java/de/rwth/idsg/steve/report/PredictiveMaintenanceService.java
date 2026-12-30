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
package de.rwth.idsg.steve.report;

import org.springframework.stereotype.Service;

/**
 * Predictive charger diagnostics & maintenance ticket scoring from historical fault/offline patterns (D-25).
 */
@Service
public class PredictiveMaintenanceService {

    public enum RiskLevel {
        LOW, MEDIUM, HIGH
    }

    public record MaintenanceAssessment(String chargeBoxId, RiskLevel riskLevel, boolean openTicket, String recommendation) {
    }

    public MaintenanceAssessment evaluateStation(
            String chargeBoxId,
            int faultCountLast7Days,
            int offlineDropsLast7Days,
            int failedStartCountLast7Days) {

        int score = (faultCountLast7Days * 3) + (offlineDropsLast7Days * 2) + failedStartCountLast7Days;
        if (score >= 12) {
            return new MaintenanceAssessment(
                chargeBoxId,
                RiskLevel.HIGH,
                true,
                "Abrir chamado preventivo imediato: alta recorrência de falhas/quedas na estação " + chargeBoxId + "."
            );
        }
        if (score >= 5) {
            return new MaintenanceAssessment(
                chargeBoxId,
                RiskLevel.MEDIUM,
                false,
                "Monitorar conectividade e firmware da estação " + chargeBoxId + "."
            );
        }
        return new MaintenanceAssessment(chargeBoxId, RiskLevel.LOW, false, "Operação nominal.");
    }
}
