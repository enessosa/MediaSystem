package de.mediasystem.backend.db.repository;

import de.mediasystem.backend.db.entity.AppSettingEntity;
import lombok.NonNull;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppSettingRepository extends JpaRepository<@NonNull AppSettingEntity, @NonNull String> {
}
