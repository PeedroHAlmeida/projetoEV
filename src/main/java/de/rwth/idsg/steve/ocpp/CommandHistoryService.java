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
package de.rwth.idsg.steve.ocpp;

import de.rwth.idsg.steve.identity.CurrentUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Table;
import org.jooq.impl.DSL;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Persistent OCPP command history with automatic secret redaction (B-04).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommandHistoryService {

    private static final Table<Record> TABLE = DSL.table(DSL.name("ocpp_command_history"));
    private static final Field<String> TASK_UUID = DSL.field(DSL.name("task_uuid"), String.class);
    private static final Field<String> CHARGE_BOX_ID = DSL.field(DSL.name("charge_box_id"), String.class);
    private static final Field<String> OPERATION_NAME = DSL.field(DSL.name("operation_name"), String.class);
    private static final Field<String> ORIGIN = DSL.field(DSL.name("origin"), String.class);
    private static final Field<String> INITIATED_BY = DSL.field(DSL.name("initiated_by"), String.class);
    private static final Field<String> SANITIZED_PARAMS = DSL.field(DSL.name("sanitized_params_json"), String.class);
    private static final Field<String> STATUS = DSL.field(DSL.name("status"), String.class);
    private static final Field<String> RESPONSE_SUMMARY = DSL.field(DSL.name("response_summary"), String.class);
    private static final Field<Timestamp> COMPLETED_AT = DSL.field(DSL.name("completed_at"), Timestamp.class);

    private final DSLContext ctx;
    private final ObjectMapper objectMapper;

    public void recordDispatched(UUID taskUuid, String chargeBoxId, String operationName, String origin, Map<String, ?> rawParams) {
        String actor = CurrentUser.get()
            .map(CurrentUser.AuthenticatedPrincipal::username)
            .orElse("sistema");
        try {
            String paramsJson = objectMapper.writeValueAsString(CommandHistorySanitizer.sanitize(rawParams));
            ctx.insertInto(TABLE, TASK_UUID, CHARGE_BOX_ID, OPERATION_NAME, ORIGIN, INITIATED_BY, SANITIZED_PARAMS, STATUS)
                .values(taskUuid.toString(), chargeBoxId, operationName, origin, actor, paramsJson, "PENDING")
                .onDuplicateKeyIgnore()
                .execute();
        } catch (RuntimeException e) {
            log.warn("Failed to persist dispatched command history: taskUuid={}, chargeBoxId={}", taskUuid, chargeBoxId, e);
        }
    }

    public void recordCompleted(UUID taskUuid, String status, String responseSummary) {
        try {
            String safeSummary = responseSummary != null && responseSummary.length() > 500
                ? responseSummary.substring(0, 500)
                : responseSummary;
            ctx.update(TABLE)
                .set(STATUS, status)
                .set(RESPONSE_SUMMARY, safeSummary)
                .set(COMPLETED_AT, Timestamp.from(Instant.now()))
                .where(TASK_UUID.eq(taskUuid.toString()))
                .execute();
        } catch (RuntimeException e) {
            log.warn("Failed to update completed command history: taskUuid={}", taskUuid, e);
        }
    }
}
