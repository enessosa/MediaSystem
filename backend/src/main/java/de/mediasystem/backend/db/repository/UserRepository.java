package de.mediasystem.backend.db.repository;

import de.mediasystem.backend.db.entity.UserEntity;
import lombok.NonNull;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface UserRepository extends JpaRepository<@NonNull UserEntity, @NonNull Long> {

    Optional<UserEntity> findByUsername(String username);

    boolean existsByUsername(String username);

    /**
     * Anzahl Admins. AdminEntity hat kein eigenes Feld, sondern ist eine eigene Entity-Klasse (Single-Table-Inheritance),
     * deshalb per JPQL über die Klasse statt als abgeleitete Methode wie countByRole.
     * @return Anzahl der Admins
     */
    @Query("select count(a) from AdminEntity a")
    long countAdmins();
}
