package de.mediasystem.backend.api.action;

import jakarta.validation.constraints.NotBlank;

/**
 * Passwort ändern: das aktuelle Passwort wird zur Bestätigung mitgeschickt, damit niemand an einem
 * fremden, noch eingeloggten Rechner das Passwort ändern und den Account übernehmen kann.
 */
public record PasswordChange(
        @NotBlank String currentPassword,
        @NotBlank String newPassword) { }
