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

import com.google.common.base.Strings;
import de.rwth.idsg.steve.repository.dto.EnergyReviewReason;
import de.rwth.idsg.steve.repository.dto.EnergySource;
import de.rwth.idsg.steve.repository.dto.TransactionDetails.MeterValues;
import jooq.steve.db.enums.TransactionStopEventActor;
import jooq.steve.db.tables.records.TransactionRecord;
import jooq.steve.db.tables.records.TransactionStartRecord;
import ocpp.cs._2015._10.Location;
import ocpp.cs._2015._10.Measurand;
import ocpp.cs._2015._10.ReadingContext;
import ocpp.cs._2015._10.UnitOfMeasure;
import ocpp.cs._2015._10.ValueFormat;
import org.jetbrains.annotations.Nullable;
import org.joda.time.DateTime;
import org.joda.time.Duration;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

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

/**
 * Rules to derive the delivered energy (Wh) of a stopped transaction. Pure logic, no side effects.
 * See docs/b/energia.md.
 */
public class TransactionEnergyCalculator {

    private static final Duration CLOCK_TOLERANCE = Duration.standardMinutes(5);
    private static final BigDecimal THOUSAND = BigDecimal.valueOf(1_000);
    private static final BigDecimal REGRESSION_TOLERANCE_WH = BigDecimal.ONE;
    private static final BigDecimal MISMATCH_TOLERANCE_WH = BigDecimal.valueOf(100);
    private static final BigDecimal MISMATCH_TOLERANCE_RATIO = new BigDecimal("0.02");
    private static final long POWER_CHECK_SLACK_WH = 1_000;
    // Readings come from outside. Extreme exponents like "1e-30000000" make BigDecimal arithmetic take seconds or
    // overflow, therefore the text length, the scale and the number of integer digits are limited.
    private static final int MAX_TEXT_LENGTH = 32;
    private static final int MIN_SCALE = -15;
    private static final int MAX_SCALE = 20;
    private static final int MAX_INTEGER_DIGITS = 15;

    private final TransactionEnergyProperties properties;

    public TransactionEnergyCalculator(TransactionEnergyProperties properties) {
        this.properties = properties;
    }

    public record Result(@Nullable Long energyWh, EnergySource source, Set<EnergyReviewReason> reviewReasons) {
    }

    private record Sample(DateTime timestamp, BigDecimal wh, boolean transactionEnd) {
    }

    private record Samples(List<Sample> usable, boolean signedData, boolean phaseOnly, boolean invalid) {
    }

    public Result calculate(TransactionRecord tx,
                            @Nullable TransactionStartRecord nextTx,
                            List<MeterValues> meterValues) {
        var reasons = EnumSet.noneOf(EnergyReviewReason.class);
        boolean manual = tx.getStopEventActor() == TransactionStopEventActor.manual;

        BigDecimal start = parse(tx.getStartValue());
        if (start == null) {
            reasons.add(INVALID_METER_VALUE);
            return new Result(null, EnergySource.NONE, reasons);
        }

        Samples samples = readSamples(tx, manual, meterValues);
        if (samples.invalid()) {
            reasons.add(INVALID_SAMPLE);
        }
        if (samples.phaseOnly()) {
            reasons.add(PHASE_ONLY);
        }
        if (isRegressing(start, tx.getStartTimestamp(), samples.usable())) {
            reasons.add(METER_REGRESSION);
        }

        Result result = manual
            ? fromManualStop(tx, nextTx, start, samples, reasons)
            : fromStationStop(tx, start, samples.usable(), reasons);

        // the timestamp of a manual stop is an estimate, which can be earlier than the reading the energy comes from
        DateTime end = result.source() == EnergySource.METER_VALUES
            ? samples.usable().getLast().timestamp()
            : tx.getStopTimestamp();

        if (result.energyWh() != null && isImplausible(result.energyWh(), tx.getStartTimestamp(), end)) {
            reasons.add(IMPLAUSIBLE_VALUE);
        }
        return result;
    }

    private Result fromStationStop(TransactionRecord tx, BigDecimal start, List<Sample> samples,
                                   Set<EnergyReviewReason> reasons) {
        BigDecimal stop = parse(tx.getStopValue());
        if (stop == null) {
            reasons.add(INVALID_METER_VALUE);
            return new Result(null, EnergySource.NONE, reasons);
        }

        BigDecimal energy = stop.subtract(start);
        if (energy.signum() < 0) {
            reasons.add(METER_REGRESSION);
            return new Result(null, EnergySource.NONE, reasons);
        }

        if (start.signum() == 0 && stop.signum() == 0 && samples.isEmpty()) {
            reasons.add(ZERO_METER);
        }
        if (isMismatch(start, energy, samples)) {
            reasons.add(SAMPLES_MISMATCH);
        }
        return new Result(toWh(energy), EnergySource.STATION_STOP, reasons);
    }

    private Result fromManualStop(TransactionRecord tx, @Nullable TransactionStartRecord nextTx, BigDecimal start,
                                  Samples samples, Set<EnergyReviewReason> reasons) {
        if (!samples.usable().isEmpty()) {
            BigDecimal energy = samples.usable().getLast().wh().subtract(start);
            // after a regression we cannot know how much was delivered
            if (reasons.contains(METER_REGRESSION) || energy.signum() < 0) {
                reasons.add(METER_REGRESSION);
                return new Result(null, EnergySource.NONE, reasons);
            }
            return new Result(toWh(energy), EnergySource.METER_VALUES, reasons);
        }

        // the manual stop may have taken the meter value from the subsequent transaction
        BigDecimal stop = parse(tx.getStopValue());
        if (nextTx != null && stop != null && stop.compareTo(start) > 0
                && tx.getStopValue().equals(nextTx.getStartValue())) {
            reasons.add(NEXT_TRANSACTION_ESTIMATE);
            return new Result(toWh(stop.subtract(start)), EnergySource.NEXT_TRANSACTION, reasons);
        }

        if (samples.signedData()) {
            reasons.add(SIGNED_DATA_ONLY);
        } else if (!samples.phaseOnly()) {
            reasons.add(NO_DATA);
        }
        return new Result(null, EnergySource.NONE, reasons);
    }

    private static Samples readSamples(TransactionRecord tx, boolean manual, List<MeterValues> meterValues) {
        DateTime from = tx.getStartTimestamp().minus(CLOCK_TOLERANCE);
        // the timestamp of a manual stop is an estimate. it must not cut off readings.
        DateTime to = manual ? null : tx.getStopTimestamp().plus(CLOCK_TOLERANCE);

        List<Sample> outlet = new ArrayList<>();
        List<Sample> inlet = new ArrayList<>();
        boolean signedData = false;
        boolean phases = false;
        boolean invalid = false;

        for (MeterValues v : meterValues) {
            DateTime ts = v.getValueTimestamp();
            if (ts == null || ts.isBefore(from) || (to != null && ts.isAfter(to))) {
                continue;
            }

            if (!isEnergyRegister(v)) {
                continue;
            }

            boolean isOutlet = Strings.isNullOrEmpty(v.getLocation()) || Location.OUTLET.value().equals(v.getLocation());
            if (!isOutlet && !Location.INLET.value().equals(v.getLocation())) {
                continue;
            }

            if (ValueFormat.SIGNED_DATA.value().equals(v.getFormat())) {
                signedData = true;
                continue;
            }

            BigDecimal value = parse(v.getValue());
            if (value == null) {
                invalid = true;
                continue;
            }

            if (!Strings.isNullOrEmpty(v.getPhase())) {
                phases = true;
                continue;
            }

            if (UnitOfMeasure.K_WH.value().equals(v.getUnit())) {
                value = value.multiply(THOUSAND);
            }

            var sample = new Sample(ts, value, ReadingContext.TRANSACTION_END.value().equals(v.getReadingContext()));
            (isOutlet ? outlet : inlet).add(sample);
        }

        List<Sample> usable = outlet.isEmpty() ? inlet : outlet;
        usable.sort(Comparator.comparing(Sample::timestamp).thenComparing(Sample::wh));

        return new Samples(usable, signedData, phases && usable.isEmpty(), invalid);
    }

    private static boolean isEnergyRegister(MeterValues v) {
        boolean measurand = Strings.isNullOrEmpty(v.getMeasurand())
            || Measurand.ENERGY_ACTIVE_IMPORT_REGISTER.value().equals(v.getMeasurand());

        boolean unit = Strings.isNullOrEmpty(v.getUnit())
            || UnitOfMeasure.WH.value().equals(v.getUnit())
            || UnitOfMeasure.K_WH.value().equals(v.getUnit());

        return measurand && unit;
    }

    /**
     * meterStart is part of the sequence, such that a meter which restarts during the transaction is detected.
     */
    private static boolean isRegressing(BigDecimal start, DateTime startTimestamp, List<Sample> samples) {
        List<Sample> sequence = new ArrayList<>(samples);
        sequence.add(new Sample(startTimestamp, start, false));
        sequence.sort(Comparator.comparing(Sample::timestamp).thenComparing(Sample::wh));

        // compared with the highest value so far, such that many small drops add up
        BigDecimal highest = sequence.getFirst().wh();
        for (Sample sample : sequence) {
            if (highest.subtract(sample.wh()).compareTo(REGRESSION_TOLERANCE_WH) > 0) {
                return true;
            }
            highest = highest.max(sample.wh());
        }
        return false;
    }

    /**
     * Intermediate readings are naturally lower than meterStop, so they only contradict it when they are higher.
     * A reading of context Transaction.End must match it in both directions.
     */
    private static boolean isMismatch(BigDecimal start, BigDecimal energy, List<Sample> samples) {
        BigDecimal tolerance = MISMATCH_TOLERANCE_WH.max(energy.multiply(MISMATCH_TOLERANCE_RATIO));
        BigDecimal stop = start.add(energy);

        return samples.stream().anyMatch(sample -> {
            BigDecimal excess = sample.wh().subtract(stop);
            BigDecimal difference = sample.transactionEnd() ? excess.abs() : excess;
            return difference.compareTo(tolerance) > 0;
        });
    }

    private boolean isImplausible(long energyWh, DateTime start, DateTime end) {
        long durationMillis = Math.max(0, end.getMillis() - start.getMillis());
        double maxByPower = properties.maxAveragePowerW() * (durationMillis / 3_600_000.0) + POWER_CHECK_SLACK_WH;

        return energyWh > properties.maxSessionEnergyWh() || energyWh > maxByPower;
    }

    @Nullable
    private static BigDecimal parse(@Nullable String s) {
        if (s == null || s.length() > MAX_TEXT_LENGTH) {
            return null;
        }
        try {
            var value = new BigDecimal(s.trim());
            // the scale must be checked first: precision - scale overflows for extreme values
            boolean isSane = value.signum() >= 0
                && value.scale() >= MIN_SCALE
                && value.scale() <= MAX_SCALE
                && value.precision() - value.scale() <= MAX_INTEGER_DIGITS;
            return isSane ? value : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static long toWh(BigDecimal value) {
        return value.setScale(0, RoundingMode.DOWN).longValueExact();
    }
}
