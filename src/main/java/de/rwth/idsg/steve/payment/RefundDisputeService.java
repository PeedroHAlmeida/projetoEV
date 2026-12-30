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
package de.rwth.idsg.steve.payment;

import de.rwth.idsg.steve.SteveException;
import de.rwth.idsg.steve.audit.AuditService;
import de.rwth.idsg.steve.customer.WalletService;
import de.rwth.idsg.steve.fiscal.FiscalService;
import de.rwth.idsg.steve.identity.Roles;
import de.rwth.idsg.steve.tenant.TenantContext;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.UUID;

/**
 * Refund & dispute workflow requiring FINANCEIRO/ADMIN approval and propagating to
 * wallet, fiscal document cancellation, and immutable audit trail (C-15).
 */
@Service
@RequiredArgsConstructor
public class RefundDisputeService {

    private final DSLContext dsl;
    private final WalletService walletService;
    private final FiscalService fiscalService;
    private final AuditService auditService;

    @Transactional
    public String requestRefund(String paymentId, long customerId, Integer transactionPk, BigDecimal amount, String reason) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new SteveException.BadRequest("Valor do estorno deve ser positivo.");
        }
        String refundId = "ref_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        dsl.execute(
            "INSERT INTO refund_dispute (refund_id, tenant_id, payment_id, customer_id, transaction_pk, "
                + "amount, currency, reason, status) VALUES (?, ?, ?, ?, ?, ?, 'BRL', ?, 'PENDING_APPROVAL')",
            refundId,
            TenantContext.getTenantId(),
            paymentId,
            customerId,
            transactionPk,
            amount.setScale(2, RoundingMode.HALF_UP),
            reason == null ? "Solicitação de estorno" : reason.trim()
        );
        return refundId;
    }

    @Transactional
    public void approveRefund(String refundId, String approverUsername, Collection<String> approverRoles) {
        boolean allowed = approverRoles != null
            && (approverRoles.contains(Roles.FINANCEIRO) || approverRoles.contains(Roles.ADMIN));
        if (!allowed) {
            throw new SteveException.BadRequest("Aprovação de estorno requer papel FINANCEIRO ou ADMIN.");
        }
        Record rec = dsl.fetchOne(
            "SELECT payment_id, customer_id, transaction_pk, amount, status FROM refund_dispute WHERE refund_id = ?",
            refundId
        );
        if (rec == null) {
            throw new SteveException.NotFound("Estorno não encontrado.");
        }
        if (!"PENDING_APPROVAL".equals(rec.get("status", String.class))) {
            return;
        }
        String paymentId = rec.get("payment_id", String.class);
        long customerId = rec.get("customer_id", Long.class);
        Integer txPk = rec.get("transaction_pk", Integer.class);
        BigDecimal amount = rec.get("amount", BigDecimal.class).setScale(2, RoundingMode.HALF_UP);

        dsl.execute(
            "UPDATE refund_dispute SET status = 'APPROVED', approved_by = ?, resolved_at = CURRENT_TIMESTAMP(6) "
                + "WHERE refund_id = ?",
            approverUsername,
            refundId
        );
        walletService.refund(customerId, amount, "refund:" + refundId, txPk, "Estorno aprovado (" + refundId + ")");
        fiscalService.cancelInvoiceByPayment(paymentId);
        auditService.record(approverUsername, String.join(",", approverRoles), "POST",
            "/api/v1/refunds/" + refundId + "/approve", "REFUND_APPROVED", null, null, null);
    }
}
