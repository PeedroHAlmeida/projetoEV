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
package de.rwth.idsg.steve.web.controller;

import de.rwth.idsg.steve.identity.Roles;
import de.rwth.idsg.steve.utils.LogFileRetriever;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * @author Sevket Goekay <sevketgokay@gmail.com>
 * @since 15.08.2014
 */
@Slf4j
@Controller
@PreAuthorize("hasAuthority('" + Roles.ADMIN + "')")
@RequestMapping(value = "/manager")
public class LogController {

    private static final int MAX_PREVIEW_LINES = 500;

    @GetMapping("/log")
    public String logPage(Model model) {
        Optional<Path> pathOpt = LogFileRetriever.INSTANCE.getPath();
        if (pathOpt.isPresent() && Files.isRegularFile(pathOpt.get())) {
            Path path = pathOpt.get();
            model.addAttribute("logAvailable", true);
            model.addAttribute("logFilePath", path.toAbsolutePath().toString());
            model.addAttribute("logLines", readTailLines(path, MAX_PREVIEW_LINES));
        } else {
            model.addAttribute("logAvailable", false);
            model.addAttribute("logFilePath", "");
            model.addAttribute("logLines", "");
        }
        return "log";
    }

    @GetMapping("/log/raw")
    public void logRaw(HttpServletResponse response) {
        response.setContentType("text/plain;charset=UTF-8");

        try (PrintWriter writer = response.getWriter()) {
            Optional<Path> p = LogFileRetriever.INSTANCE.getPath();
            if (p.isPresent() && Files.isRegularFile(p.get())) {
                try (Stream<String> lines = Files.lines(p.get(), StandardCharsets.UTF_8)) {
                    lines.forEach(writer::println);
                }
            } else {
                writer.write(LogFileRetriever.INSTANCE.getErrorMessage());
            }
        } catch (IOException e) {
            log.error("Exception happened", e);
        }
    }

    public String getLogFilePath() {
        return LogFileRetriever.INSTANCE.getLogFilePathOrErrorMessage();
    }

    private static String readTailLines(Path path, int maxLines) {
        Deque<String> tail = new ArrayDeque<>(maxLines + 1);
        try (Stream<String> lines = Files.lines(path, StandardCharsets.UTF_8)) {
            lines.forEach(line -> {
                if (tail.size() >= maxLines) {
                    tail.pollFirst();
                }
                tail.addLast(line);
            });
        } catch (IOException e) {
            log.error("Failed reading log file preview", e);
            return "";
        }
        return String.join("\n", tail);
    }

}
