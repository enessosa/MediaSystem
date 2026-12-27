package de.mediasystem.backend.db.repository;

import de.mediasystem.backend.db.entity.RoadmapEntity;
import de.mediasystem.backend.model.RoadmapScope;
import lombok.NonNull;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoadmapRepository extends JpaRepository<@NonNull RoadmapEntity, @NonNull Long> {

    Optional<RoadmapEntity> findByUserIdAndScope(Long userId, RoadmapScope scope);
}
