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
package de.rwth.idsg.steve.customer;

import org.springframework.stereotype.Service;

import java.time.Period;
import java.util.Map;

/**
 * Full LGPD governance: legal retention policy by data category, DPO contact metadata,
 * and processing registry metadata (C-16).
 */
@Service
public class LgpdComplianceService {

    public enum DataCategory {
        FINANCIAL_AND_FISCAL,
        CHARGING_TELEMETRY,
        ACCESS_AND_AUDIT_LOGS,
        MARKETING_CONSENT
    }

    public record RetentionPolicy(DataCategory category, Period retentionPeriod, String legalBasis) {
    }

    public record DpoContact(String name, String email, String channelUrl) {
    }

    public Map<DataCategory, RetentionPolicy> getRetentionSchedule() {
        return Map.of(
            DataCategory.FINANCIAL_AND_FISCAL,
            new RetentionPolicy(DataCategory.FINANCIAL_AND_FISCAL, Period.ofYears(5), "Obrigação legal/fiscal (CTN Art. 173)"),
            DataCategory.CHARGING_TELEMETRY,
            new RetentionPolicy(DataCategory.CHARGING_TELEMETRY, Period.ofYears(1), "Execução de contrato e suporte técnico"),
            DataCategory.ACCESS_AND_AUDIT_LOGS,
            new RetentionPolicy(DataCategory.ACCESS_AND_AUDIT_LOGS, Period.ofMonths(6), "Marco Civil da Internet (Art. 15)"),
            DataCategory.MARKETING_CONSENT,
            new RetentionPolicy(DataCategory.MARKETING_CONSENT, Period.ofYears(2), "Consentimento revogável do titular")
        );
    }

    public DpoContact getDpoContact() {
        return new DpoContact(
            "Encarregado de Dados (DPO) — Projeto EV",
            "dpo@projetoev.com.br",
            "/api/v1/me/privacy/export"
        );
    }
}
