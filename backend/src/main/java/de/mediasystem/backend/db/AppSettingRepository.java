package de.mediasystem.backend.db;

import de.mediasystem.backend.model.AppSettingEntity;
import lombok.NonNull;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppSettingRepository extends JpaRepository<@NonNull AppSettingEntity, @NonNull String> {
}
