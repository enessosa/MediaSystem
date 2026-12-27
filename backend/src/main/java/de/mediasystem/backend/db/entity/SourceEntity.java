package de.mediasystem.backend.db.entity;

import de.mediasystem.backend.model.MediaType;
import de.mediasystem.backend.model.SourceType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "media_source",
        uniqueConstraints = @UniqueConstraint(name = "uq_media_source",
                columnNames = {"source_type", "external_id", "media_type"}))
@Getter
@Setter
@NoArgsConstructor
public class SourceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "media_item_id", nullable = false)
    private MediaItemEntity mediaItem;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, length = 20)
    private SourceType sourceType;

    @Column(name = "external_id", length = 100)
    private String externalId;

    /**
     * Typ des MediaItems, hier als Teil des Schlüssels: TMDB zählt Filme und Serien getrennt, dieselbe
     * externalId kann also für einen Film und für eine Serie stehen. Wird beim Speichern übernommen.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "media_type", nullable = false, length = 20)
    private MediaType mediaType;

    @PrePersist
    void onCreate() {
        mediaType = mediaItem.getMediaType();
    }
}
