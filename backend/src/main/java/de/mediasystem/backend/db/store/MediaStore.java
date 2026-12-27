package de.mediasystem.backend.db.store;

import de.mediasystem.backend.db.entity.MediaItemEntity;
import de.mediasystem.backend.db.entity.SourceEntity;
import de.mediasystem.backend.db.entity.UserEntryEntity;
import de.mediasystem.backend.db.repository.MediaItemRepository;
import de.mediasystem.backend.db.repository.SourceRepository;
import de.mediasystem.backend.db.repository.UserEntryRepository;
import de.mediasystem.backend.db.repository.UserRepository;
import de.mediasystem.backend.model.MediaItem;
import de.mediasystem.backend.model.MediaType;
import de.mediasystem.backend.model.SourceType;
import de.mediasystem.backend.model.Status;
import de.mediasystem.backend.model.UserEntry;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Speichert Medien und Listeneinträge. Nur hier werden die Ressourcen ({@link MediaItem}, {@link UserEntry}) und
 * ihre Entities ineinander umgewandelt, nach außen gibt es ausschließlich Ressourcen. Das muss innerhalb der
 * Transaktion passieren, weil die Beziehungen der Entities erst beim Zugriff nachgeladen werden.
 */
@Component
@Transactional
public class MediaStore {

    private final MediaItemRepository mediaItemRepository;
    private final SourceRepository sourceRepository;
    private final UserEntryRepository userEntryRepository;
    private final UserRepository userRepository;

    public MediaStore(MediaItemRepository mediaItemRepository,
                      SourceRepository sourceRepository,
                      UserEntryRepository userEntryRepository,
                      UserRepository userRepository) {
        this.mediaItemRepository = mediaItemRepository;
        this.sourceRepository = sourceRepository;
        this.userEntryRepository = userEntryRepository;
        this.userRepository = userRepository;
    }

    /**
     * Sucht ein bereits gespeichertes externes Medium.
     * @param sourceType die Herkunfts-API
     * @param externalId die ID bei dieser API
     * @param mediaType der Medientyp, ohne den eine TMDB-ID nicht eindeutig ist
     * @return das Medium, falls vorhanden
     */
    public Optional<MediaItem> findMediaItem(SourceType sourceType, String externalId, MediaType mediaType) {
        return sourceRepository.findBySourceTypeAndExternalIdAndMediaType(sourceType, externalId, mediaType)
                .map(source -> toResource(source.getMediaItem()));
    }

    /**
     * Legt immer ein neues Medium an. Eine mitgegebene id wird ignoriert, sonst könnte sie ein
     * bestehendes Medium überschreiben.
     * @param item das Medium
     * @return das gespeicherte Medium mit seiner id
     */
    public MediaItem createMediaItem(MediaItem item) {
        return toResource(mediaItemRepository.save(toNewEntity(item)));
    }

    public boolean hasEntry(Long userId, Long mediaItemId) {
        return userEntryRepository.existsByUserIdAndMediaItemId(userId, mediaItemId);
    }

    /**
     * Legt einen Listeneintrag zu einem gespeicherten Medium an.
     * @param userId der Besitzer
     * @param mediaItemId das Medium
     * @param status der Status des neuen Eintrags
     * @return der gespeicherte Eintrag
     */
    public UserEntry createEntry(Long userId, Long mediaItemId, Status status) {
        UserEntryEntity entity = new UserEntryEntity();
        entity.setUser(userRepository.findById(userId).orElseThrow());
        entity.setMediaItem(mediaItemRepository.findById(mediaItemId).orElseThrow());
        entity.setStatus(status);
        return toResource(userEntryRepository.save(entity));
    }

    public List<UserEntry> findEntries(Long userId) {
        List<UserEntry> entries = new ArrayList<>();
        for (UserEntryEntity entity : userEntryRepository.findByUserId(userId)) {
            entries.add(toResource(entity));
        }
        return entries;
    }

    /**
     * Ändert Status, Rating und Notiz eines Eintrags. Alle anderen Felder von {@code changes} werden ignoriert.
     * @param entryId der Eintrag
     * @param userId der Besitzer
     * @param changes die neuen Werte
     * @return der geänderte Eintrag; leer, wenn der Nutzer keinen solchen Eintrag hat
     */
    public Optional<UserEntry> updateEntry(Long entryId, Long userId, UserEntry changes) {
        return userEntryRepository.findByIdAndUserId(entryId, userId).map(entity -> {
            entity.setStatus(changes.getStatus());
            entity.setRating(changes.getRating());
            entity.setNote(changes.getNote());
            return toResource(userEntryRepository.save(entity));
        });
    }

    /**
     * Löscht einen Eintrag.
     * @param entryId der Eintrag
     * @param userId der Besitzer
     * @return false, wenn der Nutzer keinen solchen Eintrag hat
     */
    public boolean deleteEntry(Long entryId, Long userId) {
        Optional<UserEntryEntity> entity = userEntryRepository.findByIdAndUserId(entryId, userId);
        entity.ifPresent(userEntryRepository::delete);
        return entity.isPresent();
    }

    private static MediaItemEntity toNewEntity(MediaItem item) {
        MediaItemEntity entity = new MediaItemEntity();
        entity.setTitle(item.getTitle());
        entity.setDescription(item.getDescription());
        entity.setReleaseYear(item.getReleaseYear());
        entity.setMediaType(item.getMediaType());
        entity.setCreator(item.getCreator());
        entity.setCoverUrl(item.getCoverUrl());

        SourceEntity source = new SourceEntity();
        source.setSourceType(item.getSourceType());
        source.setExternalId(item.getExternalId());
        source.setMediaItem(entity);
        entity.getSources().add(source);
        return entity;
    }

    private static MediaItem toResource(MediaItemEntity entity) {
        SourceEntity source = entity.getSources().iterator().next();
        MediaItem item = new MediaItem();
        item.setId(entity.getId());
        item.setTitle(entity.getTitle());
        item.setDescription(entity.getDescription());
        item.setReleaseYear(entity.getReleaseYear());
        item.setMediaType(entity.getMediaType());
        item.setCreator(entity.getCreator());
        item.setCoverUrl(entity.getCoverUrl());
        item.setSourceType(source.getSourceType());
        item.setExternalId(source.getExternalId());
        return item;
    }

    private static UserEntry toResource(UserEntryEntity entity) {
        UserEntry entry = new UserEntry();
        entry.setId(entity.getId());
        entry.setStatus(entity.getStatus());
        entry.setRating(entity.getRating());
        entry.setNote(entity.getNote());
        entry.setAddedAt(entity.getAddedAt());
        entry.setMediaItem(toResource(entity.getMediaItem()));
        return entry;
    }
}
