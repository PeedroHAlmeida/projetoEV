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
package de.rwth.idsg.steve.certification.ocpp16;

import de.rwth.idsg.steve.web.dto.ocpp.TriggerMessageEnum;
import de.rwth.idsg.steve.web.dto.ocpp.TriggerMessageParams;
import ocpp.cp._2015._10.MessageTrigger;
import ocpp.cp._2015._10.TriggerMessageRequest;
import ocpp.cp._2015._10.TriggerMessageResponse;
import ocpp.cp._2015._10.TriggerMessageStatus;
import ocpp.cs._2015._10.BootNotificationResponse;
import ocpp.cs._2015._10.Measurand;
import ocpp.cs._2015._10.MeterValue;
import ocpp.cs._2015._10.MeterValuesRequest;
import ocpp.cs._2015._10.MeterValuesResponse;
import ocpp.cs._2015._10.Reason;
import ocpp.cs._2015._10.RegistrationStatus;
import ocpp.cs._2015._10.SampledValue;
import ocpp.cs._2015._10.StartTransactionResponse;
import ocpp.cs._2015._10.StopTransactionResponse;
import ocpp.cs._2015._10.UnitOfMeasure;
import org.eclipse.jetty.websocket.api.exceptions.UpgradeException;
import org.joda.time.DateTime;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static jooq.steve.db.Tables.CONNECTOR_METER_VALUE;
import static jooq.steve.db.Tables.TRANSACTION;
import static jooq.steve.db.tables.ChargeBox.CHARGE_BOX;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers the items of the bench validation script (task B-01) that are not exercised by
 * {@link Ocpp16JsonCsmsCertificationIT}. These tests only prove the CSMS side of the exchange; compatibility with
 * commercial charging stations must still be validated on real hardware.
 */
@ActiveProfiles(profiles = "test")
@SpringBootTest(webEnvironment = WebEnvironment.DEFINED_PORT)
public class Ocpp16BenchScriptIT extends AbstractOcpp16JsonCsms {

    @Test
    public void bootNotification_stationIsPending_respondsPending() {
        assertBootStatusForRegistration(RegistrationStatus.PENDING);
    }

    @Test
    public void bootNotification_stationIsRejected_respondsRejected() {
        assertBootStatusForRegistration(RegistrationStatus.REJECTED);
    }

    @Test
    public void meterValues_duringTransaction_persistsAllSampledValues() {
        var chargePoint = defaultStation().start();
        var startTime = DateTime.now().minusMinutes(2);

        var startResponse = chargePoint.send(
            startTransaction(1, REGISTERED_OCPP_TAG, 1000, null, startTime),
            StartTransactionResponse.class
        );
        int transactionId = startResponse.getTransactionId();
        assertTrue(transactionId > 0);

        var meterValues = new MeterValuesRequest()
            .withConnectorId(1)
            .withTransactionId(transactionId)
            .withMeterValue(new MeterValue()
                .withTimestamp(startTime.plusMinutes(1))
                .withSampledValue(
                    sampledValue("1250", Measurand.ENERGY_ACTIVE_IMPORT_REGISTER, UnitOfMeasure.WH),
                    sampledValue("7400", Measurand.POWER_ACTIVE_IMPORT, UnitOfMeasure.W),
                    sampledValue("55", Measurand.SO_C, UnitOfMeasure.PERCENT)
                ));
        assertNotNull(chargePoint.send(meterValues, MeterValuesResponse.class));

        assertNotNull(chargePoint.send(
            stopTransaction(transactionId, REGISTERED_OCPP_TAG, 1500, Reason.LOCAL),
            StopTransactionResponse.class
        ));

        var persisted = dslContext.selectFrom(CONNECTOR_METER_VALUE)
            .where(CONNECTOR_METER_VALUE.TRANSACTION_PK.eq(transactionId))
            .fetch();

        var actual = persisted.stream()
            .map(r -> r.getMeasurand() + "=" + r.getValue() + " " + r.getUnit())
            .sorted()
            .toList();

        assertEquals(
            List.of(
                "Energy.Active.Import.Register=1250 Wh",
                "Power.Active.Import=7400 W",
                "SoC=55 Percent"
            ),
            actual
        );

        var transaction = dslContext.selectFrom(TRANSACTION)
            .where(TRANSACTION.TRANSACTION_PK.eq(transactionId))
            .fetchOne();

        assertNotNull(transaction);
        assertEquals("1000", transaction.getStartValue());
        assertEquals("1500", transaction.getStopValue());
        assertEquals(Reason.LOCAL.value(), transaction.getStopReason());

        chargePoint.close();
    }

    @Test
    public void triggerMessage_bootNotification_stationSendsBoot() {
        var chargePoint = defaultStation().start();

        var params = new TriggerMessageParams();
        params.setChargeBoxIdList(List.of(REGISTERED_CHARGE_BOX_ID));
        params.setTriggerMessage(TriggerMessageEnum.BootNotification);

        var future = supplyAsyncUnchecked(() -> operationsService.triggerMessage(params));

        chargePoint.expectRequest(
            new TriggerMessageRequest().withRequestedMessage(MessageTrigger.BOOT_NOTIFICATION),
            new TriggerMessageResponse().withStatus(TriggerMessageStatus.ACCEPTED)
        );
        assertEquals(TriggerMessageStatus.ACCEPTED, successResponse(future.join()));

        var bootResponse = chargePoint.send(bootNotification(), BootNotificationResponse.class);
        assertEquals(RegistrationStatus.ACCEPTED, bootResponse.getStatus());

        chargePoint.close();
    }

    @Test
    public void securityProfile1_wrongPassword_handshakeIsUnauthorized() {
        String password = "0123456789abcdef0123456789abcdef";
        String wrongPassword = "fedcba9876543210fedcba9876543210";

        dslContext.update(CHARGE_BOX)
            .set(CHARGE_BOX.SECURITY_PROFILE, 1)
            .set(CHARGE_BOX.AUTH_PASSWORD, passwordEncoder.encode(password))
            .where(CHARGE_BOX.CHARGE_BOX_ID.eq(REGISTERED_CHARGE_BOX_ID))
            .execute();

        var exception = assertThrows(RuntimeException.class,
            () -> defaultStation().startWithProfile1(wrongPassword));
        assertEquals(401, upgradeStatusCode(exception));

        // control: with the same setup, the correct password is accepted
        var chargePoint = defaultStation().startWithProfile1(password);
        chargePoint.close();
    }

    private void assertBootStatusForRegistration(RegistrationStatus registrationStatus) {
        int updated = dslContext.update(CHARGE_BOX)
            .set(CHARGE_BOX.REGISTRATION_STATUS, registrationStatus.value())
            .where(CHARGE_BOX.CHARGE_BOX_ID.eq(REGISTERED_CHARGE_BOX_ID))
            .execute();
        assertEquals(1, updated);

        var chargePoint = defaultStation().start();

        var bootResponse = chargePoint.send(bootNotification(), BootNotificationResponse.class);
        assertEquals(registrationStatus, bootResponse.getStatus());
        assertNotNull(bootResponse.getCurrentTime());
        assertTrue(bootResponse.getInterval() > 0);

        chargePoint.close();
    }

    private static SampledValue sampledValue(String value, Measurand measurand, UnitOfMeasure unit) {
        return new SampledValue()
            .withValue(value)
            .withMeasurand(measurand)
            .withUnit(unit);
    }

    private static int upgradeStatusCode(Throwable throwable) {
        for (var cause = throwable; cause != null; cause = cause.getCause()) {
            if (cause instanceof UpgradeException upgradeException) {
                return upgradeException.getResponseStatusCode();
            }
        }
        throw new AssertionError("Connection did not fail during the websocket upgrade", throwable);
    }
}
