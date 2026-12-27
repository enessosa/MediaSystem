package de.mediasystem.backend.api.action;

import jakarta.validation.constraints.NotBlank;

public record Login(
        @NotBlank String identifier,
        @NotBlank String password) { }
