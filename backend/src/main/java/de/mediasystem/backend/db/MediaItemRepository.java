package de.mediasystem.backend.db;

import de.mediasystem.backend.model.MediaItemEntity;
import lombok.NonNull;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MediaItemRepository extends JpaRepository<@NonNull MediaItemEntity, @NonNull Long> {
}
