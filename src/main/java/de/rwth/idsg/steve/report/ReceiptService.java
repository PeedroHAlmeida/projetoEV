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
import de.rwth.idsg.steve.customer.WalletService;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Generates session charging receipts (PDF 1.4 + pt-BR email template) and monthly wallet statements (D-10).
 */
@Service
@RequiredArgsConstructor
public class ReceiptService {

    private static final DateTimeFormatter BR_DATE_FMT =
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm 'UTC'").withZone(ZoneOffset.UTC);

    private final DSLContext dsl;
    private final WalletService walletService;

    public record SessionReceipt(
        int transactionPk,
        String chargeBoxId,
        String locationName,
        Instant startedAt,
        Instant stoppedAt,
        Long energyWh,
        BigDecimal totalAmountBrl,
        String currency,
        String status
    ) {
    }

    public record MonthlyStatement(
        long customerId,
        String month,
        BigDecimal totalCreditsBrl,
        BigDecimal totalDebitsBrl,
        BigDecimal totalRefundsBrl,
        BigDecimal currentBalanceBrl,
        List<WalletService.LedgerEntry> entries
    ) {
    }

    public SessionReceipt getReceiptForCustomer(long customerId, int transactionPk) {
        Record rec = dsl.fetchOne(
            "SELECT ts.transaction_pk, c.charge_box_id, COALESCE(l.name, 'Estacao Projeto EV') AS location_name, "
                + "ts.start_timestamp, st.stop_timestamp, csc.energy_wh, csc.total_amount, csc.currency, csc.status "
                + "FROM transaction_start ts "
                + "JOIN connector c ON c.connector_pk = ts.connector_pk "
                + "JOIN ocpp_tag ot ON ot.id_tag = ts.id_tag "
                + "JOIN user_ocpp_tag uot ON uot.ocpp_tag_pk = ot.ocpp_tag_pk "
                + "JOIN customer_account ca ON ca.user_pk = uot.user_pk "
                + "LEFT JOIN charge_box_location cbl ON cbl.charge_box_id = c.charge_box_id "
                + "LEFT JOIN location l ON l.location_id = cbl.location_id "
                + "LEFT JOIN transaction_stop st ON st.transaction_pk = ts.transaction_pk "
                + "LEFT JOIN charging_session_charge csc ON csc.transaction_pk = ts.transaction_pk "
                + "WHERE ts.transaction_pk = ? AND ca.customer_id = ? "
                + "ORDER BY csc.revision DESC LIMIT 1",
            transactionPk,
            customerId
        );
        if (rec == null) {
            throw new SteveException.NotFound("Recibo não encontrado para esta conta.");
        }
        return mapReceipt(rec);
    }

    public SessionReceipt getReceipt(int transactionPk) {
        Record rec = dsl.fetchOne(
            "SELECT ts.transaction_pk, c.charge_box_id, COALESCE(l.name, 'Estacao Projeto EV') AS location_name, "
                + "ts.start_timestamp, st.stop_timestamp, csc.energy_wh, csc.total_amount, csc.currency, csc.status "
                + "FROM transaction_start ts "
                + "JOIN connector c ON c.connector_pk = ts.connector_pk "
                + "LEFT JOIN charge_box_location cbl ON cbl.charge_box_id = c.charge_box_id "
                + "LEFT JOIN location l ON l.location_id = cbl.location_id "
                + "LEFT JOIN transaction_stop st ON st.transaction_pk = ts.transaction_pk "
                + "LEFT JOIN charging_session_charge csc ON csc.transaction_pk = ts.transaction_pk "
                + "WHERE ts.transaction_pk = ? "
                + "ORDER BY csc.revision DESC LIMIT 1",
            transactionPk
        );
        if (rec == null) {
            throw new SteveException.NotFound("Recibo não encontrado para esta transação.");
        }
        return mapReceipt(rec);
    }

    private static SessionReceipt mapReceipt(Record rec) {
        Timestamp startTs = rec.get("start_timestamp", Timestamp.class);
        Timestamp stopTs = rec.get("stop_timestamp", Timestamp.class);
        BigDecimal amount = rec.get("total_amount", BigDecimal.class);
        return new SessionReceipt(
            rec.get("transaction_pk", Integer.class),
            rec.get("charge_box_id", String.class),
            rec.get("location_name", String.class),
            startTs == null ? Instant.EPOCH : startTs.toInstant(),
            stopTs == null ? null : stopTs.toInstant(),
            rec.get("energy_wh", Long.class),
            amount == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : amount.setScale(2, RoundingMode.HALF_UP),
            rec.get("currency", String.class) == null ? "BRL" : rec.get("currency", String.class),
            rec.get("status", String.class) == null ? "PENDING" : rec.get("status", String.class)
        );
    }

    public MonthlyStatement buildMonthlyStatement(long customerId, YearMonth month) {
        Instant start = month.atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant end = month.plusMonths(1).atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        List<WalletService.LedgerEntry> all = walletService.listEntries(customerId, 200);
        List<WalletService.LedgerEntry> filtered = all.stream()
            .filter(e -> !e.createdAt().isBefore(start) && e.createdAt().isBefore(end))
            .toList();

        BigDecimal credits = BigDecimal.ZERO;
        BigDecimal debits = BigDecimal.ZERO;
        BigDecimal refunds = BigDecimal.ZERO;
        for (var e : filtered) {
            if ("CREDIT".equalsIgnoreCase(e.entryType())) {
                credits = credits.add(e.amount());
            } else if ("DEBIT".equalsIgnoreCase(e.entryType())) {
                debits = debits.add(e.amount());
            } else if ("REFUND".equalsIgnoreCase(e.entryType())) {
                refunds = refunds.add(e.amount());
            }
        }

        return new MonthlyStatement(
            customerId,
            month.toString(),
            credits.setScale(2, RoundingMode.HALF_UP),
            debits.setScale(2, RoundingMode.HALF_UP),
            refunds.setScale(2, RoundingMode.HALF_UP),
            walletService.getBalance(customerId),
            filtered
        );
    }

    public String buildReceiptEmailBody(SessionReceipt receipt) {
        String energyStr = receipt.energyWh() == null
            ? "Em apuração"
            : BigDecimal.valueOf(receipt.energyWh())
                .divide(BigDecimal.valueOf(1000), 3, RoundingMode.HALF_UP)
                .toPlainString() + " kWh";

        return """
            Olá!

            Obrigado por recarregar com o Projeto EV. Confira o recibo da sua sessão:

            - Transação: #%d
            - Local: %s
            - Estação: %s
            - Início: %s
            - Fim: %s
            - Energia entregue: %s
            - Valor total: R$ %s (%s)
            - Situação: %s

            Este recibo também está disponível no seu aplicativo Projeto EV.
            """.formatted(
            receipt.transactionPk(),
            receipt.locationName(),
            receipt.chargeBoxId(),
            BR_DATE_FMT.format(receipt.startedAt()),
            receipt.stoppedAt() == null ? "Em andamento" : BR_DATE_FMT.format(receipt.stoppedAt()),
            energyStr,
            receipt.totalAmountBrl().toPlainString(),
            receipt.currency(),
            receipt.status()
        );
    }

    /**
     * Generates a minimal standards-compliant PDF 1.4 document with the session receipt details.
     */
    public byte[] generateReceiptPdf(SessionReceipt receipt) {
        String energyStr = receipt.energyWh() == null
            ? "N/D"
            : BigDecimal.valueOf(receipt.energyWh())
                .divide(BigDecimal.valueOf(1000), 3, RoundingMode.HALF_UP)
                .toPlainString() + " kWh";

        List<String> lines = List.of(
            "PROJETO EV - RECIBO DE RECARGA",
            "----------------------------------------------",
            "Transacao: #" + receipt.transactionPk(),
            "Local: " + sanitizeAscii(receipt.locationName()),
            "Estacao: " + sanitizeAscii(receipt.chargeBoxId()),
            "Inicio: " + BR_DATE_FMT.format(receipt.startedAt()),
            "Fim: " + (receipt.stoppedAt() == null ? "Em andamento" : BR_DATE_FMT.format(receipt.stoppedAt())),
            "Energia: " + energyStr,
            "Valor Total: " + receipt.currency() + " " + receipt.totalAmountBrl().toPlainString(),
            "Status: " + sanitizeAscii(receipt.status())
        );

        StringBuilder stream = new StringBuilder();
        stream.append("BT\n/F1 12 Tf\n50 760 Td\n18 TL\n");
        for (int i = 0; i < lines.size(); i++) {
            String escaped = escapePdfText(lines.get(i));
            if (i == 0) {
                stream.append("(").append(escaped).append(") Tj\n");
            } else {
                stream.append("T* (").append(escaped).append(") Tj\n");
            }
        }
        stream.append("ET\n");
        byte[] streamBytes = stream.toString().getBytes(StandardCharsets.ISO_8859_1);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();
        writeAscii(out, "%PDF-1.4\n");

        offsets.add(out.size());
        writeAscii(out, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");

        offsets.add(out.size());
        writeAscii(out, "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n");

        offsets.add(out.size());
        writeAscii(out, "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] "
            + "/Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>\nendobj\n");

        offsets.add(out.size());
        writeAscii(out, "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n");

        offsets.add(out.size());
        writeAscii(out, "5 0 obj\n<< /Length " + streamBytes.length + " >>\nstream\n");
        out.write(streamBytes, 0, streamBytes.length);
        writeAscii(out, "endstream\nendobj\n");

        int xrefOffset = out.size();
        writeAscii(out, "xref\n0 " + (offsets.size() + 1) + "\n");
        writeAscii(out, "0000000000 65535 f \n");
        for (int off : offsets) {
            writeAscii(out, String.format("%010d 00000 n \n", off));
        }
        writeAscii(out, "trailer\n<< /Size " + (offsets.size() + 1) + " /Root 1 0 R >>\n");
        writeAscii(out, "startxref\n" + xrefOffset + "\n%%EOF\n");
        return out.toByteArray();
    }

    private static void writeAscii(ByteArrayOutputStream out, String text) {
        byte[] bytes = text.getBytes(StandardCharsets.ISO_8859_1);
        out.write(bytes, 0, bytes.length);
    }

    private static String escapePdfText(String s) {
        return s.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }

    private static String sanitizeAscii(String s) {
        if (s == null) {
            return "";
        }
        return s.replaceAll("[^\\x20-\\x7E]", "");
    }
}
