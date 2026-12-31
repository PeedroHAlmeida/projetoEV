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
package de.rwth.idsg.steve.identity;

import de.rwth.idsg.steve.SteveException;
import de.rwth.idsg.steve.service.MailService;
import de.rwth.idsg.steve.tenant.TenantContext;
import lombok.extern.slf4j.Slf4j;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;

/**
 * Driver (customer) registration, email verification, login, refresh rotation, logout,
 * and password reset service (C-02 / AF-008 / AF-021 / AF-028).
 *
 * <p>Security invariants:
 * <ul>
 *   <li>Passwords hashed exclusively with BCrypt with constant-time dummy verification on login.</li>
 *   <li>Refresh tokens and verification/reset tokens stored exclusively as SHA-256 hex hashes
 *       and consumed atomically inside transactions.</li>
 *   <li>Zero PII (email/passwords/tokens) written to logs.</li>
 *   <li>Generic responses on login (401) and forgot-password to prevent email enumeration.</li>
 * </ul></p>
 */
@Slf4j
@Service
public class DriverAuthService {

    public static final String PURPOSE_VERIFY_EMAIL = "VERIFY_EMAIL";
    public static final String PURPOSE_RESET_PASSWORD = "RESET_PASSWORD";

    private static final long VERIFICATION_TTL_SECONDS = 3600L; // 60 minutes
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    // Pre-computed BCrypt hash used to equalize response latency when an email does not exist (AF-008).
    private static final String DUMMY_BCRYPT_HASH =
        "$2a$10$7EqJtq98hPqEX7fNZaFWoOHi6cT3dM3wS7u2c0wF8rH9cK9vC1i9u";

    private final DSLContext dsl;
    private final PasswordEncoder passwordEncoder;
    private final DriverJwtService jwtService;
    private final ObjectProvider<MailService> mailServiceProvider;

    @Autowired
    public DriverAuthService(
            DSLContext dsl,
            PasswordEncoder passwordEncoder,
            DriverJwtService jwtService,
            ObjectProvider<MailService> mailServiceProvider) {
        this.dsl = dsl;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.mailServiceProvider = mailServiceProvider;
    }

    public DriverAuthService(DSLContext dsl, PasswordEncoder passwordEncoder, DriverJwtService jwtService) {
        this(dsl, passwordEncoder, jwtService, null);
    }

    public record RegisterResult(long accountId, String verificationToken, Instant verificationExpiresAt) {
    }

    public record TokenPair(String accessToken, String refreshToken, long expiresInSeconds) {
    }

    @Transactional
    public RegisterResult register(String email, String rawPassword, long tenantId) {
        String normalizedEmail = normalizeEmail(email);
        PasswordPolicyValidator.requireStrongPassword(rawPassword);

        Record existingRec = dsl.fetchOne(
            "SELECT COUNT(*) FROM customer_account WHERE tenant_id = ? AND email = ?",
            tenantId,
            normalizedEmail
        );
        Integer existing = existingRec == null ? 0 : existingRec.get(0, Integer.class);
        if (existing != null && existing > 0) {
            throw new SteveException.AlreadyExists("Já existe uma conta cadastrada para %s.", "este e-mail");
        }

        String passwordHash = passwordEncoder.encode(rawPassword);
        try {
            // Provision linked OCPP user (with empty non-null first/last name to prevent "null null" in UI — AF-021)
            dsl.execute(
                "INSERT INTO `user` (first_name, last_name, e_mail) VALUES ('', '', ?)",
                normalizedEmail
            );
            Record userRec = dsl.fetchOne("SELECT LAST_INSERT_ID()");
            Integer userPk = userRec == null ? null : userRec.get(0, Integer.class);

            dsl.execute(
                "INSERT INTO customer_account (user_pk, email, password_hash, email_verified, active, tenant_id) "
                    + "VALUES (?, ?, ?, FALSE, TRUE, ?)",
                userPk,
                normalizedEmail,
                passwordHash,
                tenantId
            );

            Record idRec = dsl.fetchOne(
                "SELECT customer_id FROM customer_account WHERE tenant_id = ? AND email = ?",
                tenantId,
                normalizedEmail
            );
            Long accountId = idRec == null ? null : idRec.get(0, Long.class);
            if (accountId == null) {
                throw new IllegalStateException("Falha ao criar conta de motorista.");
            }

            if (userPk != null) {
                String virtualTag = "DRV-" + accountId;
                dsl.execute(
                    "INSERT IGNORE INTO ocpp_tag (id_tag, max_active_transaction_count) VALUES (?, 1)",
                    virtualTag
                );
                Record tagRec = dsl.fetchOne("SELECT ocpp_tag_pk FROM ocpp_tag WHERE id_tag = ?", virtualTag);
                Integer tagPk = tagRec == null ? null : tagRec.get(0, Integer.class);
                if (tagPk != null) {
                    dsl.execute(
                        "INSERT IGNORE INTO user_ocpp_tag (user_pk, ocpp_tag_pk) VALUES (?, ?)",
                        userPk,
                        tagPk
                    );
                }
            }

            String rawToken = generateOpaqueToken();
            Instant expiresAt = Instant.now().plusSeconds(VERIFICATION_TTL_SECONDS);
            insertVerificationToken(accountId, PURPOSE_VERIFY_EMAIL, rawToken, expiresAt);

            sendDriverEmailSafely(
                normalizedEmail,
                "Projeto EV — Confirme seu e-mail",
                "Olá!\n\nUse o código abaixo no aplicativo Projeto EV para ativar sua conta (válido por 60 minutos):\n\n"
                    + rawToken + "\n\nSe você não solicitou este cadastro, ignore esta mensagem."
            );

            log.info("Registered driver accountId={} tenantId={}", accountId, tenantId);
            return new RegisterResult(accountId, rawToken, expiresAt);
        } catch (DataIntegrityViolationException ex) {
            throw new SteveException.AlreadyExists("Já existe uma conta cadastrada para %s.", "este e-mail");
        }
    }

    @Transactional
    public void verifyEmail(String rawToken) {
        long accountId = consumeVerificationToken(rawToken, PURPOSE_VERIFY_EMAIL);
        dsl.execute(
            "UPDATE customer_account SET email_verified = TRUE WHERE customer_id = ?",
            accountId
        );
        log.info("Verified email for driver accountId={}", accountId);
    }

    @Transactional
    public TokenPair login(String email, String rawPassword) {
        return login(email, rawPassword, TenantContext.getTenantId());
    }

    @Transactional
    public TokenPair login(String email, String rawPassword, long tenantId) {
        String normalizedEmail = normalizeEmail(email);
        String candidatePassword = rawPassword == null ? "" : rawPassword;
        Record rec = dsl.fetchOne(
            "SELECT customer_id, password_hash, email_verified, active, tenant_id "
                + "FROM customer_account WHERE tenant_id = ? AND email = ? LIMIT 1",
            tenantId,
            normalizedEmail
        );

        // AF-008: Always execute BCrypt verification to mitigate timing-based account enumeration.
        String storedHash = (rec == null || rec.get("password_hash", String.class) == null)
            ? DUMMY_BCRYPT_HASH
            : rec.get("password_hash", String.class);
        boolean passwordValid = passwordEncoder.matches(candidatePassword, storedHash);

        if (rec == null) {
            throw new SteveException.Unauthorized("Credenciais inválidas.");
        }
        Boolean verified = rec.get("email_verified", Boolean.class);
        Boolean active = rec.get("active", Boolean.class);
        if (!Boolean.TRUE.equals(active) || !Boolean.TRUE.equals(verified) || !passwordValid) {
            throw new SteveException.Unauthorized("Credenciais inválidas.");
        }

        long accountId = rec.get("customer_id", Long.class);
        long resolvedTenantId = rec.get("tenant_id", Long.class);
        return issueTokenPair(accountId, resolvedTenantId);
    }

    @Transactional
    public TokenPair refresh(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new SteveException.Unauthorized("Token de atualização inválido.");
        }
        String hash = sha256Hex(rawRefreshToken);
        Record rec = dsl.fetchOne(
            "SELECT rt.token_id, rt.customer_id, rt.expires_at, rt.revoked, ca.active, ca.tenant_id "
                + "FROM customer_refresh_token rt "
                + "JOIN customer_account ca ON ca.customer_id = rt.customer_id "
                + "WHERE rt.token_hash = ?",
            hash
        );

        if (rec == null) {
            throw new SteveException.Unauthorized("Token de atualização inválido ou expirado.");
        }
        long tokenId = rec.get("token_id", Long.class);
        long accountId = rec.get("customer_id", Long.class);
        long tenantId = rec.get("tenant_id", Long.class);
        Boolean revoked = rec.get("revoked", Boolean.class);
        Boolean active = rec.get("active", Boolean.class);
        Timestamp expiresTs = rec.get("expires_at", Timestamp.class);

        if (Boolean.TRUE.equals(revoked)
                || !Boolean.TRUE.equals(active)
                || expiresTs == null
                || expiresTs.toInstant().isBefore(Instant.now())) {
            throw new SteveException.Unauthorized("Token de atualização inválido ou expirado.");
        }

        // AF-008: Atomic single-use rotation prevents concurrent replay of the same refresh token.
        int updated = dsl.execute(
            "UPDATE customer_refresh_token SET revoked = TRUE, revoked_at = CURRENT_TIMESTAMP(6) "
                + "WHERE token_id = ? AND revoked = FALSE",
            tokenId
        );
        if (updated != 1) {
            throw new SteveException.Unauthorized("Token de atualização inválido ou expirado.");
        }
        return issueTokenPair(accountId, tenantId);
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        String hash = sha256Hex(rawRefreshToken);
        dsl.execute(
            "UPDATE customer_refresh_token SET revoked = TRUE, revoked_at = CURRENT_TIMESTAMP(6) "
                + "WHERE token_hash = ? AND revoked = FALSE",
            hash
        );
    }

    /**
     * Initiates password reset. Returns the raw reset token if the account exists (for email delivery),
     * or null if not found — callers MUST always return a generic success message to avoid enumeration.
     */
    @Transactional
    public String requestPasswordReset(String email) {
        return requestPasswordReset(email, TenantContext.getTenantId());
    }

    @Transactional
    public String requestPasswordReset(String email, long tenantId) {
        String normalizedEmail = normalizeEmail(email);
        Record idRec = dsl.fetchOne(
            "SELECT customer_id FROM customer_account WHERE tenant_id = ? AND email = ? AND active = TRUE LIMIT 1",
            tenantId,
            normalizedEmail
        );
        Long accountId = idRec == null ? null : idRec.get(0, Long.class);
        if (accountId == null) {
            return null;
        }
        String rawToken = generateOpaqueToken();
        insertVerificationToken(accountId, PURPOSE_RESET_PASSWORD, rawToken, Instant.now().plusSeconds(VERIFICATION_TTL_SECONDS));
        sendDriverEmailSafely(
            normalizedEmail,
            "Projeto EV — Redefinição de senha",
            "Olá!\n\nUse o código abaixo no aplicativo Projeto EV para redefinir sua senha (válido por 60 minutos):\n\n"
                + rawToken + "\n\nSe você não solicitou a redefinição, ignore esta mensagem."
        );
        log.info("Issued password reset token for driver accountId={}", accountId);
        return rawToken;
    }

    @Transactional
    public void resetPassword(String rawResetToken, String newRawPassword) {
        PasswordPolicyValidator.requireStrongPassword(newRawPassword);
        long accountId = consumeVerificationToken(rawResetToken, PURPOSE_RESET_PASSWORD);
        String newHash = passwordEncoder.encode(newRawPassword);

        dsl.execute(
            "UPDATE customer_account SET password_hash = ? WHERE customer_id = ?",
            newHash,
            accountId
        );
        // Revoke all active refresh tokens on password change
        dsl.execute(
            "UPDATE customer_refresh_token SET revoked = TRUE, revoked_at = CURRENT_TIMESTAMP(6) "
                + "WHERE customer_id = ? AND revoked = FALSE",
            accountId
        );
        log.info("Reset password and revoked all refresh tokens for driver accountId={}", accountId);
    }

    public static String sha256Hex(String rawToken) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    private TokenPair issueTokenPair(long accountId, long tenantId) {
        String accessToken = jwtService.issueAccessToken(accountId, tenantId);
        String rawRefreshToken = generateOpaqueToken();
        String refreshHash = sha256Hex(rawRefreshToken);
        Instant refreshExpiresAt = Instant.now().plusSeconds(jwtService.getRefreshTokenTtlSeconds());

        dsl.execute(
            "INSERT INTO customer_refresh_token (customer_id, token_hash, expires_at, revoked) "
                + "VALUES (?, ?, ?, FALSE)",
            accountId,
            refreshHash,
            Timestamp.from(refreshExpiresAt)
        );
        return new TokenPair(accessToken, rawRefreshToken, jwtService.getAccessTokenTtlSeconds());
    }

    private void insertVerificationToken(long accountId, String purpose, String rawToken, Instant expiresAt) {
        dsl.execute(
            "INSERT INTO customer_verification_token (customer_id, purpose, token_hash, expires_at, consumed) "
                + "VALUES (?, ?, ?, ?, FALSE)",
            accountId,
            purpose,
            sha256Hex(rawToken),
            Timestamp.from(expiresAt)
        );
    }

    private long consumeVerificationToken(String rawToken, String expectedPurpose) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new SteveException.BadRequest("Token inválido ou expirado.");
        }
        String hash = sha256Hex(rawToken);
        Record rec = dsl.fetchOne(
            "SELECT token_id, customer_id, expires_at, consumed "
                + "FROM customer_verification_token WHERE token_hash = ? AND purpose = ?",
            hash,
            expectedPurpose
        );
        if (rec == null) {
            throw new SteveException.BadRequest("Token inválido ou expirado.");
        }
        Boolean consumed = rec.get("consumed", Boolean.class);
        Timestamp expiresTs = rec.get("expires_at", Timestamp.class);
        if (Boolean.TRUE.equals(consumed) || expiresTs == null || expiresTs.toInstant().isBefore(Instant.now())) {
            throw new SteveException.BadRequest("Token inválido ou expirado.");
        }
        long tokenId = rec.get("token_id", Long.class);
        long accountId = rec.get("customer_id", Long.class);
        // AF-008: Atomic single-use token consumption
        int updated = dsl.execute(
            "UPDATE customer_verification_token SET consumed = TRUE, consumed_at = CURRENT_TIMESTAMP(6) "
                + "WHERE token_id = ? AND consumed = FALSE",
            tokenId
        );
        if (updated != 1) {
            throw new SteveException.BadRequest("Token inválido ou expirado.");
        }
        return accountId;
    }

    private void sendDriverEmailSafely(String recipientEmail, String subject, String body) {
        MailService mailService = mailServiceProvider == null ? null : mailServiceProvider.getIfAvailable();
        if (mailService == null) {
            return;
        }
        try {
            var settings = mailService.getSettings();
            if (settings != null && Boolean.TRUE.equals(settings.getEnabled())) {
                mailService.send(subject, body, List.of(recipientEmail));
            }
        } catch (Exception ex) {
            // Never log recipient email or verification/reset token; never break registration flow if SMTP fails
            log.warn("Could not dispatch driver transactional email (subject='{}'): {}", subject, ex.getClass().getSimpleName());
        }
    }

    private static String normalizeEmail(String email) {
        if (email == null || email.isBlank() || !email.contains("@")) {
            throw new SteveException.BadRequest("Informe um endereço de e-mail válido.");
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static String generateOpaqueToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
