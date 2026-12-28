package de.mediasystem.backend.service;

import de.mediasystem.backend.db.store.MediaStore;
import de.mediasystem.backend.model.MediaItem;
import de.mediasystem.backend.model.MediaType;
import de.mediasystem.backend.model.SourceType;
import de.mediasystem.backend.model.Status;
import de.mediasystem.backend.model.UserEntry;
import de.mediasystem.backend.provider.Provider;
import de.mediasystem.backend.service.exception.AlreadyInListException;
import de.mediasystem.backend.service.exception.MediaNotFoundException;
import de.mediasystem.backend.service.exception.MediaTypeUnavailableException;
import de.mediasystem.backend.service.exception.UserEntryNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MediaServiceTest {

    @Mock
    private Provider provider;

    @Mock
    private MediaStore mediaStore;

    private MediaService mediaService;

    @BeforeEach
    void setUp() {
        // Mocks führen default-Methoden nicht aus - isAvailable() wäre sonst false.
        // lenient, weil nicht jeder Test sucht.
        lenient().when(provider.isAvailable()).thenReturn(true);
        mediaService = new MediaService(List.of(provider), mediaStore);
    }

    @Test
    void searchMediaReturnsProviderResults() {
        MediaItem item = new MediaItem();
        item.setTitle("Naruto");
        item.setDescription("Ein Manga über einen Ninja.");
        item.setReleaseYear(1999);
        item.setMediaType(MediaType.MANGA);
        item.setCreator("Masashi Kishimoto");
        item.setCoverUrl("https://example.org/cover.jpg");
        item.setSourceType(SourceType.ANILIST);
        item.setExternalId("1");

        when(provider.searchMedia("Naruto")).thenReturn(List.of(item));

        List<MediaItem> result = mediaService.searchMedia("Naruto", null).items();

        assertThat(result).containsExactly(item);
    }

    @Test
    void searchMediaNoProviderResultsReturnsEmptyList() {
        when(provider.searchMedia("nothing")).thenReturn(List.of());

        List<MediaItem> result = mediaService.searchMedia("nothing", null).items();

        assertThat(result).isEmpty();
    }

    @Test
    void searchMediaWithMediaTypeFilterOnlyQueriesMatchingProviders() {
        Provider animeProvider = mock(Provider.class);
        when(animeProvider.isAvailable()).thenReturn(true);
        Provider gameProvider = mock(Provider.class);
        when(gameProvider.isAvailable()).thenReturn(true);
        when(animeProvider.supportedMediaTypes()).thenReturn(Set.of(MediaType.ANIME, MediaType.MANGA));
        when(gameProvider.supportedMediaTypes()).thenReturn(Set.of(MediaType.GAME));
        when(gameProvider.searchMedia("Zelda")).thenReturn(List.of());
        MediaService service = new MediaService(List.of(animeProvider, gameProvider), mediaStore);

        service.searchMedia("Zelda", List.of(MediaType.GAME));

        verify(gameProvider).searchMedia("Zelda");
        verify(animeProvider, never()).searchMedia(any());
    }

    @Test
    void searchMediaProviderReturnsMultipleTypesFiltersDownToRequestedType() {
        // AniList liefert Anime UND Manga in einer Antwort (bewusste Design-Entscheidung, siehe AniListProvider) -
        // der Filter muss trotzdem nur den angeforderten Typ durchlassen.
        Provider aniListProvider = mock(Provider.class);
        when(aniListProvider.isAvailable()).thenReturn(true);
        when(aniListProvider.supportedMediaTypes()).thenReturn(Set.of(MediaType.ANIME, MediaType.MANGA));

        MediaItem anime = new MediaItem();
        anime.setTitle("Naruto");
        anime.setMediaType(MediaType.ANIME);
        anime.setSourceType(SourceType.ANILIST);
        anime.setExternalId("1");

        MediaItem manga = new MediaItem();
        manga.setTitle("Naruto");
        manga.setMediaType(MediaType.MANGA);
        manga.setSourceType(SourceType.ANILIST);
        manga.setExternalId("2");

        when(aniListProvider.searchMedia("Naruto")).thenReturn(List.of(anime, manga));
        MediaService service = new MediaService(List.of(aniListProvider), mediaStore);

        List<MediaItem> result = service.searchMedia("Naruto", List.of(MediaType.ANIME)).items();

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getMediaType()).isEqualTo(MediaType.ANIME);
    }

    @Test
    void searchMediaDifferentMultiTypeProviderFiltersDownToRequestedType() {
        // Gleiches Prinzip wie bei AniList, aber mit einem anderen Mehrfach-Typ-Provider (TMDB: MOVIE+SERIES),
        // um zu belegen, dass der Filter generisch für jeden Provider gilt, nicht AniList-spezifisch ist.
        Provider tmdbProvider = mock(Provider.class);
        when(tmdbProvider.isAvailable()).thenReturn(true);
        when(tmdbProvider.supportedMediaTypes()).thenReturn(Set.of(MediaType.MOVIE, MediaType.SERIES));

        MediaItem movie = new MediaItem();
        movie.setTitle("Naruto: The Last");
        movie.setMediaType(MediaType.MOVIE);
        movie.setSourceType(SourceType.TMDB);
        movie.setExternalId("1");

        MediaItem series = new MediaItem();
        series.setTitle("Naruto Shippuden");
        series.setMediaType(MediaType.SERIES);
        series.setSourceType(SourceType.TMDB);
        series.setExternalId("2");

        when(tmdbProvider.searchMedia("Naruto")).thenReturn(List.of(movie, series));
        MediaService service = new MediaService(List.of(tmdbProvider), mediaStore);

        List<MediaItem> result = service.searchMedia("Naruto", List.of(MediaType.SERIES)).items();

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getMediaType()).isEqualTo(MediaType.SERIES);
    }

    @Test
    void searchMediaEmptyMediaTypeFilterQueriesAllProviders() {
        Provider animeProvider = mock(Provider.class);
        when(animeProvider.isAvailable()).thenReturn(true);
        Provider gameProvider = mock(Provider.class);
        when(gameProvider.isAvailable()).thenReturn(true);
        when(animeProvider.searchMedia("Zelda")).thenReturn(List.of());
        when(gameProvider.searchMedia("Zelda")).thenReturn(List.of());
        MediaService service = new MediaService(List.of(animeProvider, gameProvider), mediaStore);

        service.searchMedia("Zelda", List.of());

        verify(animeProvider).searchMedia("Zelda");
        verify(gameProvider).searchMedia("Zelda");
    }

    @Test
    void addToUserListNewExternalMediaCreatesMediaItemAndPlannedEntry() {
        MediaItem item = mediaItem(null, "Naruto", SourceType.ANILIST, "1");
        UserEntry created = new UserEntry();
        when(mediaStore.findMediaItem(SourceType.ANILIST, "1", MediaType.MANGA)).thenReturn(Optional.empty());
        when(mediaStore.createMediaItem(item)).thenReturn(mediaItem(42L, "Naruto", SourceType.ANILIST, "1"));
        when(mediaStore.hasEntry(1L, 42L)).thenReturn(false);
        when(mediaStore.createEntry(1L, 42L, Status.PLANNED)).thenReturn(created);

        assertThat(mediaService.addToUserList(item, 1L)).isSameAs(created);
    }

    @Test
    void addToUserListKnownExternalMediaReusesStoredItemAndIgnoresSentId() {
        MediaItem item = mediaItem(7L, "Naruto", SourceType.ANILIST, "1");
        when(mediaStore.findMediaItem(SourceType.ANILIST, "1", MediaType.MANGA))
                .thenReturn(Optional.of(mediaItem(42L, "Naruto", SourceType.ANILIST, "1")));

        mediaService.addToUserList(item, 1L);

        verify(mediaStore, never()).createMediaItem(any());
        verify(mediaStore).createEntry(1L, 42L, Status.PLANNED);
    }

    @Test
    void addToUserListAlreadyInListThrowsAlreadyInListException() {
        MediaItem item = mediaItem(null, "Naruto", SourceType.ANILIST, "1");
        when(mediaStore.findMediaItem(SourceType.ANILIST, "1", MediaType.MANGA))
                .thenReturn(Optional.of(mediaItem(42L, "Naruto", SourceType.ANILIST, "1")));
        when(mediaStore.hasEntry(1L, 42L)).thenReturn(true);

        assertThatThrownBy(() -> mediaService.addToUserList(item, 1L)).isInstanceOf(AlreadyInListException.class);
        verify(mediaStore, never()).createEntry(any(), any(), any());
    }

    @Test
    void addToUserListManualSourceNeverLooksUpExistingMediaAndAlwaysCreatesNewMediaItem() {
        MediaItem first = mediaItem(null, "Herr der Ringe", SourceType.MANUAL, null);
        MediaItem second = mediaItem(null, "Der Hobbit", SourceType.MANUAL, null);
        when(mediaStore.createMediaItem(first)).thenReturn(mediaItem(1L, "Herr der Ringe", SourceType.MANUAL, null));
        when(mediaStore.createMediaItem(second)).thenReturn(mediaItem(2L, "Der Hobbit", SourceType.MANUAL, null));

        mediaService.addToUserList(first, 5L);
        mediaService.addToUserList(second, 5L);

        // Ebene-1-Duplikat-Prüfung darf für MANUAL nie greifen (kein externes Original zum Abgleichen).
        verify(mediaStore, never()).findMediaItem(any(), any(), any());
        verify(mediaStore).createEntry(5L, 1L, Status.PLANNED);
        verify(mediaStore).createEntry(5L, 2L, Status.PLANNED);
    }

    @Test
    void getUserEntriesReturnsEntriesOfUser() {
        UserEntry entry = new UserEntry();
        when(mediaStore.findEntries(1L)).thenReturn(List.of(entry));

        assertThat(mediaService.getUserEntries(1L)).containsExactly(entry);
    }

    @Test
    void updateUserEntryOwnEntryReturnsUpdatedEntry() {
        UserEntry changes = new UserEntry();
        UserEntry updated = new UserEntry();
        when(mediaStore.updateEntry(7L, 1L, changes)).thenReturn(Optional.of(updated));

        assertThat(mediaService.updateUserEntry(7L, 1L, changes)).isSameAs(updated);
    }

    @Test
    void updateUserEntryUnknownOrForeignEntryThrowsUserEntryNotFoundException() {
        UserEntry changes = new UserEntry();
        when(mediaStore.updateEntry(999L, 1L, changes)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> mediaService.updateUserEntry(999L, 1L, changes))
                .isInstanceOf(UserEntryNotFoundException.class);
    }

    @Test
    void deleteUserEntryOwnEntryDeletesIt() {
        when(mediaStore.deleteEntry(7L, 1L)).thenReturn(true);

        mediaService.deleteUserEntry(7L, 1L);

        verify(mediaStore).deleteEntry(7L, 1L);
    }

    @Test
    void deleteUserEntryUnknownOrForeignEntryThrowsUserEntryNotFoundException() {
        when(mediaStore.deleteEntry(999L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> mediaService.deleteUserEntry(999L, 1L))
                .isInstanceOf(UserEntryNotFoundException.class);
    }

    @Test
    void fetchMediaDetailMatchingProviderReturnsItem() {
        Provider rawgProvider = mock(Provider.class);
        when(rawgProvider.isAvailable()).thenReturn(true);
        when(rawgProvider.supportedSourceType()).thenReturn(SourceType.RAWG);

        MediaItem game = new MediaItem();
        game.setTitle("Grand Theft Auto V");
        game.setMediaType(MediaType.GAME);
        game.setSourceType(SourceType.RAWG);
        game.setExternalId("3498");

        when(rawgProvider.fetchById("3498", MediaType.GAME)).thenReturn(game);
        MediaService service = new MediaService(List.of(rawgProvider), mediaStore);

        MediaItem result = service.fetchMediaDetail(SourceType.RAWG, "3498", MediaType.GAME);

        assertThat(result).isSameAs(game);
    }

    @Test
    void fetchMediaDetailNoProviderForSourceTypeThrowsMediaNotFoundException() {
        Provider rawgProvider = mock(Provider.class);
        when(rawgProvider.isAvailable()).thenReturn(true);
        when(rawgProvider.supportedSourceType()).thenReturn(SourceType.RAWG);
        MediaService service = new MediaService(List.of(rawgProvider), mediaStore);

        assertThatThrownBy(() -> service.fetchMediaDetail(SourceType.TMDB, "603", MediaType.MOVIE))
                .isInstanceOf(MediaNotFoundException.class);
    }

    @Test
    void fetchMediaDetailProviderDoesNotKnowExternalIdThrowsMediaNotFoundException() {
        Provider rawgProvider = mock(Provider.class);
        when(rawgProvider.isAvailable()).thenReturn(true);
        when(rawgProvider.supportedSourceType()).thenReturn(SourceType.RAWG);
        when(rawgProvider.fetchById("999", MediaType.GAME)).thenReturn(null);
        MediaService service = new MediaService(List.of(rawgProvider), mediaStore);

        assertThatThrownBy(() -> service.fetchMediaDetail(SourceType.RAWG, "999", MediaType.GAME))
                .isInstanceOf(MediaNotFoundException.class);
    }

    @Test
    void fetchMediaDetailNullSourceTypeThrowsMediaNotFoundException() {
        assertThatThrownBy(() -> mediaService.fetchMediaDetail(null, "123", null))
                .isInstanceOf(MediaNotFoundException.class);
    }

    @Test
    void searchMediaSkipsUnavailableProvider() {
        Provider animeProvider = mock(Provider.class);
        Provider gameProvider = mock(Provider.class);
        when(animeProvider.isAvailable()).thenReturn(true);
        when(gameProvider.isAvailable()).thenReturn(false);
        when(animeProvider.searchMedia("Zelda")).thenReturn(List.of());
        MediaService service = new MediaService(List.of(animeProvider, gameProvider), mediaStore);

        service.searchMedia("Zelda", null);

        verify(animeProvider).searchMedia("Zelda");
        verify(gameProvider, never()).searchMedia(any());
    }

    @Test
    void searchMediaFilterOnlyForUnavailableTypesThrowsMediaTypeUnavailableException() {
        Provider animeProvider = mock(Provider.class);
        Provider gameProvider = mock(Provider.class);
        when(animeProvider.isAvailable()).thenReturn(true);
        when(animeProvider.supportedMediaTypes()).thenReturn(Set.of(MediaType.ANIME, MediaType.MANGA));
        when(gameProvider.isAvailable()).thenReturn(false);
        MediaService service = new MediaService(List.of(animeProvider, gameProvider), mediaStore);

        assertThatThrownBy(() -> service.searchMedia("Zelda", List.of(MediaType.GAME)))
                .isInstanceOf(MediaTypeUnavailableException.class);
        verify(gameProvider, never()).searchMedia(any());
        verify(animeProvider, never()).searchMedia(any());
    }

    @Test
    void searchMediaFilterWithAvailableAndUnavailableTypeSearchesOnlyAvailableProvider() {
        Provider animeProvider = mock(Provider.class);
        Provider gameProvider = mock(Provider.class);
        when(animeProvider.isAvailable()).thenReturn(true);
        when(animeProvider.supportedMediaTypes()).thenReturn(Set.of(MediaType.ANIME, MediaType.MANGA));
        when(animeProvider.searchMedia("Zelda")).thenReturn(List.of());
        when(gameProvider.isAvailable()).thenReturn(false);
        MediaService service = new MediaService(List.of(animeProvider, gameProvider), mediaStore);

        service.searchMedia("Zelda", List.of(MediaType.ANIME, MediaType.GAME));

        verify(animeProvider).searchMedia("Zelda");
        verify(gameProvider, never()).searchMedia(any());
    }

    @Test
    void getAvailableMediaTypesContainsOnlyTypesOfAvailableProviders() {
        Provider animeProvider = mock(Provider.class);
        Provider gameProvider = mock(Provider.class);
        when(animeProvider.isAvailable()).thenReturn(true);
        when(animeProvider.supportedMediaTypes()).thenReturn(Set.of(MediaType.ANIME, MediaType.MANGA));
        when(gameProvider.isAvailable()).thenReturn(false);
        MediaService service = new MediaService(List.of(animeProvider, gameProvider), mediaStore);

        assertThat(service.getAvailableMediaTypes()).containsExactlyInAnyOrder(MediaType.ANIME, MediaType.MANGA);
    }

    @Test
    void fetchMediaDetailUnavailableProviderThrowsMediaNotFoundException() {
        Provider rawgProvider = mock(Provider.class);
        when(rawgProvider.isAvailable()).thenReturn(false);
        MediaService service = new MediaService(List.of(rawgProvider), mediaStore);

        assertThatThrownBy(() -> service.fetchMediaDetail(SourceType.RAWG, "3498", MediaType.GAME))
                .isInstanceOf(MediaNotFoundException.class);
        verify(rawgProvider, never()).fetchById(any(), any());
    }

    private static MediaItem mediaItem(Long id, String title, SourceType sourceType, String externalId) {
        MediaItem item = new MediaItem();
        item.setId(id);
        item.setTitle(title);
        item.setMediaType(MediaType.MANGA);
        item.setSourceType(sourceType);
        item.setExternalId(externalId);
        return item;
    }
}
