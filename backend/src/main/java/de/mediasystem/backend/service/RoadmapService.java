package de.mediasystem.backend.service;

import de.mediasystem.backend.db.RoadmapRepository;
import de.mediasystem.backend.db.UserRepository;
import de.mediasystem.backend.model.Roadmap;
import de.mediasystem.backend.model.RoadmapScope;
import de.mediasystem.backend.model.roles.User;
import de.mediasystem.backend.service.exception.InvalidRoadmapException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Speichert die Roadmap-Canvases. Der Inhalt ist ein JSON-Dokument, dessen Aufbau nur das Frontend kennt;
 * hier wird nur geprüft, dass es ein Objekt mit den Listen {@code nodes} und {@code edges} ist und nicht zu groß.
 */
@Service
public class RoadmapService {

    /** Inhalt einer Roadmap, die noch nie gespeichert wurde. */
    public static final String EMPTY_ROADMAP = "{\"nodes\":[],\"edges\":[]}";

    /** Obergrenze, damit niemand die Datenbank mit riesigen Dokumenten füllt (Covers sind nur Verweise). */
    static final int MAX_CONTENT_LENGTH = 1_000_000;

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final RoadmapRepository roadmapRepository;
    private final UserRepository userRepository;

    public RoadmapService(RoadmapRepository roadmapRepository, UserRepository userRepository) {
        this.roadmapRepository = roadmapRepository;
        this.userRepository = userRepository;
    }

    /**
     * Liefert den Inhalt einer Roadmap des Nutzers.
     * @param username der eingeloggte Nutzer
     * @param scope welche Roadmap
     * @return das gespeicherte JSON-Dokument oder eine leere Roadmap
     */
    @Transactional(readOnly = true)
    public String getRoadmap(String username, RoadmapScope scope) {
        User user = userRepository.findByUsername(username).orElseThrow();
        return roadmapRepository.findByUserIdAndScope(user.getId(), scope)
                .map(Roadmap::getContent)
                .orElse(EMPTY_ROADMAP);
    }

    /**
     * Legt die Roadmap an oder überschreibt sie (der Canvas speichert immer den ganzen Stand).
     * @param username der eingeloggte Nutzer
     * @param scope welche Roadmap
     * @param content das JSON-Dokument des Canvas
     * @throws InvalidRoadmapException wenn der Inhalt kein gültiges Roadmap-Dokument ist
     */
    @Transactional
    public void saveRoadmap(String username, RoadmapScope scope, String content) {
        validate(content);
        User user = userRepository.findByUsername(username).orElseThrow();
        Roadmap roadmap = roadmapRepository.findByUserIdAndScope(user.getId(), scope).orElseGet(() -> {
            Roadmap created = new Roadmap();
            created.setUser(user);
            created.setScope(scope);
            return created;
        });
        roadmap.setContent(content);
        roadmapRepository.save(roadmap);
    }

    private void validate(String content) {
        if (content == null || content.isBlank()) {
            throw new InvalidRoadmapException("Die Roadmap ist leer.");
        }
        if (content.length() > MAX_CONTENT_LENGTH) {
            throw new InvalidRoadmapException("Die Roadmap ist zu groß.");
        }
        JsonNode root;
        try {
            root = JSON.readTree(content);
        } catch (JacksonException e) {
            throw new InvalidRoadmapException("Die Roadmap ist kein gültiges JSON.");
        }
        if (root == null || !root.isObject() || !root.path("nodes").isArray() || !root.path("edges").isArray()) {
            throw new InvalidRoadmapException("Die Roadmap braucht die Listen 'nodes' und 'edges'.");
        }
    }
}
