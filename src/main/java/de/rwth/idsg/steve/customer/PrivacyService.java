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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * LGPD data subject privacy controls: consent tracking, data export, anonymization/erasure
 * (preserving legally required financial/fiscal records), and PII log masking (C-08).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PrivacyService {

    private final DSLContext dsl;
    private final WalletService walletService;

    @Transactional
    public void recordConsent(long customerId, String termsVersion, String legalBasis) {
        if (termsVersion == null || termsVersion.isBlank()) {
            throw new SteveException.BadRequest("Versão dos termos obrigatória.");
        }
        String basis = (legalBasis == null || legalBasis.isBlank()) ? "CONSENT" : legalBasis.trim();
        dsl.execute(
            "INSERT INTO customer_consent (customer_id, terms_version, legal_basis) VALUES (?, ?, ?)",
            customerId,
            termsVersion.trim(),
            basis
        );
        log.info("Recorded LGPD consent customerId={} termsVersion={} basis={}", customerId, termsVersion, basis);
    }

    @Transactional
    public Map<String, Object> exportCustomerData(long customerId) {
        Record account = dsl.fetchOne(
            "SELECT customer_id, email, email_verified, active, created_at FROM customer_account WHERE customer_id = ?",
            customerId
        );
        if (account == null) {
            throw new SteveException.NotFound("Conta de titular não encontrada.");
        }

        List<Map<String, Object>> consents = dsl.fetch(
            "SELECT terms_version, legal_basis, accepted_at, revoked_at "
                + "FROM customer_consent WHERE customer_id = ? ORDER BY accepted_at DESC",
            customerId
        ).map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("termsVersion", r.get("terms_version", String.class));
            m.put("legalBasis", r.get("legal_basis", String.class));
            m.put("acceptedAt", String.valueOf(r.get("accepted_at")));
            return m;
        });

        dsl.execute(
            "INSERT INTO privacy_request (customer_id, request_type, status, completed_at) "
                + "VALUES (?, 'EXPORT', 'COMPLETED', CURRENT_TIMESTAMP(6))",
            customerId
        );

        Map<String, Object> export = new LinkedHashMap<>();
        export.put("exportedAt", Instant.now().toString());
        export.put("customerId", customerId);
        export.put("email", account.get("email", String.class));
        export.put("emailVerified", account.get("email_verified", Boolean.class));
        export.put("active", account.get("active", Boolean.class));
        export.put("walletBalanceBrl", walletService.getBalance(customerId).toPlainString());
        // AF-014: Export complete ledger history without arbitrary 200-row cap
        export.put("walletEntries", walletService.listAllEntries(customerId));
        export.put("consents", consents);

        log.info("Exported LGPD data package for customerId={}", customerId);
        return export;
    }

    /**
     * Anonymizes customer PII and revokes active tokens while preserving financial ledger entries
     * required for fiscal/accounting retention.
     */
    @Transactional
    public void anonymizeCustomer(long customerId) {
        Record account = dsl.fetchOne(
            "SELECT customer_id, user_pk FROM customer_account WHERE customer_id = ?",
            customerId
        );
        if (account == null) {
            throw new SteveException.NotFound("Conta de titular não encontrada.");
        }

        String anonymizedEmail = "anon-" + customerId + "@deleted.local";
        dsl.execute(
            "UPDATE customer_account SET email = ?, password_hash = 'ANONYMIZED', "
                + "email_verified = FALSE, active = FALSE WHERE customer_id = ?",
            anonymizedEmail,
            customerId
        );
        dsl.execute(
            "UPDATE customer_refresh_token SET revoked = TRUE, revoked_at = CURRENT_TIMESTAMP(6) "
                + "WHERE customer_id = ? AND revoked = FALSE",
            customerId
        );
        // AF-015: Consume any pending verification/reset tokens so old email links cannot reactivate account
        dsl.execute(
            "UPDATE customer_verification_token SET consumed = TRUE, consumed_at = CURRENT_TIMESTAMP(6) "
                + "WHERE customer_id = ? AND consumed = FALSE",
            customerId
        );

        Integer userPk = account.get("user_pk", Integer.class);
        if (userPk != null) {
            dsl.execute(
                "UPDATE `user` SET first_name = 'Anonimizado', last_name = '', phone = NULL, e_mail = NULL, "
                    + "birth_day = NULL, sex = NULL, note = 'LGPD anonymized' WHERE user_pk = ?",
                userPk
            );
            // AF-015: Block OCPP tags linked exclusively to the anonymized driver so physical/remote charging stops
            dsl.execute(
                "UPDATE ocpp_tag ot "
                    + "JOIN user_ocpp_tag uot ON uot.ocpp_tag_pk = ot.ocpp_tag_pk "
                    + "SET ot.max_active_transaction_count = 0 "
                    + "WHERE uot.user_pk = ?",
                userPk
            );
        }

        dsl.execute(
            "INSERT INTO privacy_request (customer_id, request_type, status, completed_at) "
                + "VALUES (?, 'ERASURE', 'COMPLETED', CURRENT_TIMESTAMP(6))",
            customerId
        );
        log.info("Completed LGPD anonymization for customerId={} (financial ledger preserved)", customerId);
    }

    public static String maskEmail(String email) {
        if (email == null || !email.contains("@")) {
            return "***";
        }
        int at = email.indexOf('@');
        if (at <= 1) {
            return "***" + email.substring(at);
        }
        return email.charAt(0) + "***" + email.substring(at);
    }

    public static String maskPhone(String phone) {
        if (phone == null || phone.length() < 4) {
            return "***";
        }
        return "***" + phone.substring(phone.length() - 4);
    }
}
