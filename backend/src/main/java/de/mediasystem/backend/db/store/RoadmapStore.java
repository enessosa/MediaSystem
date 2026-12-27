package de.mediasystem.backend.db.store;

import de.mediasystem.backend.db.entity.RoadmapEntity;
import de.mediasystem.backend.db.entity.UserEntity;
import de.mediasystem.backend.db.repository.RoadmapRepository;
import de.mediasystem.backend.db.repository.UserRepository;
import de.mediasystem.backend.model.RoadmapScope;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Speichert die Roadmaps. Nach außen gibt es nur das JSON-Dokument als String, {@link RoadmapEntity} und der
 * Besitzer als {@link UserEntity} bleiben hier. Eine eigene Ressource braucht es nicht, weil das Backend den
 * Aufbau des Dokuments nicht kennt.
 */
@Component
@Transactional
public class RoadmapStore {

    private final RoadmapRepository roadmapRepository;
    private final UserRepository userRepository;

    public RoadmapStore(RoadmapRepository roadmapRepository, UserRepository userRepository) {
        this.roadmapRepository = roadmapRepository;
        this.userRepository = userRepository;
    }

    /**
     * Sucht das gespeicherte Dokument einer Roadmap.
     * @param username der Besitzer, muss existieren
     * @param scope welche Roadmap
     * @return das JSON-Dokument; leer, wenn die Roadmap noch nie gespeichert wurde
     */
    @Transactional(readOnly = true)
    public Optional<String> findContent(String username, RoadmapScope scope) {
        UserEntity user = userRepository.findByUsername(username).orElseThrow();
        return roadmapRepository.findByUserIdAndScope(user.getId(), scope).map(RoadmapEntity::getContent);
    }

    /**
     * Legt die Roadmap an oder überschreibt sie.
     * @param username der Besitzer, muss existieren
     * @param scope welche Roadmap
     * @param content das geprüfte JSON-Dokument
     */
    public void saveContent(String username, RoadmapScope scope, String content) {
        UserEntity user = userRepository.findByUsername(username).orElseThrow();
        RoadmapEntity roadmap = roadmapRepository.findByUserIdAndScope(user.getId(), scope).orElseGet(() -> {
            RoadmapEntity created = new RoadmapEntity();
            created.setUser(user);
            created.setScope(scope);
            return created;
        });
        roadmap.setContent(content);
        roadmapRepository.save(roadmap);
    }
}
