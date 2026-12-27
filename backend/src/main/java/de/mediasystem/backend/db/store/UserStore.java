package de.mediasystem.backend.db.store;

import de.mediasystem.backend.db.entity.AdminEntity;
import de.mediasystem.backend.db.entity.UserEntity;
import de.mediasystem.backend.db.repository.UserRepository;
import de.mediasystem.backend.model.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Speichert Nutzer. Nur hier werden {@link User} und {@link UserEntity} ineinander umgewandelt. Auch der
 * Passwort-Hash bleibt hier: Passwörter werden in dieser Klasse gehasht und verglichen. Einzige Ausnahme sind
 * die {@link UserDetails}, über die Spring Security das Passwort beim Login selbst prüft.
 */
@Component
@Transactional
public class UserStore {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserStore(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public long count() {
        return userRepository.count();
    }

    public long countAdmins() {
        return userRepository.countAdmins();
    }

    public boolean existsByUsername(String username) {
        return userRepository.existsByUsername(username);
    }

    public Optional<User> findByUsername(String username) {
        return userRepository.findByUsername(username).map(UserStore::toResource);
    }

    /**
     * Lädt die Login-Daten für Spring Security. Admins bekommen zusätzlich zu USER die Rolle ADMIN.
     * @param username der Username
     * @return die Login-Daten samt Passwort-Hash, falls es den Nutzer gibt
     */
    public Optional<UserDetails> findUserDetails(String username) {
        return userRepository.findByUsername(username).map(UserStore::toUserDetails);
    }

    /**
     * Legt einen Nutzer an und speichert von seinem Passwort nur den Hash.
     * @param username der Username
     * @param password das Passwort im Klartext
     * @param admin ob der Nutzer Admin wird
     * @return der gespeicherte Nutzer mit seiner id
     */
    public User create(String username, String password, boolean admin) {
        UserEntity entity = admin ? new AdminEntity() : new UserEntity();
        entity.setUsername(username);
        entity.setPasswordHash(passwordEncoder.encode(password));
        return toResource(userRepository.save(entity));
    }

    /**
     * Prüft ein Passwort. BCrypt-Hashes enthalten einen zufälligen Salt, deshalb wird mit matches() verglichen
     * statt mit equals().
     * @param userId der Nutzer
     * @param password das eingegebene Passwort im Klartext
     * @return true, wenn es stimmt
     */
    public boolean passwordMatches(Long userId, String password) {
        return passwordEncoder.matches(password, userRepository.findById(userId).orElseThrow().getPasswordHash());
    }

    /**
     * Speichert den Hash eines neuen Passworts. Das alte Passwort muss vorher geprüft worden sein.
     * @param userId der Nutzer
     * @param newPassword das neue Passwort im Klartext
     */
    public void changePassword(Long userId, String newPassword) {
        UserEntity entity = userRepository.findById(userId).orElseThrow();
        entity.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(entity);
    }

    /**
     * Löscht einen Nutzer. Seine Einträge und Roadmaps löscht die Datenbank selbst (ON DELETE CASCADE).
     * @param userId der Nutzer
     */
    public void delete(Long userId) {
        userRepository.deleteById(userId);
    }

    /**
     * Ob jemand Admin ist, steht nur in der Klasse der Entity: Hibernate liefert je nach Discriminator-Spalte
     * "role" tatsächlich eine AdminEntity oder eine UserEntity.
     */
    private static User toResource(UserEntity entity) {
        return new User(entity.getId(), entity.getUsername(), entity instanceof AdminEntity, entity.getCreatedAt());
    }

    private static UserDetails toUserDetails(UserEntity entity) {
        String[] roles = entity instanceof AdminEntity ? new String[] {"USER", "ADMIN"} : new String[] {"USER"};
        // voller Pfad, weil User hier schon die eigene Ressource ist
        return org.springframework.security.core.userdetails.User.builder()
                .username(entity.getUsername())
                .password(entity.getPasswordHash())
                .roles(roles)
                .build();
    }
}
