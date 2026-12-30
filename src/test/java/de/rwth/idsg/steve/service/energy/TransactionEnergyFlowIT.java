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

import de.rwth.idsg.steve.ocpp.soap.CentralSystemService12_SoapServer;
import de.rwth.idsg.steve.ocpp.soap.CentralSystemService15_SoapServer;
import de.rwth.idsg.steve.repository.DataImportExportRepository;
import de.rwth.idsg.steve.repository.OcppServerRepository;
import de.rwth.idsg.steve.repository.ReservationRepository;
import de.rwth.idsg.steve.repository.EventRepository;
import de.rwth.idsg.steve.repository.SettingsRepository;
import de.rwth.idsg.steve.repository.TransactionEnergyRepository;
import de.rwth.idsg.steve.repository.dto.EnergyReviewReason;
import de.rwth.idsg.steve.repository.dto.EnergySource;
import de.rwth.idsg.steve.repository.dto.TransactionEnergy;
import de.rwth.idsg.steve.service.CentralSystemService16_Service;
import de.rwth.idsg.steve.service.CentralSystemService16_ServiceValidator;
import de.rwth.idsg.steve.service.CertificateSigningService;
import de.rwth.idsg.steve.service.ChargePointService;
import de.rwth.idsg.steve.service.DataImportExportService;
import de.rwth.idsg.steve.service.OcppTagService;
import de.rwth.idsg.steve.service.TransactionService;
import de.rwth.idsg.steve.utils.__DatabasePreparer__;
import de.rwth.idsg.steve.web.dto.DataExportForm.ExportType;
import ocpp.cs._2015._10.Measurand;
import ocpp.cs._2015._10.MeterValue;
import ocpp.cs._2015._10.MeterValuesRequest;
import ocpp.cs._2015._10.MeterValuesResponse;
import ocpp.cs._2015._10.SampledValue;
import ocpp.cs._2015._10.StartTransactionRequest;
import ocpp.cs._2015._10.StopTransactionRequest;
import ocpp.cs._2015._10.UnitOfMeasure;
import org.joda.time.DateTime;
import org.jooq.DSLContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.test.context.ActiveProfiles;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static jooq.steve.db.Tables.CONNECTOR_METER_VALUE;
import static jooq.steve.db.Tables.TRANSACTION_ENERGY;
import static jooq.steve.db.Tables.TRANSACTION_START;
import static jooq.steve.db.Tables.TRANSACTION_STOP;
import static jooq.steve.db.Tables.TRANSACTION_STOP_FAILED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Persisted energy, end to end against the database. Not transactional on purpose: concurrency needs committed data.
 * The case numbers refer to the test table of the B-02 plan.
 */
@ActiveProfiles(profiles = "test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
public class TransactionEnergyFlowIT {

    private static final String CHARGE_BOX = __DatabasePreparer__.getRegisteredChargeBoxId();
    private static final String ID_TAG = __DatabasePreparer__.getRegisteredOcppTag();

    @Autowired private DSLContext dslContext;
    @Autowired private CentralSystemService16_Service service;
    @Autowired private CentralSystemService12_SoapServer soapServer12;
    @Autowired private CentralSystemService15_SoapServer soapServer15;
    @Autowired private TransactionService transactionService;
    @Autowired private TransactionEnergyService energyService;
    @Autowired private TransactionEnergyRepository energyRepository;
    @Autowired private DataImportExportService importExportService;
    @Autowired private DataImportExportRepository importExportRepository;

    @Autowired private OcppServerRepository ocppServerRepository;
    @Autowired private SettingsRepository settingsRepository;
    @Autowired private OcppTagService ocppTagService;
    @Autowired private ApplicationEventPublisher eventPublisher;
    @Autowired private ChargePointService chargePointService;
    @Autowired private EventRepository eventRepository;
    @Autowired private CertificateSigningService certificateSigningService;
    @Autowired private TaskScheduler taskScheduler;
    @Autowired private CentralSystemService16_ServiceValidator validator;
    @Autowired private ReservationRepository reservationRepository;

    private final DateTime start = DateTime.now().minusHours(1).withMillisOfSecond(0);
    private __DatabasePreparer__ preparer;

    @BeforeEach
    public void setup() {
        preparer = new __DatabasePreparer__(dslContext);
        preparer.prepare();
    }

    @AfterEach
    public void teardown() {
        preparer.cleanUp();
    }

    @Test
    public void case16_rejectedStopKeepsTransactionOpenAndFlagsIt() {
        int tx = startTransaction(1000);

        var response = service.stopTransaction(stop(tx, 900), CHARGE_BOX);

        assertNotNull(response);
        assertEquals(0, dslContext.fetchCount(TRANSACTION_STOP));
        assertEquals(1, dslContext.fetchCount(TRANSACTION_STOP_FAILED));
        assertEnergy(tx, null, 0, EnergyReviewReason.REJECTED_STOP);

        // finalized later
        service.stopTransaction(stop(tx, 8500), CHARGE_BOX);
        assertEnergy(tx, 7500L, 1);
    }

    @Test
    public void case20_lateReadingsAreStoredAndRecalculated() {
        int tx = startTransaction(1000);
        service.stopTransaction(stop(tx, 8500), CHARGE_BOX);
        assertEnergy(tx, 7500L, 1);

        service.meterValues(meterValues(tx, 30, "8000"), CHARGE_BOX);
        assertEquals(1, dslContext.fetchCount(CONNECTOR_METER_VALUE));
        assertEnergy(tx, 7500L, 1);

        service.meterValues(meterValues(tx, 40, "9000"), CHARGE_BOX);
        assertEquals(2, dslContext.fetchCount(CONNECTOR_METER_VALUE));
        assertEnergy(tx, 7500L, 2, EnergyReviewReason.SAMPLES_MISMATCH);
    }

    @Test
    public void readingsOfAnUnknownTransactionAreStillNotStored() {
        service.meterValues(meterValues(987654, 30, "8000"), CHARGE_BOX);

        assertEquals(0, dslContext.fetchCount(CONNECTOR_METER_VALUE));
    }

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    public void lateReadingWithExtremeExponentIsFlagged() {
        int tx = startTransaction(1000);
        service.stopTransaction(stop(tx, 8500), CHARGE_BOX);

        var first = service.meterValues(meterValues(tx, 30, "1e-100000000"), CHARGE_BOX);
        var second = service.meterValues(meterValues(tx, 40, "1e2147483647"), CHARGE_BOX);

        assertEquals(String.valueOf(new MeterValuesResponse()), String.valueOf(first));
        assertEquals(String.valueOf(new MeterValuesResponse()), String.valueOf(second));
        assertEquals(2, dslContext.fetchCount(CONNECTOR_METER_VALUE));
        assertEnergy(tx, 7500L, 2, EnergyReviewReason.INVALID_SAMPLE);
    }

    @Test
    public void reviewFlagStaysWhenLateDataArrives() {
        int tx = startTransaction(1000);
        transactionService.stop(tx);
        assertEnergy(tx, null, 1, EnergyReviewReason.NO_DATA);

        service.meterValues(meterValues(tx, 30, "8000"), CHARGE_BOX);
        assertEnergy(tx, 7000L, 2, EnergyReviewReason.NO_DATA, EnergyReviewReason.LATE_DATA_CHANGED);

        // the reading raises no reason of its own: only the stored ones keep the flag
        service.meterValues(meterValues(tx, 30, "8000"), CHARGE_BOX);
        assertEnergy(tx, 7000L, 2, EnergyReviewReason.NO_DATA, EnergyReviewReason.LATE_DATA_CHANGED);
    }

    @Test
    public void unassignedReadingsAfterManualStopAreIgnored() {
        int tx = startTransaction(1000);
        service.meterValues(meterValues(tx, 30, "5000"), CHARGE_BOX);
        service.meterValues(unassigned(start.plusMinutes(40), "6000"), CHARGE_BOX);
        transactionService.stop(tx);
        assertEnergy(tx, 5000L, 1);

        // not energy of this transaction. the second message triggers the calculation
        service.meterValues(unassigned(DateTime.now().plusSeconds(30), "9000"), CHARGE_BOX);
        service.meterValues(meterValues(tx, 20, "4000"), CHARGE_BOX);
        assertEquals(4, dslContext.fetchCount(CONNECTOR_METER_VALUE));
        assertEnergy(tx, 5000L, 1);
    }

    @Test
    public void lateReadingThatChangesAManualStopIsFlagged() {
        int tx = startTransaction(1000);
        service.meterValues(meterValues(tx, 30, "5000"), CHARGE_BOX);
        transactionService.stop(tx);
        assertEnergy(tx, 4000L, 1);

        service.meterValues(meterValues(tx, 50, "6000"), CHARGE_BOX);
        assertEnergy(tx, 5000L, 2, EnergyReviewReason.LATE_DATA_CHANGED);
    }

    @Test
    public void rejectedStopBeforeManualStopKeepsTheFlag() {
        int tx = startTransaction(1000);
        service.meterValues(meterValues(tx, 30, "5000"), CHARGE_BOX);
        service.stopTransaction(stop(tx, 900), CHARGE_BOX);
        assertEnergy(tx, null, 0, EnergyReviewReason.REJECTED_STOP);

        transactionService.stop(tx);
        assertEnergy(tx, 4000L, 1, EnergyReviewReason.REJECTED_STOP);
    }

    @Test
    public void rejectedStopAfterManualStopIsFlagged() {
        int tx = startTransaction(1000);
        service.meterValues(meterValues(tx, 30, "5000"), CHARGE_BOX);
        transactionService.stop(tx);
        assertEnergy(tx, 4000L, 1);

        service.stopTransaction(stop(tx, 900), CHARGE_BOX);
        assertEnergy(tx, 4000L, 2, EnergyReviewReason.REJECTED_STOP);

        service.stopTransaction(stop(tx, 900), CHARGE_BOX);
        assertEnergy(tx, 4000L, 2, EnergyReviewReason.REJECTED_STOP);

        // the value of the station wins, but the transaction was finalized with a flag already
        service.stopTransaction(stop(tx, 8500), CHARGE_BOX);
        assertEnergy(tx, 7500L, 3, EnergyReviewReason.REJECTED_STOP);
    }

    @Test
    public void readingsOfARejectedStopAreStoredAndFlagged() {
        int tx = startTransaction(1000);
        service.meterValues(meterValues(tx, 30, "5000"), CHARGE_BOX);
        transactionService.stop(tx);

        var rejected = stop(tx, 900).withTransactionData(meterValues(tx, 50, "6000").getMeterValue());
        service.stopTransaction(rejected, CHARGE_BOX);

        assertEquals(2, dslContext.fetchCount(CONNECTOR_METER_VALUE));
        assertEnergy(tx, 5000L, 2, EnergyReviewReason.REJECTED_STOP, EnergyReviewReason.LATE_DATA_CHANGED);
    }

    @Test
    public void case21_repeatedStopDoesNotChangeTheResult() {
        int tx = startTransaction(1000);
        var request = stop(tx, 8500);

        var first = service.stopTransaction(request, CHARGE_BOX);
        var row = dslContext.fetchOne(TRANSACTION_ENERGY).intoMap();
        var second = service.stopTransaction(request, CHARGE_BOX);

        assertEquals(String.valueOf(first), String.valueOf(second));
        assertEquals(row, dslContext.fetchOne(TRANSACTION_ENERGY).intoMap());
        assertEnergy(tx, 7500L, 1);
    }

    @Test
    public void case22_manualStopThenStationStop() {
        int tx = startTransaction(1000);
        service.meterValues(meterValues(tx, 30, "5000"), CHARGE_BOX);
        assertEquals(0, dslContext.fetchCount(TRANSACTION_ENERGY));

        transactionService.stop(tx);
        assertEnergy(tx, 4000L, 1);
        assertEquals(EnergySource.METER_VALUES, energyRepository.find(tx).orElseThrow().source());

        service.stopTransaction(stop(tx, 8500), CHARGE_BOX);
        assertEnergy(tx, 7500L, 2);
    }

    @Test
    public void case23_failingCalculationChangesNeitherResponseNorStop() {
        var broken = Mockito.mock(TransactionEnergyRepository.class, invocation -> {
            throw new IllegalStateException("forced failure");
        });
        var brokenService = new CentralSystemService16_Service(ocppServerRepository, settingsRepository,
            ocppTagService, eventPublisher, chargePointService, eventRepository, certificateSigningService,
            Mockito.mock(de.rwth.idsg.steve.service.TransactionAuthorizationService.class),
            taskScheduler, validator, reservationRepository,
            new TransactionEnergyService(broken, new TransactionEnergyProperties(500_000, 400_000)));

        int healthyTx = startTransaction(1000);
        var healthy = service.stopTransaction(stop(healthyTx, 8500).withIdTag(ID_TAG), CHARGE_BOX);

        int brokenTx = startTransaction(2000);
        var response = brokenService.stopTransaction(stop(brokenTx, 8500).withIdTag(ID_TAG), CHARGE_BOX);
        brokenService.meterValues(meterValues(brokenTx, 30, "8000"), CHARGE_BOX);
        brokenService.stopTransaction(stop(brokenTx, 8500), CHARGE_BOX);

        // the expiry date is relative to the time of the request
        assertEquals(healthy.getIdTagInfo().getStatus(), response.getIdTagInfo().getStatus());
        assertEquals(healthy.getIdTagInfo().getParentIdTag(), response.getIdTagInfo().getParentIdTag());
        assertEquals(2, dslContext.fetchCount(TRANSACTION_STOP));
        assertEquals(1, dslContext.fetchCount(CONNECTOR_METER_VALUE));
        assertTrue(energyRepository.find(brokenTx).isEmpty());

        // can be recovered afterwards
        energyService.recalculate(brokenTx);
        assertEnergy(brokenTx, 6500L, 1);
    }

    @Test
    public void rawDataStaysAsReceived() {
        int tx = startTransaction(1000);
        service.meterValues(meterValues(tx, 30, "8.5009", UnitOfMeasure.K_WH), CHARGE_BOX);
        service.stopTransaction(stop(tx, 8500), CHARGE_BOX);

        var startRow = dslContext.fetchOne(TRANSACTION_START);
        var stopRow = dslContext.fetchOne(TRANSACTION_STOP);
        var reading = dslContext.fetchOne(CONNECTOR_METER_VALUE);
        var before = List.of(startRow.intoMap(), stopRow.intoMap(), reading.intoMap());

        energyService.recalculate(tx);

        assertEquals("1000", startRow.getStartValue());
        assertEquals("8500", stopRow.getStopValue());
        assertEquals("8.5009", reading.getValue());
        assertEquals("kWh", reading.getUnit());
        assertEquals(before, List.of(
            dslContext.fetchOne(TRANSACTION_START).intoMap(),
            dslContext.fetchOne(TRANSACTION_STOP).intoMap(),
            dslContext.fetchOne(CONNECTOR_METER_VALUE).intoMap()));
    }

    @Test
    public void concurrentUpdatesAreSerialized() {
        int tx = startTransaction(1000);
        int threads = 20;

        // the first row is created concurrently, too
        runConcurrently(threads, () -> energyRepository.update(tx, snapshot -> {
            int revision = snapshot.current() == null ? 0 : snapshot.current().revision();
            return Optional.of(new TransactionEnergy(tx, 1L, EnergySource.NONE, Set.of(), revision + 1));
        }));

        assertEquals(threads, energyRepository.find(tx).orElseThrow().revision());
    }

    @Test
    public void concurrentRecalculationsIncreaseRevisionOnce() {
        int tx = startTransaction(1000);
        service.stopTransaction(stop(tx, 8500), CHARGE_BOX);

        ocppServerRepository.insertMeterValues(CHARGE_BOX, meterValues(tx, 30, "9000").getMeterValue(), 1, tx);
        runConcurrently(20, () -> energyService.recalculate(tx));

        assertEnergy(tx, 7500L, 2, EnergyReviewReason.SAMPLES_MISMATCH);
    }

    @Test
    public void case24_ocpp12() {
        int tx = soapServer12.startTransaction(new ocpp.cs._2010._08.StartTransactionRequest()
            .withConnectorId(1).withIdTag(ID_TAG).withMeterStart(1000).withTimestamp(start), CHARGE_BOX)
            .getTransactionId();

        soapServer12.stopTransaction(new ocpp.cs._2010._08.StopTransactionRequest()
            .withTransactionId(tx).withMeterStop(8500).withTimestamp(start.plusMinutes(59)), CHARGE_BOX);

        assertEnergy(tx, 7500L, 1);
    }

    @Test
    public void case24_ocpp15WithKWhTransactionData() {
        int tx = soapServer15.startTransaction(new ocpp.cs._2012._06.StartTransactionRequest()
            .withConnectorId(1).withIdTag(ID_TAG).withMeterStart(1000).withTimestamp(start), CHARGE_BOX)
            .getTransactionId();

        var value = new ocpp.cs._2012._06.MeterValue.Value()
            .withValue("8.5")
            .withUnit(ocpp.cs._2012._06.UnitOfMeasure.K_WH);
        var data = new ocpp.cs._2012._06.TransactionData().withValues(
            new ocpp.cs._2012._06.MeterValue().withTimestamp(start.plusMinutes(59)).withValue(value));

        soapServer15.stopTransaction(new ocpp.cs._2012._06.StopTransactionRequest()
            .withTransactionId(tx).withMeterStop(8500).withTimestamp(start.plusMinutes(59))
            .withTransactionData(data), CHARGE_BOX);

        assertEnergy(tx, 7500L, 1);
        assertEquals(1, dslContext.fetchCount(CONNECTOR_METER_VALUE));
    }

    @Test
    public void energyIsExportedAndImported() throws IOException {
        int tx = startTransaction(1000);
        service.stopTransaction(stop(tx, 900), CHARGE_BOX);
        service.stopTransaction(stop(tx, 8500), CHARGE_BOX);
        int unknownTx = startTransaction(2000);
        service.stopTransaction(stop(unknownTx, 100), CHARGE_BOX);

        var response = new MockHttpServletResponse();
        importExportService.exportZip(response, ExportType.AllData);
        assertTrue(zipEntries(response.getContentAsByteArray()).contains("transaction_energy.csv"));

        var before = dslContext.selectFrom(TRANSACTION_ENERGY).orderBy(TRANSACTION_ENERGY.TRANSACTION_PK).fetchMaps();
        var csv = new StringWriter();
        importExportRepository.exportCsv(csv, TRANSACTION_ENERGY);
        importExportRepository.importCsv(
            new ByteArrayInputStream(csv.toString().getBytes(StandardCharsets.UTF_8)), TRANSACTION_ENERGY);

        assertEquals(before,
            dslContext.selectFrom(TRANSACTION_ENERGY).orderBy(TRANSACTION_ENERGY.TRANSACTION_PK).fetchMaps());
    }

    private int startTransaction(int meterStart) {
        var request = new StartTransactionRequest()
            .withConnectorId(1)
            .withIdTag(ID_TAG)
            .withMeterStart(meterStart)
            .withTimestamp(start);
        return service.startTransaction(request, CHARGE_BOX).getTransactionId();
    }

    private StopTransactionRequest stop(int transactionId, int meterStop) {
        return new StopTransactionRequest()
            .withTransactionId(transactionId)
            .withMeterStop(meterStop)
            .withTimestamp(start.plusMinutes(59));
    }

    private MeterValuesRequest meterValues(int transactionId, int minute, String value) {
        return meterValues(transactionId, minute, value, UnitOfMeasure.WH);
    }

    private MeterValuesRequest meterValues(int transactionId, int minute, String value, UnitOfMeasure unit) {
        var sample = new SampledValue()
            .withValue(value)
            .withUnit(unit)
            .withMeasurand(Measurand.ENERGY_ACTIVE_IMPORT_REGISTER);
        return new MeterValuesRequest()
            .withConnectorId(1)
            .withTransactionId(transactionId)
            .withMeterValue(new MeterValue().withTimestamp(start.plusMinutes(minute)).withSampledValue(sample));
    }

    private MeterValuesRequest unassigned(DateTime timestamp, String value) {
        var sample = new SampledValue()
            .withValue(value)
            .withUnit(UnitOfMeasure.WH)
            .withMeasurand(Measurand.ENERGY_ACTIVE_IMPORT_REGISTER);
        return new MeterValuesRequest()
            .withConnectorId(1)
            .withMeterValue(new MeterValue().withTimestamp(timestamp).withSampledValue(sample));
    }

    private void assertEnergy(int transactionPk, Long energyWh, int revision, EnergyReviewReason... reasons) {
        var energy = energyRepository.find(transactionPk).orElseThrow();
        assertEquals(energyWh, energy.energyWh());
        assertEquals(revision, energy.revision());
        assertEquals(Set.of(reasons), energy.reviewReasons());
    }

    private static void runConcurrently(int times, Runnable runnable) {
        try (var executor = Executors.newFixedThreadPool(8)) {
            var futures = new ArrayList<CompletableFuture<Void>>();
            for (int i = 0; i < times; i++) {
                futures.add(CompletableFuture.runAsync(runnable, executor));
            }
            futures.forEach(CompletableFuture::join);
        }
    }

    private static List<String> zipEntries(byte[] zip) throws IOException {
        var names = new ArrayList<String>();
        try (var in = new ZipInputStream(new ByteArrayInputStream(zip))) {
            ZipEntry entry;
            while ((entry = in.getNextEntry()) != null) {
                names.add(entry.getName());
            }
        }
        return names;
    }
}
