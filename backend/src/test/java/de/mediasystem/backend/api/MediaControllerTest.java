package de.mediasystem.backend.api;

import de.mediasystem.backend.model.MediaItem;
import de.mediasystem.backend.model.MediaType;
import de.mediasystem.backend.model.SearchResult;
import de.mediasystem.backend.model.UserEntry;
import de.mediasystem.backend.service.MediaService;
import de.mediasystem.backend.service.UserService;
import lombok.NonNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MediaControllerTest {

    @Mock
    private MediaService mediaService;

    @Mock
    private UserService userService;

    @InjectMocks
    private MediaController mediaController;

    @Test
    void searchResultReturnsOkWithServiceResults() {
        SearchResult searchResult = new SearchResult(List.of(new MediaItem()), Set.of(MediaType.GAME));
        when(mediaService.searchMedia("Naruto", null)).thenReturn(searchResult);

        ResponseEntity<@NonNull SearchResult> response = mediaController.searchResult("Naruto", null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(searchResult);
        verify(mediaService).searchMedia("Naruto", null);
    }

    @Test
    void searchResultWithMediaTypeFilterPassesFilterToService() {
        SearchResult searchResult = new SearchResult(List.of(new MediaItem()), Set.of());
        List<MediaType> filter = List.of(MediaType.GAME);
        when(mediaService.searchMedia("Zelda", filter)).thenReturn(searchResult);

        ResponseEntity<@NonNull SearchResult> response = mediaController.searchResult("Zelda", filter);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(searchResult);
        verify(mediaService).searchMedia("Zelda", filter);
    }

    @Test
    void addToUserListValidRequestReturnsCreatedWithServiceResult() {
        MediaItem item = new MediaItem();
        UserEntry entry = new UserEntry();

        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn("testuser");
        when(userService.getUserIdByUsername("testuser")).thenReturn(1L);
        when(mediaService.addToUserList(item, 1L)).thenReturn(entry);

        ResponseEntity<@NonNull UserEntry> response =
                mediaController.addToUserList(item, authentication);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isEqualTo(entry);
        verify(mediaService).addToUserList(item, 1L);
    }

    @Test
    void getUserEntriesValidRequestReturnsOkWithServiceResults() {
        UserEntry entry = new UserEntry();

        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn("testuser");
        when(userService.getUserIdByUsername("testuser")).thenReturn(1L);
        when(mediaService.getUserEntries(1L)).thenReturn(List.of(entry));

        ResponseEntity<@NonNull List<UserEntry>> response = mediaController.getUserEntries(authentication);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsExactly(entry);
        verify(mediaService).getUserEntries(1L);
    }

    @Test
    void getUserEntriesNoEntriesReturnsOkWithEmptyList() {
        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn("testuser");
        when(userService.getUserIdByUsername("testuser")).thenReturn(1L);
        when(mediaService.getUserEntries(1L)).thenReturn(List.of());

        ResponseEntity<@NonNull List<UserEntry>> response = mediaController.getUserEntries(authentication);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEmpty();
    }

    @Test
    void updateUserEntryValidRequestReturnsOkWithServiceResult() {
        UserEntry changes = new UserEntry();
        UserEntry entry = new UserEntry();

        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn("testuser");
        when(userService.getUserIdByUsername("testuser")).thenReturn(1L);
        when(mediaService.updateUserEntry(7L, 1L, changes)).thenReturn(entry);

        ResponseEntity<@NonNull UserEntry> response =
                mediaController.updateUserEntry(7L, changes, authentication);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(entry);
        verify(mediaService).updateUserEntry(7L, 1L, changes);
    }

    @Test
    void deleteUserEntryValidRequestReturnsNoContent() {
        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn("testuser");
        when(userService.getUserIdByUsername("testuser")).thenReturn(1L);

        ResponseEntity<@NonNull Void> response = mediaController.deleteUserEntry(7L, authentication);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(response.getBody()).isNull();
        verify(mediaService).deleteUserEntry(7L, 1L);
    }

    @Test
    void getAvailableMediaTypesReturnsOkWithServiceResult() {
        when(mediaService.getAvailableMediaTypes()).thenReturn(Set.of(MediaType.ANIME, MediaType.MANGA));

        ResponseEntity<@NonNull Set<MediaType>> response = mediaController.getAvailableMediaTypes();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsExactlyInAnyOrder(MediaType.ANIME, MediaType.MANGA);
    }
}
