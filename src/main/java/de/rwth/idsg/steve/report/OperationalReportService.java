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

import de.rwth.idsg.steve.SteveException;
import de.rwth.idsg.steve.tenant.TenantContext;
import jooq.steve.db.tables.ChargingSessionCharge;
import lombok.RequiredArgsConstructor;
import org.joda.time.DateTime;
import org.joda.time.DateTimeZone;
import org.jooq.DSLContext;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static jooq.steve.db.Tables.CHARGE_BOX_LOCATION;
import static jooq.steve.db.Tables.CHARGING_SESSION_CHARGE;
import static jooq.steve.db.Tables.EVSE;
import static jooq.steve.db.Tables.LOCATION;
import static jooq.steve.db.Tables.TRANSACTION_ENERGY;
import static jooq.steve.db.Tables.TRANSACTION_START;
import static org.jooq.impl.DSL.count;
import static org.jooq.impl.DSL.max;
import static org.jooq.impl.DSL.select;
import static org.jooq.impl.DSL.sum;

/**
 * Read-only operational and financial reporting service (D-09 / AF-007).
 * Includes period range validation (max 366 days), SQL date + tenant filtering,
 * latest-revision deduplication, and CSV/Excel Formula Injection protection.
 */
@Service
@RequiredArgsConstructor
public class OperationalReportService {

    public static final int MAX_RANGE_DAYS = 366;
    private static final BigDecimal WH_PER_KWH = new BigDecimal("1000");

    private final DSLContext ctx;

    public List<LocationSummaryRow> summarizeByLocation(Instant from, Instant to) {
        validateRange(from, to);

        long tenantId = TenantContext.getTenantId();
        DateTime fromDt = new DateTime(from.toEpochMilli(), DateTimeZone.UTC);
        DateTime toDt = new DateTime(to.toEpochMilli(), DateTimeZone.UTC);
        ChargingSessionCharge cscLatest = CHARGING_SESSION_CHARGE.as("csc_latest");

        return ctx.select(
                LOCATION.LOCATION_ID,
                LOCATION.NAME,
                count(CHARGING_SESSION_CHARGE.CHARGE_ID).as("sessions"),
                sum(TRANSACTION_ENERGY.ENERGY_WH).as("energy_wh"),
                sum(CHARGING_SESSION_CHARGE.TOTAL_AMOUNT).as("revenue_brl")
            )
            .from(CHARGING_SESSION_CHARGE)
            .join(TRANSACTION_ENERGY).on(TRANSACTION_ENERGY.TRANSACTION_PK.eq(CHARGING_SESSION_CHARGE.TRANSACTION_PK))
            .join(TRANSACTION_START).on(TRANSACTION_START.TRANSACTION_PK.eq(CHARGING_SESSION_CHARGE.TRANSACTION_PK))
            .join(EVSE).on(EVSE.EVSE_PK.eq(TRANSACTION_START.EVSE_PK))
            .join(CHARGE_BOX_LOCATION).on(CHARGE_BOX_LOCATION.CHARGE_BOX_ID.eq(EVSE.CHARGE_BOX_ID))
            .join(LOCATION).on(LOCATION.LOCATION_ID.eq(CHARGE_BOX_LOCATION.LOCATION_ID))
            .where(CHARGING_SESSION_CHARGE.STATUS.cast(String.class).eq("CALCULATED"))
            .and(TRANSACTION_ENERGY.ENERGY_WH.isNotNull())
            .and(LOCATION.TENANT_ID.eq(tenantId))
            .and(CHARGING_SESSION_CHARGE.TENANT_ID.eq(tenantId))
            .and(TRANSACTION_START.START_TIMESTAMP.ge(fromDt))
            .and(TRANSACTION_START.START_TIMESTAMP.lt(toDt))
            .and(CHARGING_SESSION_CHARGE.REVISION.eq(
                select(max(cscLatest.REVISION))
                    .from(cscLatest)
                    .where(cscLatest.TRANSACTION_PK.eq(CHARGING_SESSION_CHARGE.TRANSACTION_PK))
            ))
            .groupBy(LOCATION.LOCATION_ID, LOCATION.NAME)
            .orderBy(LOCATION.NAME.asc())
            .fetch(r -> {
                long sessions = r.get("sessions", Long.class);
                BigDecimal energyWh = r.get("energy_wh", BigDecimal.class);
                BigDecimal energyKwh = (energyWh == null)
                    ? BigDecimal.ZERO
                    : energyWh.divide(WH_PER_KWH, 3, RoundingMode.HALF_UP);
                BigDecimal revenue = r.get("revenue_brl", BigDecimal.class);
                BigDecimal safeRevenue = revenue == null ? BigDecimal.ZERO.setScale(2) : revenue.setScale(2, RoundingMode.HALF_UP);
                BigDecimal avgTicket = sessions == 0
                    ? BigDecimal.ZERO.setScale(2)
                    : safeRevenue.divide(BigDecimal.valueOf(sessions), 2, RoundingMode.HALF_UP);

                return new LocationSummaryRow(
                    r.get(LOCATION.LOCATION_ID),
                    r.get(LOCATION.NAME),
                    sessions,
                    energyKwh,
                    safeRevenue,
                    avgTicket
                );
            });
    }

    public String toCsv(List<LocationSummaryRow> rows) {
        StringBuilder sb = new StringBuilder();
        sb.append("Local,Sessoes,Energia_kWh,Receita_BRL,Ticket_Medio_BRL\n");
        for (LocationSummaryRow row : rows) {
            sb.append(escapeCsvCell(row.locationName())).append(',')
                .append(row.sessions()).append(',')
                .append(row.totalEnergyKwh().toPlainString()).append(',')
                .append(row.totalRevenueBrl().toPlainString()).append(',')
                .append(row.averageTicketBrl().toPlainString()).append('\n');
        }
        return sb.toString();
    }

    /**
     * Prevents CSV/Excel Formula Injection by prefixing dangerous leading characters with a single quote.
     */
    public static String escapeCsvCell(String raw) {
        if (raw == null) {
            return "";
        }
        String value = raw;
        if (!value.isEmpty()) {
            char first = value.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
                value = "'" + value;
            }
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    public static void validateRange(Instant from, Instant to) {
        if (from == null || to == null) {
            throw new SteveException.BadRequest("Informe o período inicial (from) e final (to) em ISO-8601 UTC.");
        }
        if (to.isBefore(from)) {
            throw new SteveException.BadRequest("A data final deve ser igual ou posterior à data inicial.");
        }
        if (Duration.between(from, to).toDays() > MAX_RANGE_DAYS) {
            throw new SteveException.BadRequest("O período máximo de consulta é de " + MAX_RANGE_DAYS + " dias.");
        }
    }

    public record LocationSummaryRow(
        long locationId,
        String locationName,
        long sessions,
        BigDecimal totalEnergyKwh,
        BigDecimal totalRevenueBrl,
        BigDecimal averageTicketBrl
    ) {
    }
}
