package de.mediasystem.backend.api;

import de.mediasystem.backend.model.MediaItem;
import de.mediasystem.backend.model.MediaType;
import de.mediasystem.backend.model.SearchResult;
import de.mediasystem.backend.model.SourceType;
import de.mediasystem.backend.model.UserEntry;
import de.mediasystem.backend.service.MediaService;
import de.mediasystem.backend.service.UserService;
import jakarta.validation.Valid;
import lombok.NonNull;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
public class MediaController {

    private final MediaService mediaService;
    private final UserService userService;

    public MediaController(MediaService mediaService, UserService userService) {
        this.mediaService = mediaService;
        this.userService = userService;
    }

    /**
     * Suche über alle (oder gefilterte) Provider.
     * @param q Suchbegriff
     * @param mediaTypes optionaler Filter, z.B. ?mediaTypes=ANIME,MANGA — nur die passenden Provider werden angefragt
     * @return die Treffer und die Medientypen, deren Provider ausgefallen sind
     */
    @GetMapping("/media/search")
    public ResponseEntity<@NonNull SearchResult> searchResult(
            @RequestParam String q,
            @RequestParam(required = false) List<MediaType> mediaTypes) {
        return ResponseEntity.ok(mediaService.searchMedia(q, mediaTypes));
    }


    /**
     * Post method for the entry response.
     * @param item das hinzuzufügende Medium
     * @param authentication user infos without leaking hash
     * @return the response Entity
     */
    @PostMapping("/media/entries")
    public ResponseEntity<@NonNull UserEntry> addToUserList(@RequestBody @Valid MediaItem item,
                                                             Authentication authentication) {
        String username = authentication.getName();
        Long userId = userService.getUserIdByUsername(username);
        UserEntry entry = mediaService.addToUserList(item, userId);

        return ResponseEntity.status(201).body(entry);
    }

    /**
     * ist die REST methode die verhindern soll, dass die liste lokal beim client browser gespeicehrt werden muss.
     * @param authentication auth
     * @return liste der responses.
     */
    @GetMapping("/media/entries")
    public ResponseEntity<@NonNull List<UserEntry>> getUserEntries(Authentication authentication) {

        String username = authentication.getName();
        Long userId = userService.getUserIdByUsername(username);
        List<UserEntry> entries = mediaService.getUserEntries(userId);

        return ResponseEntity.status(200).body(entries);
    }

    /**
     * diese methode ist dafür da, user entries zu updaten.
     * @param id UserEntry id
     * @param changes die neuen Werte; nur status, rating und note werden übernommen
     * @param authentication auth
     * @return response
     */
    @PutMapping("/media/entries/{id}")
    public ResponseEntity<@NonNull UserEntry>
            updateUserEntry(@PathVariable Long id,
                            @RequestBody @Valid UserEntry changes,
                            Authentication authentication) {
        String username = authentication.getName();
        Long userId = userService.getUserIdByUsername(username);
        UserEntry entry = mediaService.updateUserEntry(id, userId, changes);

        return ResponseEntity.ok(entry);
    }

    /**
     * Controller Method for deleting userEntry.
     * @param id entry id
     * @param authentication auth
     * @return nothing
     */
    @DeleteMapping("/media/entries/{id}")
    public ResponseEntity<@NonNull Void> deleteUserEntry(@PathVariable Long id,
                                                Authentication authentication) {
        String username = authentication.getName();
        Long userId = userService.getUserIdByUsername(username);
        mediaService.deleteUserEntry(id, userId);

        return ResponseEntity.noContent().build();
    }


    /**
     * Welche Medientypen gerade durchsuchbar sind (Provider ohne API-Key fallen raus).
     * @return die durchsuchbaren MediaTypes
     */
    @GetMapping("/media/available-types")
    public ResponseEntity<@NonNull Set<MediaType>> getAvailableMediaTypes() {
        return ResponseEntity.ok(mediaService.getAvailableMediaTypes());
    }

    /**
     * Details zu einem Medium bei seinem Provider.
     * @param sourceType der Provider
     * @param externalId die ID beim Provider
     * @param mediaType der Medientyp; ohne ihn ist eine TMDB-ID mehrdeutig (Film oder Serie)
     * @return das Medium
     */
    @GetMapping("/media/items")
    public ResponseEntity<@NonNull MediaItem> getMediaDetail(@RequestParam SourceType sourceType,
                                                             @RequestParam String externalId,
                                                             @RequestParam(required = false)
                                                             MediaType mediaType) {
        return ResponseEntity.ok(mediaService.fetchMediaDetail(sourceType, externalId, mediaType));
    }
}
