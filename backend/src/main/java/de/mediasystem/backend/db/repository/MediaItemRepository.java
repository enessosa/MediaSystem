package de.mediasystem.backend.db.repository;

import de.mediasystem.backend.db.entity.MediaItemEntity;
import lombok.NonNull;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MediaItemRepository extends JpaRepository<@NonNull MediaItemEntity, @NonNull Long> {
}
