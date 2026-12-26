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
package de.rwth.idsg.steve.service;

import de.rwth.idsg.steve.repository.DataImportExportRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@ExtendWith(OutputCaptureExtension.class)
public class DataImportExportServiceTest {

    private static final String WARNING = "The archive has no data for table 'transaction_energy'";

    private final DataImportExportService service =
        new DataImportExportService(Mockito.mock(DataImportExportRepository.class));

    @Test
    public void importOfOlderArchiveWarns(CapturedOutput output) throws IOException {
        service.importZip(zip("transaction_start.csv"));

        Assertions.assertTrue(output.getAll().contains(WARNING));
    }

    @Test
    public void importOfCompleteArchiveDoesNotWarn(CapturedOutput output) throws IOException {
        service.importZip(zip("transaction_start.csv", "transaction_energy.csv"));

        Assertions.assertFalse(output.getAll().contains(WARNING));
    }

    private static MockMultipartFile zip(String... entries) throws IOException {
        var bytes = new ByteArrayOutputStream();
        try (var out = new ZipOutputStream(bytes)) {
            for (String entry : entries) {
                out.putNextEntry(new ZipEntry(entry));
                out.closeEntry();
            }
        }
        return new MockMultipartFile("file", "data.zip", "application/zip", bytes.toByteArray());
    }
}
