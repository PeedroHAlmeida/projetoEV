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
package de.rwth.idsg.steve.web;

import de.rwth.idsg.steve.SteveException;
import de.rwth.idsg.steve.config.SteveProperties;
import de.rwth.idsg.steve.repository.dto.ChargePointSelect;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.joda.time.DateTime;
import org.joda.time.LocalDate;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import jakarta.servlet.http.HttpServletRequest;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * @author Sevket Goekay <sevketgokay@gmail.com>
 * @since 15.08.2014
 */
@ControllerAdvice(basePackages = "de.rwth.idsg.steve.web.controller")
@Slf4j
@RequiredArgsConstructor
public class GlobalControllerAdvice {

    private final SteveProperties steveProperties;

    @InitBinder
    public void binder(WebDataBinder binder) {
        BatchInsertConverter batchInsertConverter = new BatchInsertConverter();

        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
        binder.registerCustomEditor(LocalDate.class, new LocalDateEditor());
        binder.registerCustomEditor(DateTime.class, DateTimeEditor.forMvc());
        binder.registerCustomEditor(ChargePointSelect.class, new ChargePointSelectEditor());

        binder.registerCustomEditor(List.class, "idList", batchInsertConverter);
        binder.registerCustomEditor(List.class, "mailSettings.recipients", batchInsertConverter);
    }

    @ExceptionHandler(Exception.class)
    public ModelAndView handleError(HttpServletRequest req, Exception exception) throws Exception {
        // V3-004: Never swallow Spring Security exceptions; let SecurityFilterChain return 401/403.
        if (exception instanceof AccessDeniedException || exception instanceof AuthenticationException) {
            throw exception;
        }

        String errorRefId = UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        log.error("Admin UI error ref={} path={}", errorRefId, req.getRequestURI(), exception);

        HttpStatus status = resolveStatus(exception);
        String userMessage = resolveSafeMessage(status);

        ModelAndView mav = new ModelAndView("00-error");
        mav.setStatus(status);
        mav.addObject("errorStatus", status.value());
        mav.addObject("errorMessage", userMessage);
        mav.addObject("errorRefId", errorRefId);
        return mav;
    }

    private static HttpStatus resolveStatus(Exception exception) {
        if (exception instanceof SteveException.NotFound || exception instanceof NoResourceFoundException) {
            return HttpStatus.NOT_FOUND;
        }
        if (exception instanceof SteveException.AlreadyExists
                || hasCause(exception, DataIntegrityViolationException.class)
                || hasCause(exception, SQLIntegrityConstraintViolationException.class)) {
            return HttpStatus.CONFLICT;
        }
        if (exception instanceof SteveException.BadRequest || exception instanceof IllegalArgumentException) {
            return HttpStatus.BAD_REQUEST;
        }
        if (exception instanceof SteveException.Unauthorized) {
            return HttpStatus.UNAUTHORIZED;
        }
        if (exception instanceof HttpRequestMethodNotSupportedException) {
            return HttpStatus.METHOD_NOT_ALLOWED;
        }
        return HttpStatus.INTERNAL_SERVER_ERROR;
    }

    private static String resolveSafeMessage(HttpStatus status) {
        return switch (status) {
            case NOT_FOUND -> "O recurso solicitado não foi encontrado.";
            case CONFLICT -> "Não foi possível concluir a operação: já existe um registro com os mesmos dados ou há dependências vinculadas.";
            case BAD_REQUEST -> "Dados inválidos na solicitação. Revise os campos informados e tente novamente.";
            case UNAUTHORIZED -> "Sessão expirada ou credenciais inválidas. Faça login novamente.";
            case METHOD_NOT_ALLOWED -> "Método HTTP não permitido para esta página.";
            default -> "Ocorreu um erro interno ao processar sua solicitação. Informe o código de referência ao suporte se o problema persistir.";
        };
    }

    private static boolean hasCause(Throwable throwable, Class<? extends Throwable> targetType) {
        Throwable current = throwable;
        int depth = 0;
        while (current != null && depth < 16) {
            if (targetType.isInstance(current)) {
                return true;
            }
            current = current.getCause();
            depth++;
        }
        return false;
    }

    @ModelAttribute("ocpp12Enabled")
    public boolean isOcpp12JsonEnabled() {
        return steveProperties.getOcpp().getEnabledProtocols().getV12().isEnabled();
    }

    @ModelAttribute("ocpp15Enabled")
    public boolean isOcpp15JsonEnabled() {
        return steveProperties.getOcpp().getEnabledProtocols().getV15().isEnabled();
    }

    @ModelAttribute("ocpp16Enabled")
    public boolean isOcpp16JsonEnabled() {
        return steveProperties.getOcpp().getEnabledProtocols().getV16().isEnabled();
    }
}
