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
package de.rwth.idsg.steve.web.api;

import de.rwth.idsg.steve.SteveException;
import de.rwth.idsg.steve.web.DateTimeEditor;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.joda.time.DateTime;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.List;
import java.util.Map;

/**
 * Global REST exception handler covering all v1 API controllers (AF-001, AF-002, AF-010).
 *
 * <p>Returns RFC 7807 fields ({@code type}, {@code title}, {@code status}, {@code detail},
 * {@code instance}, {@code errors}) alongside backward-compatible SteVe fields
 * ({@code timestamp}, {@code error}, {@code message}, {@code path}), without leaking internal
 * SQL queries, stacktraces, or Java class names.</p>
 *
 * @author Sevket Goekay <sevketgokay@gmail.com>
 * @since 13.09.2022
 */
@RestControllerAdvice(basePackages = {
    "de.rwth.idsg.steve.web.api",
    "de.rwth.idsg.steve.identity.web",
    "de.rwth.idsg.steve.payment.web",
    "de.rwth.idsg.steve.web.realtime",
    "de.rwth.idsg.steve.ocpi.web"
})
@Slf4j
public class ApiControllerAdvice {

    @InitBinder
    public void binder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
        binder.registerCustomEditor(DateTime.class, DateTimeEditor.forApi());
    }

    @ExceptionHandler(BindException.class)
    @ResponseStatus(value = HttpStatus.BAD_REQUEST)
    public ApiErrorResponse handleBindException(HttpServletRequest req, BindException exception) {
        String url = req.getRequestURL().toString();
        log.warn("Validation error on {}: {} error(s)", url, exception.getErrorCount());
        List<Map<String, String>> fieldErrors = exception.getBindingResult().getFieldErrors().stream()
            .map(ApiControllerAdvice::toFieldErrorMap)
            .toList();
        return createResponse(
            url,
            HttpStatus.BAD_REQUEST,
            "Dados inválidos na requisição. Verifique os campos informados.",
            fieldErrors
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(value = HttpStatus.BAD_REQUEST)
    public ApiErrorResponse handleUnreadableBody(HttpServletRequest req, HttpMessageNotReadableException exception) {
        String url = req.getRequestURL().toString();
        log.warn("Unreadable JSON payload on {}: {}", url, exception.getMostSpecificCause().getMessage());
        return createResponse(
            url,
            HttpStatus.BAD_REQUEST,
            "Corpo JSON inválido ou com campos obrigatórios ausentes/incorretos."
        );
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    @ResponseStatus(value = HttpStatus.BAD_REQUEST)
    public ApiErrorResponse handleMissingParam(HttpServletRequest req, MissingServletRequestParameterException exception) {
        String url = req.getRequestURL().toString();
        return createResponse(
            url,
            HttpStatus.BAD_REQUEST,
            "Parâmetro obrigatório ausente: " + exception.getParameterName() + "."
        );
    }

    @ExceptionHandler(SteveException.Unauthorized.class)
    @ResponseStatus(value = HttpStatus.UNAUTHORIZED)
    public ApiErrorResponse handleUnauthorizedException(HttpServletRequest req, SteveException.Unauthorized exception) {
        String url = req.getRequestURL().toString();
        log.warn("Unauthorized request on {}: {}", url, exception.getMessage());
        return createResponse(url, HttpStatus.UNAUTHORIZED, exception.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(value = HttpStatus.FORBIDDEN)
    public ApiErrorResponse handleAccessDenied(HttpServletRequest req, AccessDeniedException exception) {
        String url = req.getRequestURL().toString();
        return createResponse(url, HttpStatus.FORBIDDEN, "Acesso negado: você não possui permissão para esta operação.");
    }

    @ExceptionHandler(SteveException.NotFound.class)
    @ResponseStatus(value = HttpStatus.NOT_FOUND)
    public ApiErrorResponse handleNotFoundException(HttpServletRequest req, SteveException.NotFound exception) {
        String url = req.getRequestURL().toString();
        log.warn("Not found on {}: {}", url, exception.getMessage());
        return createResponse(url, HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(SteveException.AlreadyExists.class)
    @ResponseStatus(value = HttpStatus.UNPROCESSABLE_ENTITY)
    public ApiErrorResponse handleAlreadyExistsException(HttpServletRequest req, SteveException.AlreadyExists exception) {
        String url = req.getRequestURL().toString();
        log.warn("Conflict/AlreadyExists on {}: {}", url, exception.getMessage());
        return createResponse(url, HttpStatus.UNPROCESSABLE_ENTITY, exception.getMessage());
    }

    @ExceptionHandler(SteveException.BadRequest.class)
    @ResponseStatus(value = HttpStatus.BAD_REQUEST)
    public ApiErrorResponse handleBadRequestException(HttpServletRequest req, SteveException.BadRequest exception) {
        String url = req.getRequestURL().toString();
        log.warn("Bad request on {}: {}", url, exception.getMessage());
        return createResponse(url, HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(value = HttpStatus.BAD_REQUEST)
    public ApiErrorResponse handleMethodArgumentTypeMismatchException(HttpServletRequest req, MethodArgumentTypeMismatchException exception) {
        String url = req.getRequestURL().toString();
        log.warn("Type mismatch on {} param '{}'", url, exception.getName());
        return createResponse(
            url,
            HttpStatus.BAD_REQUEST,
            "Valor inválido para o parâmetro '" + exception.getName() + "'."
        );
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    @ResponseStatus(value = HttpStatus.METHOD_NOT_ALLOWED)
    public ApiErrorResponse handleMethodNotAllowed(HttpServletRequest req, HttpRequestMethodNotSupportedException exception) {
        String url = req.getRequestURL().toString();
        return createResponse(url, HttpStatus.METHOD_NOT_ALLOWED, "Método HTTP não permitido para este endpoint.");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    @ResponseStatus(value = HttpStatus.UNSUPPORTED_MEDIA_TYPE)
    public ApiErrorResponse handleUnsupportedMediaType(HttpServletRequest req, HttpMediaTypeNotSupportedException exception) {
        String url = req.getRequestURL().toString();
        return createResponse(url, HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Tipo de conteúdo (Content-Type) não suportado.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(value = HttpStatus.CONFLICT)
    public ApiErrorResponse handleDataIntegrityViolation(HttpServletRequest req, DataIntegrityViolationException exception) {
        String url = req.getRequestURL().toString();
        log.warn("Data integrity violation on {}", url);
        return createResponse(
            url,
            HttpStatus.CONFLICT,
            "Conflito de integridade de dados: registro duplicado ou referência inválida."
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(value = HttpStatus.BAD_REQUEST)
    public ApiErrorResponse handleIllegalArgument(HttpServletRequest req, IllegalArgumentException exception) {
        String url = req.getRequestURL().toString();
        log.warn("Invalid argument on {}: {}", url, exception.getMessage());
        return createResponse(
            url,
            HttpStatus.BAD_REQUEST,
            "Parâmetro ou valor inválido na requisição."
        );
    }

    @ExceptionHandler(ConstraintViolationException.class)
    @ResponseStatus(value = HttpStatus.BAD_REQUEST)
    public ApiErrorResponse handleConstraintViolation(HttpServletRequest req, ConstraintViolationException exception) {
        String url = req.getRequestURL().toString();
        List<Map<String, String>> fieldErrors = exception.getConstraintViolations().stream()
            .map(ApiControllerAdvice::toConstraintErrorMap)
            .toList();
        return createResponse(
            url,
            HttpStatus.BAD_REQUEST,
            "Dados inválidos na requisição. Verifique os parâmetros informados.",
            fieldErrors
        );
    }

    @ExceptionHandler(NoResourceFoundException.class)
    @ResponseStatus(value = HttpStatus.NOT_FOUND)
    public ApiErrorResponse handleNoResourceFound(HttpServletRequest req, NoResourceFoundException exception) {
        String url = req.getRequestURL().toString();
        return createResponse(url, HttpStatus.NOT_FOUND, "Recurso não encontrado.");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiErrorResponse> handleMaxUploadSize(HttpServletRequest req, MaxUploadSizeExceededException exception) {
        String url = req.getRequestURL().toString();
        HttpStatus status = HttpStatus.valueOf(413);
        return ResponseEntity.status(status).body(
            createResponse(url, status, "O tamanho do payload excede o limite permitido.")
        );
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(value = HttpStatus.INTERNAL_SERVER_ERROR)
    public ApiErrorResponse handleException(HttpServletRequest req, Exception exception) {
        String url = req.getRequestURL().toString();
        log.error("Unhandled exception on {}", url, exception);
        // AF-001 (CWE-209): Never leak internal SQL, stacktraces, or exception details to API clients.
        return createResponse(
            url,
            HttpStatus.INTERNAL_SERVER_ERROR,
            "Erro interno inesperado ao processar a solicitação."
        );
    }

    public static ApiErrorResponse createResponse(String url, HttpStatus status, String message) {
        return createResponse(url, status, message, List.of());
    }

    public static ApiErrorResponse createResponse(
            String url,
            HttpStatus status,
            String message,
            List<Map<String, String>> errors) {
        ApiErrorResponse result = new ApiErrorResponse();

        result.setTimestamp(DateTime.now());
        result.setStatus(status.value());
        result.setError(status.getReasonPhrase());
        result.setMessage(message);
        result.setPath(url);
        result.setType("https://projetoev.local/problems/" + status.value());
        result.setTitle(status.getReasonPhrase());
        result.setDetail(message);
        result.setInstance(url);
        result.setErrors(errors == null ? List.of() : errors);

        return result;
    }

    private static Map<String, String> toFieldErrorMap(FieldError fe) {
        String msg = fe.getDefaultMessage() == null ? "Valor inválido." : fe.getDefaultMessage();
        return Map.of("field", fe.getField(), "message", msg);
    }

    private static Map<String, String> toConstraintErrorMap(ConstraintViolation<?> cv) {
        String field = cv.getPropertyPath() == null ? "param" : cv.getPropertyPath().toString();
        String msg = cv.getMessage() == null ? "Valor inválido." : cv.getMessage();
        return Map.of("field", field, "message", msg);
    }

    @Data
    public static class ApiErrorResponse {
        private DateTime timestamp;
        private int status;
        private String error;
        private String message;
        private String path;
        private String type;
        private String title;
        private String detail;
        private String instance;
        private List<Map<String, String>> errors;
    }

}
