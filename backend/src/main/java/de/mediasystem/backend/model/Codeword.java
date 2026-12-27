package de.mediasystem.backend.model;

import jakarta.validation.constraints.NotBlank;

/**
 * Das Signup-Codewort, so wie die API es empfängt und ausgibt. Beim Setzen ist es Pflicht; in der Ausgabe ist
 * es {@code null}, wenn keins gesetzt ist (Registrierung offen).
 */
public record Codeword(@NotBlank String codeword) { }
