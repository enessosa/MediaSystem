package de.mediasystem.backend.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Ein Medium, so wie die API es empfängt und ausgibt und wie Provider und Services damit arbeiten.
 * Gespeichert wird es als {@link MediaItemEntity}.
 */
@Getter
@Setter
@NoArgsConstructor
public class MediaItem {

    /** Eigene ID; {@code null}, solange das Medium nicht gespeichert ist (z.B. bei Suchtreffern). */
    private Long id;

    @NotBlank
    private String title;

    private String description;

    private Integer releaseYear;

    @NotNull
    private MediaType mediaType;

    private String creator;

    private String coverUrl;

    @NotNull
    private SourceType sourceType;

    /** ID beim Provider; fehlt nur bei selbst angelegten Medien (MANUAL). */
    private String externalId;

    /**
     * externalId ist nur für SourceType.MANUAL optional (kein externes Original zum Referenzieren) -
     * bei jedem anderen SourceType muss es vorhanden sein, sonst könnte weder dedupliziert noch später
     * per fetchById nachgeschlagen werden. Spiegelt den DB-Constraint chk_external_id_present.
     * @return true, wenn die Kombination aus sourceType und externalId gültig ist
     */
    @JsonIgnore
    @AssertTrue(message = "externalId darf nur bei SourceType.MANUAL fehlen")
    public boolean isExternalIdPresentUnlessManual() {
        return sourceType == null || sourceType == SourceType.MANUAL
                || (externalId != null && !externalId.isBlank());
    }
}
