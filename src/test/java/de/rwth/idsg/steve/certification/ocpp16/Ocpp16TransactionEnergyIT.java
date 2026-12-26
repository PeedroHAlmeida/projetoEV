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

import de.rwth.idsg.steve.repository.TransactionEnergyRepository;
import ocpp.cs._2015._10.Measurand;
import ocpp.cs._2015._10.MeterValue;
import ocpp.cs._2015._10.MeterValuesRequest;
import ocpp.cs._2015._10.MeterValuesResponse;
import ocpp.cs._2015._10.Reason;
import ocpp.cs._2015._10.SampledValue;
import ocpp.cs._2015._10.StartTransactionResponse;
import ocpp.cs._2015._10.StopTransactionResponse;
import ocpp.cs._2015._10.UnitOfMeasure;
import org.joda.time.DateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * The persisted energy of a session driven by a simulated station over OCPP 1.6J, including a late reading.
 */
@ActiveProfiles(profiles = "test")
@SpringBootTest(
    properties = "steve.ocpp.octt-quirks-enabled=true",
    webEnvironment = WebEnvironment.DEFINED_PORT
)
public class Ocpp16TransactionEnergyIT extends AbstractOcpp16JsonCsms {

    @Autowired
    private TransactionEnergyRepository energyRepository;

    @Test
    public void energyIsPersistedForAStationSession() {
        var start = DateTime.now().minusHours(1);
        var chargePoint = defaultStation().start();

        var startResponse = chargePoint.send(
            startTransaction(1, REGISTERED_OCPP_TAG, 1000, null, start), StartTransactionResponse.class);
        int tx = startResponse.getTransactionId();

        var stopResponse = chargePoint.send(
            stopTransaction(tx, REGISTERED_OCPP_TAG, 8500, Reason.LOCAL, start.plusMinutes(59)),
            StopTransactionResponse.class);
        assertNotNull(stopResponse.getIdTagInfo());

        var energy = energyRepository.find(tx).orElseThrow();
        assertEquals(7500L, energy.energyWh());
        assertEquals(1, energy.revision());

        var sample = new SampledValue()
            .withValue("9")
            .withUnit(UnitOfMeasure.K_WH)
            .withMeasurand(Measurand.ENERGY_ACTIVE_IMPORT_REGISTER);
        var lateReading = new MeterValuesRequest()
            .withConnectorId(1)
            .withTransactionId(tx)
            .withMeterValue(new MeterValue().withTimestamp(start.plusMinutes(30)).withSampledValue(sample));
        assertNotNull(chargePoint.send(lateReading, MeterValuesResponse.class));

        var updated = energyRepository.find(tx).orElseThrow();
        assertEquals(7500L, updated.energyWh());
        assertEquals(2, updated.revision());

        chargePoint.close();
    }
}
