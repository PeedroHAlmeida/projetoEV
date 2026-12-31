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

import de.rwth.idsg.steve.SteveException;
import de.rwth.idsg.steve.service.RemoteChargingCommands;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Customer-facing charging orchestration service (C-06).
 *
 * <p>Validates wallet balance and delegates remote OCPP commands through {@link RemoteChargingCommands}.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerChargingService {

    public static final BigDecimal DEFAULT_MIN_START_BALANCE = new BigDecimal("5.00");

    private final WalletService walletService;
    private final RemoteChargingCommands remoteChargingCommands;
    private final DSLContext dsl;

    public record SessionHandle(UUID commandTaskUuid, String chargeBoxId, int connectorId, String status) {
    }

    public record LiveSession(
        int transactionPk,
        String chargeBoxId,
        int connectorId,
        String idTag,
        Instant startedAt
    ) {
    }

    public SessionHandle requestStart(long customerId, String chargeBoxId, int connectorId) {
        if (chargeBoxId == null || chargeBoxId.isBlank()) {
            throw new SteveException.BadRequest("Informe o identificador da estação de recarga.");
        }
        if (connectorId < 1) {
            throw new SteveException.BadRequest("O número do conector deve ser maior ou igual a 1.");
        }
        if (!walletService.hasSufficientBalance(customerId, DEFAULT_MIN_START_BALANCE)) {
            throw new SteveException.BadRequest(
                "Saldo insuficiente na carteira. Adicione créditos para iniciar a recarga."
            );
        }
        String idTag = resolvePrimaryIdTag(customerId);
        UUID taskUuid = remoteChargingCommands.startRemote(chargeBoxId, connectorId, idTag);
        log.info("Customer requested remote start: customerId={} chargeBoxId={} connectorId={} taskUuid={}",
            customerId, chargeBoxId, connectorId, taskUuid);
        return new SessionHandle(taskUuid, chargeBoxId, connectorId, "PENDING");
    }

    public UUID requestStop(long customerId, int transactionId) {
        Record rec = dsl.fetchOne(
            "SELECT ts.transaction_pk, e.charge_box_id "
                + "FROM transaction_start ts "
                + "JOIN evse e ON e.evse_pk = ts.evse_pk "
                + "JOIN ocpp_tag ot ON ot.id_tag = ts.id_tag "
                + "JOIN user_ocpp_tag uot ON uot.ocpp_tag_pk = ot.ocpp_tag_pk "
                + "JOIN customer_account ca ON ca.user_pk = uot.user_pk "
                + "WHERE ts.transaction_pk = ? AND ca.customer_id = ? LIMIT 1",
            transactionId,
            customerId
        );
        if (rec == null) {
            throw new SteveException.NotFound("Sessão de recarga não encontrada para esta conta.");
        }
        String chargeBoxId = rec.get("charge_box_id", String.class);
        UUID taskUuid = remoteChargingCommands.stopRemote(chargeBoxId, transactionId);
        log.info("Customer requested remote stop: customerId={} transactionPk={} taskUuid={}",
            customerId, transactionId, taskUuid);
        return taskUuid;
    }

    public Optional<LiveSession> current(long customerId) {
        Record rec = dsl.fetchOne(
            "SELECT ts.transaction_pk, e.charge_box_id, e.evse_id AS connector_id, ts.id_tag, ts.start_timestamp "
                + "FROM transaction_start ts "
                + "JOIN evse e ON e.evse_pk = ts.evse_pk "
                + "LEFT JOIN transaction_stop st ON st.transaction_pk = ts.transaction_pk "
                + "JOIN ocpp_tag ot ON ot.id_tag = ts.id_tag "
                + "JOIN user_ocpp_tag uot ON uot.ocpp_tag_pk = ot.ocpp_tag_pk "
                + "JOIN customer_account ca ON ca.user_pk = uot.user_pk "
                + "WHERE ca.customer_id = ? AND st.transaction_pk IS NULL "
                + "ORDER BY ts.start_timestamp DESC LIMIT 1",
            customerId
        );
        if (rec == null) {
            return Optional.empty();
        }
        Timestamp ts = rec.get("start_timestamp", Timestamp.class);
        return Optional.of(new LiveSession(
            rec.get("transaction_pk", Integer.class),
            rec.get("charge_box_id", String.class),
            rec.get("connector_id", Integer.class),
            rec.get("id_tag", String.class),
            ts == null ? Instant.EPOCH : ts.toInstant()
        ));
    }

    private String resolvePrimaryIdTag(long customerId) {
        Record rec = dsl.fetchOne(
            "SELECT ot.id_tag "
                + "FROM customer_account ca "
                + "JOIN user_ocpp_tag uot ON uot.user_pk = ca.user_pk "
                + "JOIN ocpp_tag ot ON ot.ocpp_tag_pk = uot.ocpp_tag_pk "
                + "WHERE ca.customer_id = ? AND ca.active = TRUE LIMIT 1",
            customerId
        );
        if (rec == null || rec.get("id_tag", String.class) == null) {
            throw new SteveException.BadRequest(
                "Sua conta ainda não possui uma tag de recarga vinculada."
            );
        }
        return rec.get("id_tag", String.class);
    }
}
