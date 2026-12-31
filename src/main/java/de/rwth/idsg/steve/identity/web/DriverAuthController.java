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
package de.rwth.idsg.steve.identity.web;

import de.rwth.idsg.steve.identity.DriverAuthService;
import de.rwth.idsg.steve.identity.InMemoryRateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;

/**
 * Public driver authentication REST endpoints (/api/v1/auth/**) with per-IP rate limiting (C-02 / AUD-004).
 */
@RestController
@RequestMapping(value = "/api/v1/auth", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class DriverAuthController {

    private final DriverAuthService authService;
    private final InMemoryRateLimiter rateLimiter = new InMemoryRateLimiter(15, Duration.ofMinutes(1), Clock.systemUTC());

    public record RegisterRequest(@NotBlank @Email String email, @NotBlank String password) {
    }

    public record TokenRequest(@NotBlank String token) {
    }

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {
    }

    public record RefreshRequest(@NotBlank String refreshToken) {
    }

    public record ForgotPasswordRequest(@NotBlank @Email String email) {
    }

    public record ResetPasswordRequest(@NotBlank String token, @NotBlank String newPassword) {
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(
            HttpServletRequest request,
            @Valid @RequestBody RegisterRequest req) {
        if (!rateLimiter.tryAcquire("reg:" + clientKey(request))) {
            return tooManyRequests();
        }
        var result = authService.register(req.email(), req.password(), 1L);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
            "accountId", result.accountId(),
            "message", "Cadastro criado. Verifique seu e-mail para ativar a conta."
        ));
    }

    @PostMapping("/verify-email")
    public ResponseEntity<Map<String, String>> verifyEmail(@Valid @RequestBody TokenRequest req) {
        authService.verifyEmail(req.token());
        return ResponseEntity.ok(Map.of("message", "E-mail verificado com sucesso."));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
            HttpServletRequest request,
            @Valid @RequestBody LoginRequest req) {
        if (!rateLimiter.tryAcquire("login:" + clientKey(request))) {
            return tooManyRequests();
        }
        return ResponseEntity.ok(authService.login(req.email(), req.password()));
    }

    @PostMapping("/refresh")
    public ResponseEntity<DriverAuthService.TokenPair> refresh(@Valid @RequestBody RefreshRequest req) {
        return ResponseEntity.ok(authService.refresh(req.refreshToken()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(@Valid @RequestBody RefreshRequest req) {
        authService.logout(req.refreshToken());
        return ResponseEntity.ok(Map.of("message", "Sessão encerrada com sucesso."));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(
            HttpServletRequest request,
            @Valid @RequestBody ForgotPasswordRequest req) {
        if (!rateLimiter.tryAcquire("forgot:" + clientKey(request))) {
            return tooManyRequests();
        }
        authService.requestPasswordReset(req.email());
        return ResponseEntity.ok(Map.of(
            "message", "Se o e-mail estiver cadastrado, enviaremos instruções para redefinição de senha."
        ));
    }

    private static String clientKey(HttpServletRequest request) {
        return request == null || request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr();
    }

    private static ResponseEntity<Map<String, Object>> tooManyRequests() {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(Map.of(
            "status", 429,
            "message", "Muitas tentativas em sequência. Aguarde um minuto e tente novamente."
        ));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, String>> resetPassword(@Valid @RequestBody ResetPasswordRequest req) {
        authService.resetPassword(req.token(), req.newPassword());
        return ResponseEntity.ok(Map.of("message", "Senha redefinida com sucesso."));
    }
}
