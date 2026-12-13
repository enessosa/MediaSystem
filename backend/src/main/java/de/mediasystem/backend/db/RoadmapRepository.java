package de.mediasystem.backend.db;

import de.mediasystem.backend.model.Roadmap;
import de.mediasystem.backend.model.RoadmapScope;
import lombok.NonNull;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoadmapRepository extends JpaRepository<@NonNull Roadmap, @NonNull Long> {

    Optional<Roadmap> findByUserIdAndScope(Long userId, RoadmapScope scope);
}
