package de.mediasystem.backend.db.repository;

import de.mediasystem.backend.db.entity.SourceEntity;
import de.mediasystem.backend.model.MediaType;
import de.mediasystem.backend.model.SourceType;
import lombok.NonNull;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SourceRepository extends JpaRepository<@NonNull SourceEntity, @NonNull Long> {

    /**
     * Duplikat-Prüfung Ebene 1: existiert dieses externe Medium global bereits?
     * @param sourceType die Herkunfts-API
     * @param externalId die externe ID bei dieser Herkunfts-API
     * @param mediaType der Medientyp, da TMDB-IDs nur innerhalb von Filmen bzw. Serien eindeutig sind
     * @return der bestehende SourceEntity-Eintrag, falls vorhanden
     */
    Optional<SourceEntity> findBySourceTypeAndExternalIdAndMediaType(SourceType sourceType, String externalId,
                                                                MediaType mediaType);

    // boolean existsBySourceTypeAndExternalId(SourceType sourceType, String externalId);
}
