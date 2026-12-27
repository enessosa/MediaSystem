package de.mediasystem.backend.api.action;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Registrierung; das Codewort wird erst ab dem 11. Nutzer geprüft und darf deshalb fehlen. */
public record Registration(
        @NotBlank @Size(min = 4, max = 15) String username,
        @NotBlank String password,
        String codeword) { }
