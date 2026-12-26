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
package de.rwth.idsg.steve.service.energy;

import de.rwth.idsg.steve.repository.dto.EnergyReviewReason;
import de.rwth.idsg.steve.repository.dto.EnergySource;
import de.rwth.idsg.steve.repository.dto.TransactionDetails.MeterValues;
import jooq.steve.db.enums.TransactionStopEventActor;
import jooq.steve.db.tables.records.TransactionRecord;
import jooq.steve.db.tables.records.TransactionStartRecord;
import org.joda.time.DateTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static de.rwth.idsg.steve.repository.dto.EnergyReviewReason.IMPLAUSIBLE_VALUE;
import static de.rwth.idsg.steve.repository.dto.EnergyReviewReason.INVALID_METER_VALUE;
import static de.rwth.idsg.steve.repository.dto.EnergyReviewReason.INVALID_SAMPLE;
import static de.rwth.idsg.steve.repository.dto.EnergyReviewReason.METER_REGRESSION;
import static de.rwth.idsg.steve.repository.dto.EnergyReviewReason.NEXT_TRANSACTION_ESTIMATE;
import static de.rwth.idsg.steve.repository.dto.EnergyReviewReason.NO_DATA;
import static de.rwth.idsg.steve.repository.dto.EnergyReviewReason.PHASE_ONLY;
import static de.rwth.idsg.steve.repository.dto.EnergyReviewReason.SAMPLES_MISMATCH;
import static de.rwth.idsg.steve.repository.dto.EnergyReviewReason.SIGNED_DATA_ONLY;
import static de.rwth.idsg.steve.repository.dto.EnergyReviewReason.ZERO_METER;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The case numbers refer to the test table of the B-02 plan.
 */
public class TransactionEnergyCalculatorTest {

    private static final DateTime START = DateTime.parse("2026-02-17T09:00:00Z");
    private static final DateTime STOP = START.plusHours(1);

    private final TransactionEnergyCalculator calculator =
        new TransactionEnergyCalculator(new TransactionEnergyProperties(500_000, 400_000));

    @Test
    public void case01_stationStop() {
        check(station("1000", "8500"), 7500L);
    }

    @Test
    public void case02_nothingCharged() {
        check(station("1000", "1000"), 0L);
    }

    @Test
    public void case03_zeroMeter() {
        check(station("0", "0"), 0L, ZERO_METER);
    }

    @Test
    public void case04_stationStopConfirmedByKWhReadings() {
        check(station("1000", "8500", kWh(10, "1.000"), kWh(50, "8.5004")), 7500L);
    }

    @Test
    public void case05_manualStopRoundsDown() {
        var result = manual("1000", "8501", kWh(50, "8.5009"));
        check(result, 7500L);
        assertEquals(EnergySource.METER_VALUES, result.source());
    }

    @Test
    public void case05_kWhConversionHasNoFloatingPointError() {
        check(manual("0", "2008", kWh(50, "2.007")), 2007L);
    }

    @Test
    public void case06_measurandAndUnitAbsent() {
        check(manual("1000", "6000", wh(30, "6000")), 5000L);
    }

    @Test
    public void case07_manualStopWithoutReadings() {
        check(manual("1000", "1000"), null, NO_DATA);
    }

    @Test
    public void case08_manualStopEstimatedFromNextTransaction() {
        var next = new TransactionStartRecord();
        next.setStartValue("5000");

        var result = calculator.calculate(tx("1000", "5000", TransactionStopEventActor.manual), next, List.of());

        check(result, 4000L, NEXT_TRANSACTION_ESTIMATE);
        assertEquals(EnergySource.NEXT_TRANSACTION, result.source());
    }

    @Test
    public void case09_onlyOtherMeasurands() {
        var power = sample(30, "22000").measurand("Power.Active.Import").unit("W").build();
        var soc = sample(30, "80").measurand("SoC").unit("Percent").build();

        check(manual("1000", "1000", power, soc), null, NO_DATA);
    }

    @Test
    public void case10_phaseOnlyIsNotSummed() {
        var l1 = sample(30, "3000").phase("L1").build();

        check(manual("1000", "3000", l1), null, PHASE_ONLY);
        check(station("1000", "8500", l1), 7500L, PHASE_ONLY);
    }

    @Test
    public void case11_totalWinsOverPhases() {
        check(manual("1000", "6000", wh(30, "6000"), sample(30, "2000").phase("L1").build()), 5000L);
    }

    @Test
    public void case12_signedData() {
        var signed = sample(30, "6000").format("SignedData").build();

        check(station("1000", "8500", signed), 7500L);
        check(manual("1000", "1000", signed), null, SIGNED_DATA_ONLY);
    }

    @Test
    public void case13_invalidReadings() {
        check(manual("1000", "6000", wh(10, "abc"), wh(20, "-5"), wh(25, "NaN"), wh(26, "1e999999999"), wh(30, "6000")),
            5000L, INVALID_SAMPLE);
    }

    @Test
    public void case14_manualStopAfterMeterRestart() {
        check(manual("100000", "101000", wh(10, "101000"), wh(20, "200")), null, METER_REGRESSION);
    }

    @Test
    public void case14_restartVisibleInFirstReading() {
        check(manual("100000", "100000", wh(10, "200")), null, METER_REGRESSION);
    }

    @Test
    public void case15_stationStopAfterMeterDip() {
        check(station("100000", "101500", wh(10, "101000"), wh(20, "500"), wh(30, "101400")), 1500L,
            METER_REGRESSION);
    }

    @Test
    public void case16_meterStopBelowStartIsNeverAValue() {
        check(station("1000", "900"), null, METER_REGRESSION);
    }

    @Test
    public void case17_readingsContradictStop() {
        check(station("1000", "1000", wh(30, "6000")), 0L, SAMPLES_MISMATCH);
    }

    @Test
    public void case17_transactionEndReadingMustMatchInBothDirections() {
        var end = sample(60, "3000").readingContext("Transaction.End").build();

        check(station("1000", "8500", end), 7500L, SAMPLES_MISMATCH);
        // an intermediate reading is allowed to be lower
        check(station("1000", "8500", wh(30, "3000")), 7500L);
    }

    @Test
    public void case17_toleranceBoundary() {
        check(station("0", "1000", wh(30, "1100")), 1000L);
        check(station("0", "1000", wh(30, "1101")), 1000L, SAMPLES_MISMATCH);
    }

    @Test
    public void case18_implausibleValue() {
        check(station("0", "900000"), 900000L, IMPLAUSIBLE_VALUE);
        // more than 400 kW on average, although below the session limit
        check(station("0", "450000"), 450000L, IMPLAUSIBLE_VALUE);
    }

    @Test
    public void case18_manualStopIsCheckedAgainstTheTimeOfTheLastReading() {
        // without readings, the manual stop uses the start as stop timestamp
        var tx = tx("1000", "1000", TransactionStopEventActor.manual);
        tx.setStopTimestamp(START);

        check(calculator.calculate(tx, null, List.of(wh(30, "8000"))), 7000L);
        // 400 kW for 30 minutes are 200 kWh, plus 1 kWh of slack
        check(calculator.calculate(tx, null, List.of(wh(30, "202000"))), 201000L);
        check(calculator.calculate(tx, null, List.of(wh(30, "202001"))), 201001L, IMPLAUSIBLE_VALUE);
    }

    @Test
    public void case19_orderAndDuplicatesDoNotMatter() {
        check(manual("1000", "7000", wh(30, "7000"), wh(10, "3000"), wh(20, "5000"), wh(30, "7000")), 6000L);
    }

    @Test
    public void readingsOutsideOfTheTransactionAreIgnored() {
        check(station("1000", "8500", wh(-10, "999999"), wh(70, "999999")), 7500L);
    }

    @Test
    public void inletIsOnlyUsedWithoutOutlet() {
        var inlet = sample(30, "9000").location("Inlet").build();
        var vehicle = sample(40, "99000").location("EV").build();

        check(manual("1000", "9000", inlet, vehicle), 8000L);
        check(manual("1000", "9000", inlet, wh(30, "6000"), vehicle), 5000L);
    }

    @Test
    @Timeout(value = 2, unit = TimeUnit.SECONDS)
    public void extremeNumbersAreRejected() {
        var extremes = List.of("1e-100000000", "1e-30000000", "1e2147483647", "1e-2147483647", "1e999999999",
            "1e16", "0e-100000000", "1." + "0".repeat(40), "9".repeat(10_000));

        for (String value : extremes) {
            check(manual("1000", "6000", wh(10, value), wh(30, "6000")), 5000L, INVALID_SAMPLE);
            check(station(value, "8500"), null, INVALID_METER_VALUE);
            check(station("1000", value), null, INVALID_METER_VALUE);
        }
    }

    @Test
    public void usualNumberFormatsAreAccepted() {
        check(manual("1000", "6000", wh(30, "6000.0000000000009")), 5000L);
        check(manual("1000", "2008", kWh(30, "2.0069999999999997")), 1006L);
        check(manual("1000", "6000", wh(30, "6E+3")), 5000L);
        check(manual("1000", "6000", wh(30, " 6000.00 ")), 5000L);
    }

    @Test
    public void smallDropsAddUp() {
        check(station("1000", "8500", wh(10, "5000"), wh(20, "4999"), wh(30, "4998")), 7500L, METER_REGRESSION);
        check(manual("1000", "5000", wh(10, "5000"), wh(20, "4999"), wh(30, "4998")), null, METER_REGRESSION);
    }

    @Test
    public void singleJitterOfOneWhIsTolerated() {
        check(station("1000", "8500", wh(10, "5000"), wh(20, "4999"), wh(30, "5000"), wh(40, "4999")), 7500L);
    }

    @Test
    public void unusableMeterStart() {
        check(station("-5", "8500"), null, INVALID_METER_VALUE);
        check(station("abc", "8500"), null, INVALID_METER_VALUE);
    }

    private TransactionEnergyCalculator.Result station(String start, String stop, MeterValues... values) {
        return calculator.calculate(tx(start, stop, TransactionStopEventActor.station), null, List.of(values));
    }

    private TransactionEnergyCalculator.Result manual(String start, String stop, MeterValues... values) {
        return calculator.calculate(tx(start, stop, TransactionStopEventActor.manual), null, List.of(values));
    }

    private static void check(TransactionEnergyCalculator.Result result, Long energyWh, EnergyReviewReason... reasons) {
        assertEquals(energyWh, result.energyWh());
        assertEquals(Set.of(reasons), result.reviewReasons());
    }

    private static TransactionRecord tx(String start, String stop, TransactionStopEventActor actor) {
        var tx = new TransactionRecord();
        tx.setTransactionPk(1);
        tx.setStartTimestamp(START);
        tx.setStartValue(start);
        tx.setStopTimestamp(STOP);
        tx.setStopValue(stop);
        tx.setStopEventActor(actor);
        return tx;
    }

    private static MeterValues.MeterValuesBuilder sample(int minute, String value) {
        return MeterValues.builder().valueTimestamp(START.plusMinutes(minute)).value(value);
    }

    private static MeterValues wh(int minute, String value) {
        return sample(minute, value).build();
    }

    private static MeterValues kWh(int minute, String value) {
        return sample(minute, value).unit("kWh").build();
    }
}
