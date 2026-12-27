package de.mediasystem.backend.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Ein Eintrag in der Liste eines Nutzers, so wie die API ihn empfängt und ausgibt. Den Besitzer enthält er
 * bewusst nicht. Beim Ändern zählen nur status, rating und note, alles andere vergibt der Server.
 * Gespeichert wird er als {@link UserEntryEntity}.
 */
@Getter
@Setter
@NoArgsConstructor
public class UserEntry {

    private Long id;

    @NotNull
    private Status status;

    /** Optionales Rating 1..10; {@code null} = nicht bewertet. */
    @Min(1)
    @Max(10)
    private Integer rating;

    private String note;

    private Instant addedAt;

    /** Ohne {@code @Valid}, weil das Medium eines Eintrags beim Ändern ignoriert wird. */
    private MediaItem mediaItem;
}
