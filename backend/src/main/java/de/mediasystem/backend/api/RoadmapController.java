package de.mediasystem.backend.api;

import de.mediasystem.backend.model.RoadmapScope;
import de.mediasystem.backend.service.RoadmapService;
import lombok.NonNull;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Roadmap-Canvases des eingeloggten Nutzers: ALL für die allgemeine, sonst der Medientyp (z.B. GAME). */
@RestController
public class RoadmapController {

    private final RoadmapService roadmapService;

    public RoadmapController(RoadmapService roadmapService) {
        this.roadmapService = roadmapService;
    }

    /**
     * Liefert eine Roadmap. Der Inhalt wird unverändert als JSON durchgereicht.
     * @param scope ALL oder ein Medientyp; ein unbekannter Wert ergibt 400
     * @param authentication der eingeloggte Nutzer
     * @return das JSON-Dokument der Roadmap (leer, falls noch nie gespeichert)
     */
    @GetMapping(value = "/roadmaps/{scope}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<@NonNull String> getRoadmap(@PathVariable RoadmapScope scope, Authentication authentication) {
        return ResponseEntity.ok(roadmapService.getRoadmap(authentication.getName(), scope));
    }

    /**
     * Speichert den kompletten Stand einer Roadmap.
     * @param scope ALL oder ein Medientyp
     * @param content das JSON-Dokument des Canvas
     * @param authentication der eingeloggte Nutzer
     * @return 204 ohne Body
     */
    @PutMapping(value = "/roadmaps/{scope}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<@NonNull Void> saveRoadmap(@PathVariable RoadmapScope scope,
                                                     @RequestBody String content,
                                                     Authentication authentication) {
        roadmapService.saveRoadmap(authentication.getName(), scope, content);
        return ResponseEntity.noContent().build();
    }
}
