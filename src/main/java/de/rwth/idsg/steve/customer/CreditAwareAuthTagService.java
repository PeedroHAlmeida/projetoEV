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

import de.rwth.idsg.steve.service.AuthTagService;
import de.rwth.idsg.steve.service.AuthTagServiceLocal;
import de.rwth.idsg.steve.service.dto.AuthTagContext;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import ocpp.cs._2015._10.AuthorizationStatus;
import ocpp.cs._2015._10.IdTagInfo;
import org.jetbrains.annotations.Nullable;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * Credit-aware {@link AuthTagService} decorator (C-06).
 *
 * <p>Disabled by default ({@code steve.billing.credit-check-enabled=false}) so existing free/unbilled
 * deployments keep {@link AuthTagServiceLocal} behavior unchanged.</p>
 */
@Slf4j
@Service
@Primary
@ConditionalOnProperty(prefix = "steve.billing", name = "credit-check-enabled", havingValue = "true")
@ConfigurationProperties(prefix = "steve.billing")
public class CreditAwareAuthTagService implements AuthTagService {

    private final AuthTagServiceLocal delegate;
    private final WalletService walletService;
    private final DSLContext dsl;

    @Getter
    @Setter
    private BigDecimal minimumStartBalanceBrl = new BigDecimal("5.00");

    public CreditAwareAuthTagService(
            AuthTagServiceLocal delegate,
            WalletService walletService,
            DSLContext dsl) {
        this.delegate = delegate;
        this.walletService = walletService;
        this.dsl = dsl;
    }

    @Override
    public IdTagInfo decideStatus(
            String idTag,
            AuthTagContext authTagContext,
            String chargeBoxId,
            @Nullable Integer connectorId) {

        IdTagInfo baseResult = delegate.decideStatus(idTag, authTagContext, chargeBoxId, connectorId);
        if (baseResult == null || baseResult.getStatus() != AuthorizationStatus.ACCEPTED) {
            return baseResult;
        }

        Long customerId = findCustomerIdByIdTag(idTag);
        if (customerId == null) {
            // Tag not linked to a commercial customer account: preserve base decision
            return baseResult;
        }

        if (!walletService.hasSufficientBalance(customerId, minimumStartBalanceBrl)) {
            log.info("Blocking OCPP authorization due to insufficient balance: customerId={} chargeBoxId={}",
                customerId, chargeBoxId);
            return new IdTagInfo()
                .withStatus(AuthorizationStatus.BLOCKED)
                .withParentIdTag(baseResult.getParentIdTag())
                .withExpiryDate(baseResult.getExpiryDate());
        }

        return baseResult;
    }

    private Long findCustomerIdByIdTag(String idTag) {
        Record rec = dsl.fetchOne(
            "SELECT ca.customer_id "
                + "FROM customer_account ca "
                + "JOIN user_ocpp_tag uot ON uot.user_pk = ca.user_pk "
                + "JOIN ocpp_tag ot ON ot.ocpp_tag_pk = uot.ocpp_tag_pk "
                + "WHERE ot.id_tag = ? AND ca.active = TRUE LIMIT 1",
            idTag
        );
        return rec == null ? null : rec.get("customer_id", Long.class);
    }
}
