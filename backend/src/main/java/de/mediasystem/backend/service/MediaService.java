package de.mediasystem.backend.service;

import de.mediasystem.backend.db.store.MediaStore;
import de.mediasystem.backend.model.MediaItem;
import de.mediasystem.backend.model.MediaType;
import de.mediasystem.backend.model.SearchResult;
import de.mediasystem.backend.model.SourceType;
import de.mediasystem.backend.model.Status;
import de.mediasystem.backend.model.UserEntry;
import de.mediasystem.backend.provider.Provider;
import de.mediasystem.backend.service.exception.AllProvidersFailedException;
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
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;


@Service
public class MediaService {

    private static final Logger LOG = LoggerFactory.getLogger(MediaService.class);
    private final List<Provider> providers;
    private final MediaStore mediaStore;

    public MediaService(List<Provider> providers, MediaStore mediaStore) {
        this.providers = providers;
        this.mediaStore = mediaStore;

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
     * Sucht bei allen passenden Providern.
     * @param query is the query for the search
     * @param mediaTypes optionaler Filter: nur Provider anfragen, die mindestens einen dieser Typen abdecken,
     *                    und aus deren Ergebnissen nur Treffer mit genau diesen Typen behalten (ein Provider
     *                    kann intern mehrere Typen liefern, z.B. AniList Anime *und* Manga in einer Antwort).
     *                    null oder leer heißt: alle Provider anfragen, kein Nachfiltern (bisheriges Verhalten).
     *                    Nicht verfügbare Provider (kein API-Key) werden immer übersprungen.
     * @return die Treffer aller erreichbaren Provider und die Medientypen, deren Provider ausgefallen sind
     * @throws MediaTypeUnavailableException wenn nur nach Typen gefiltert wird, die gerade niemand liefern kann -
     *                    sonst bekäme der Nutzer "keine Treffer" statt des Hinweises, dass die Suche deaktiviert ist
     */
    public SearchResult searchMedia(String query, List<MediaType> mediaTypes) {
        boolean hasFilter = mediaTypes != null && !mediaTypes.isEmpty();
        if (hasFilter && Collections.disjoint(getAvailableMediaTypes(), mediaTypes)) {
            throw new MediaTypeUnavailableException();
        }
        
        List<MediaItem> foundItems = new ArrayList<>();
        List<Provider> notReachableProviders = new ArrayList<>();
        Set<MediaType> notAvailableMediaTypes = new HashSet<>();
        int queried = 0;

        for (Provider provider : providers) {
            if (!provider.isAvailable()) {
                continue;
            }
            if (hasFilter && Collections.disjoint(provider.supportedMediaTypes(), mediaTypes)) {
                continue;
            }

            queried++;
            
            try {
                for (MediaItem item : provider.searchMedia(query)) {
                    if (!hasFilter || mediaTypes.contains(item.getMediaType())) {
                        foundItems.add(item);
                    }
                }
            } catch (Exception e) {
                notReachableProviders.add(provider);
                notAvailableMediaTypes.addAll(provider.supportedMediaTypes());
                LOG.warn("Suche bei {} fehlgeschlagen", provider.supportedSourceType(), e);
            }
        }

        if (queried > 0 && notReachableProviders.size() == queried) {
            throw new AllProvidersFailedException();
        }

        if (hasFilter) {
            notAvailableMediaTypes.retainAll(mediaTypes);
        }

        SearchResult result = new SearchResult(foundItems, notAvailableMediaTypes);
        return result;
    }

    /**
     * Fügt ein Medium zur Liste eines Nutzers hinzu. Neue Einträge sind immer "geplant".
     * @param item das Medium, z.B. ein Suchtreffer; seine id wird ignoriert
     * @param userId der Nutzer
     * @return der neue Eintrag
     * @throws AlreadyInListException wenn das Medium schon in der Liste ist
     */
    @Transactional
    public UserEntry addToUserList(MediaItem item, Long userId) {
        MediaItem stored = findStored(item).orElseGet(() -> mediaStore.createMediaItem(item));

        if (mediaStore.hasEntry(userId, stored.getId())) {
            throw new AlreadyInListException("Medium ist bereits in der Liste.");
        }
        return mediaStore.createEntry(userId, stored.getId(), Status.PLANNED);
    }

    /** Selbst angelegte Medien haben kein externes Original zum Abgleichen und sind deshalb immer neu. */
    private Optional<MediaItem> findStored(MediaItem item) {
        if (item.getSourceType() == SourceType.MANUAL) {
            return Optional.empty();
        }
        return mediaStore.findMediaItem(item.getSourceType(), item.getExternalId(), item.getMediaType());
    }

    /**
     * Holt die Liste eines Nutzers.
     * @param userId der Nutzer
     * @return seine Einträge samt Medien
     */
    public List<UserEntry> getUserEntries(Long userId) {
        return mediaStore.findEntries(userId);
    }

    /**
     * Ändert Status, Rating und Notiz eines Eintrags; nur diese drei Felder werden übernommen.
     * @param entryId der Eintrag
     * @param userId der Nutzer
     * @param changes die neuen Werte
     * @return der geänderte Eintrag
     * @throws UserEntryNotFoundException wenn der Eintrag nicht existiert oder jemand anderem gehört
     */
    public UserEntry updateUserEntry(Long entryId, Long userId, UserEntry changes) {
        return mediaStore.updateEntry(entryId, userId, changes).orElseThrow(UserEntryNotFoundException::new);
    }

    /**
     * Löscht einen Eintrag.
     * @param entryId der Eintrag
     * @param userId der Nutzer
     * @throws UserEntryNotFoundException wenn der Eintrag nicht existiert oder jemand anderem gehört
     */
    public void deleteUserEntry(Long entryId, Long userId) {
        if (!mediaStore.deleteEntry(entryId, userId)) {
            throw new UserEntryNotFoundException();
        }
    }

    /**
     * method to fetch mediadetails.
     * @param sourceType type
     * @param externalId id
     * @param mediaType der Medientyp, null wenn unbekannt (z.B. alte Links)
     * @return the item details
     */
    public MediaItem fetchMediaDetail(SourceType sourceType, String externalId, MediaType mediaType) {
        if (sourceType == null || externalId == null) {
            throw new MediaNotFoundException();
        }

        for (Provider provider : providers) {
            if (provider.isAvailable() && provider.supportedSourceType() == sourceType) {
                MediaItem item = provider.fetchById(externalId, mediaType);
                if (item == null) {
                    throw new MediaNotFoundException();
                }
                return item;
            }
        }

        throw new MediaNotFoundException();
    }
}
