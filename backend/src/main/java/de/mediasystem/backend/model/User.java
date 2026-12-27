package de.mediasystem.backend.model;

import java.time.Instant;

/**
 * Ein Nutzer, so wie die API ihn ausgibt und wie die Services damit arbeiten. Passwort und Hash enthält er
 * bewusst nicht.
 */
public record User(
        Long id,
        String username,
        boolean admin,
        Instant createdAt) { }
