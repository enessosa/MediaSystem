package de.mediasystem.backend.db.repository;

import de.mediasystem.backend.db.entity.UserEntryEntity;
import lombok.NonNull;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserEntryRepository extends JpaRepository<@NonNull UserEntryEntity, @NonNull Long> {

    List<UserEntryEntity> findByUserId(Long userId);

    /**
     * Eintrag eines bestimmten Nutzers. Einträge anderer Nutzer gelten als nicht vorhanden.
     * @param id der Eintrag
     * @param userId der Besitzer
     * @return der Eintrag, falls er existiert und dem Nutzer gehört
     */
    Optional<UserEntryEntity> findByIdAndUserId(Long id, Long userId);

    /**
     * Duplikat-Prüfung Ebene 2: existiert für diesen Nutzer bereits ein Eintrag zu diesem Medium?
     * @param userId der Nutzer
     * @param mediaItemId das Medium
     * @return true, falls bereits ein Eintrag existiert
     */
    boolean existsByUserIdAndMediaItemId(Long userId, Long mediaItemId);
}
