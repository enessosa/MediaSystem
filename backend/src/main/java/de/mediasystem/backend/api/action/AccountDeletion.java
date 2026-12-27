package de.mediasystem.backend.api.action;

import jakarta.validation.constraints.NotBlank;

/**
 * Account löschen: Bestätigung per Passwort, aus demselben Grund wie bei {@link PasswordChange}.
 */
public record AccountDeletion(@NotBlank String password) { }
