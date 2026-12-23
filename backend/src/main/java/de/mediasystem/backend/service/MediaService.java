package de.mediasystem.backend.service;

import de.mediasystem.backend.api.dto.AddToListRequest;
import de.mediasystem.backend.api.dto.MediaSearchResult;
import de.mediasystem.backend.api.dto.UpdateUserEntryRequest;
import de.mediasystem.backend.api.dto.UserEntryResponse;
import de.mediasystem.backend.db.MediaItemRepository;
import de.mediasystem.backend.db.SourceRepository;
import de.mediasystem.backend.db.UserEntryRepository;
import de.mediasystem.backend.db.UserRepository;
import de.mediasystem.backend.model.*;
import de.mediasystem.backend.model.roles.User;
import de.mediasystem.backend.provider.Provider;
import de.mediasystem.backend.service.exception.AlreadyInListException;
import de.mediasystem.backend.service.exception.MediaNotFoundException;
import de.mediasystem.backend.service.exception.MediaTypeUnavailableException;
import de.mediasystem.backend.service.exception.UserEntryNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class MediaService {

    private static final Logger LOG = LoggerFactory.getLogger(MediaService.class);

    private final List<Provider> providers;
    private final MediaItemRepository mediaItemRepository;
    private final SourceRepository sourceRepository;
    private final UserEntryRepository userEntryRepository;
    private final UserRepository userRepository;


    public MediaService(List<Provider> providers,
                        MediaItemRepository mediaItemRepository,
                        SourceRepository sourceRepository,
                        UserEntryRepository userEntryRepository,
                        UserRepository userRepository) {
        this.providers = providers;
        this.mediaItemRepository = mediaItemRepository;
        this.sourceRepository = sourceRepository;
        this.userEntryRepository = userEntryRepository;
        this.userRepository = userRepository;

        for (Provider provider : providers) {
            if (!provider.isAvailable()) {
                LOG.warn("Provider {} ist nicht verfügbar (kein API-Key konfiguriert) und wird übersprungen.",
                        provider.supportedSourceType());
            }
        }
    }

    /**
     * Welche MediaTypes gerade durchsuchbar sind, also von mindestens einem verfügbaren Provider abgedeckt werden.
     * Das Frontend graut damit z.B. "Spiele" aus, wenn kein RAWG-Key konfiguriert ist.
     * @return die durchsuchbaren MediaTypes
     */
    public Set<MediaType> getAvailableMediaTypes() {
        Set<MediaType> available = EnumSet.noneOf(MediaType.class);
        for (Provider provider : providers) {
            if (provider.isAvailable()) {
                available.addAll(provider.supportedMediaTypes());
            }
        }
        return available;
    }

    /**
     * this method converts search results into a record class to prepare the data that is send to the frontend.
     * @param query is the query for the search
     * @param mediaTypes optionaler Filter: nur Provider anfragen, die mindestens einen dieser Typen abdecken,
     *                    und aus deren Ergebnissen nur Treffer mit genau diesen Typen behalten (ein Provider
     *                    kann intern mehrere Typen liefern, z.B. AniList Anime *und* Manga in einer Antwort).
     *                    null oder leer heißt: alle Provider anfragen, kein Nachfiltern (bisheriges Verhalten).
     *                    Nicht verfügbare Provider (kein API-Key) werden immer übersprungen.
     * @return the converted Record class wrapped  in a list.
     * @throws MediaTypeUnavailableException wenn nur nach Typen gefiltert wird, die gerade niemand liefern kann -
     *                    sonst bekäme der Nutzer "keine Treffer" statt des Hinweises, dass die Suche deaktiviert ist
     */
    public List<MediaSearchResult> searchMedia(String query, List<MediaType> mediaTypes) {
        boolean hasFilter = mediaTypes != null && !mediaTypes.isEmpty();
        if (hasFilter && Collections.disjoint(getAvailableMediaTypes(), mediaTypes)) {
            throw new MediaTypeUnavailableException();
        }

        List<MediaItem> results = new ArrayList<>();
        for (Provider provider : providers) {
            if (!provider.isAvailable()) {
                continue;
            }
            if (hasFilter && Collections.disjoint(provider.supportedMediaTypes(), mediaTypes)) {
                continue;
            }
            for (MediaItem item : provider.searchMedia(query)) {
                if (!hasFilter || mediaTypes.contains(item.getMediaType())) {
                    results.add(item);
                }
            }
        }
        List<MediaSearchResult> converted = new ArrayList<>();
        for (MediaItem item : results) {
            Source source = item.getSources().iterator().next();
            MediaSearchResult searchResult = new MediaSearchResult(
                    item.getTitle(),
                    item.getDescription(),
                    item.getReleaseYear(),
                    item.getMediaType(),
                    item.getCreator(),
                    item.getCoverUrl(),
                    source.getSourceType(),
                    source.getExternalId()
            );
            converted.add(searchResult);
        }
        return converted;
    }

    /**
     * fügt ein MediaItem zu der liste eines Users hinzu.
     * @param result suchergebnis
     * @param userId userid
     * @return userEntry
     */
    @Transactional
    public UserEntryResponse addToUserList(AddToListRequest result, Long userId) {
        Optional<Source> optionalSource = result.sourceType() == SourceType.MANUAL
                ? Optional.empty()
                : sourceRepository.findBySourceTypeAndExternalIdAndMediaType(result.sourceType(),
                result.externalId(), result.mediaType());

        MediaItem item;
        if (optionalSource.isPresent()) {
            item = optionalSource.get().getMediaItem();
        } else {
            item = mapToNewMediaItem(result);
            mediaItemRepository.save(item);
        }

        if (userEntryRepository.existsByUserIdAndMediaItemId(userId, item.getId())) {
            throw new AlreadyInListException("Medium ist bereits in der Liste.");
        }

        User user = userRepository.findById(userId).orElseThrow();

        UserEntry userEntry = new UserEntry();
        userEntry.setUser(user);
        userEntry.setMediaItem(item);
        userEntry.setStatus(Status.PLANNED);
        userEntryRepository.save(userEntry);

        return mapUserEntrytoResponse(userEntry);
    }

    private MediaItem mapToNewMediaItem(AddToListRequest result) {
        MediaItem item = new MediaItem();
        item.setTitle(result.title());
        item.setDescription(result.description());
        item.setReleaseYear(result.releaseYear());
        item.setMediaType(result.mediaType());
        item.setCoverUrl(result.coverUrl());
        item.setCreator(result.creator());

        Source source = new Source();
        source.setSourceType(result.sourceType());
        source.setExternalId(result.externalId());
        source.setMediaItem(item);
        item.getSources().add(source);

        return item;
    }

    private UserEntryResponse mapUserEntrytoResponse(UserEntry userEntry) {
        MediaItem item = userEntry.getMediaItem();
        Source source = item.getSources().iterator().next();
        return new UserEntryResponse(
                userEntry.getId(),
                userEntry.getStatus(),
                userEntry.getRating(),
                userEntry.getNote(),
                userEntry.getAddedAt(),
                item.getId(),
                item.getTitle(),
                item.getDescription(),
                item.getReleaseYear(),
                item.getMediaType(),
                item.getCreator(),
                item.getCoverUrl(),
                source.getSourceType(),
                source.getExternalId()
        );
    }

    /**
     * Holt von dem Repo die User Entries als liste und mappt sie dann stück für stück als UserEntryRepsonse.
     * @param userId ist die user id
     * @return die response liste.
     */
    @Transactional
    public List<UserEntryResponse> getUserEntries(Long userId) {
        List<UserEntry> userEntries = userEntryRepository.findByUserId(userId);
        List<UserEntryResponse> userEntryResponses = new ArrayList<>();
        for (UserEntry userEntry : userEntries) {
            userEntryResponses.add(mapUserEntrytoResponse(userEntry));
        }
        return userEntryResponses;
    }

    /**
     * this method updates the rating, status and note of a UserEntry.
     * @param entryId the entry id
     * @param userId user id
     * @param request the new information
     * @return returns a UserEntryResponse record
     */
    @Transactional
    public UserEntryResponse updateUserEntry(Long entryId, Long userId,
                                              UpdateUserEntryRequest request) {
        UserEntry userEntry = userEntryRepository.findById(entryId)
                .orElseThrow(UserEntryNotFoundException::new);

        if (!userEntry.getUser().getId().equals(userId)) {
            throw new UserEntryNotFoundException();
        }

        userEntry.updateStatus(request.status());
        userEntry.updateRating(request.rating());
        userEntry.setNote(request.note());
        userEntryRepository.save(userEntry);

        return mapUserEntrytoResponse(userEntry);
    }

    /**
     * method to delete userEntry.
     * @param entryId entry
     * @param userId user
     */
    @Transactional
    public void deleteUserEntry(Long entryId, Long userId) {
        UserEntry userEntry = userEntryRepository.findById(entryId)
                .orElseThrow(UserEntryNotFoundException::new);

        if (!userEntry.getUser().getId().equals(userId)) {
            throw new UserEntryNotFoundException();
        }

        userEntryRepository.delete(userEntry);
    }

    /**
     * method to fetch mediadetails.
     * @param sourceType type
     * @param externalId id
     * @param mediaType der Medientyp, null wenn unbekannt (z.B. alte Links)
     * @return the item details
     */
    public MediaSearchResult fetchMediaDetail(SourceType sourceType, String externalId, MediaType mediaType) {
        if (sourceType == null || externalId == null) {
            throw new MediaNotFoundException();
        }

        for (Provider provider : providers) {
            if (provider.isAvailable() && provider.supportedSourceType() == sourceType) {
                MediaItem item = provider.fetchById(externalId, mediaType);
                if (item == null) {
                    throw new MediaNotFoundException();
                }

                Source source = item.getSources().iterator().next();
                return new MediaSearchResult(
                        item.getTitle(),
                        item.getDescription(),
                        item.getReleaseYear(),
                        item.getMediaType(),
                        item.getCreator(),
                        item.getCoverUrl(),
                        source.getSourceType(),
                        source.getExternalId());
            }
        }

        throw new MediaNotFoundException();
    }
}
