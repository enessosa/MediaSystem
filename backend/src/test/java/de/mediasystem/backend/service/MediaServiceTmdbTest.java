package de.mediasystem.backend.service;

import de.mediasystem.backend.api.dto.AddToListRequest;
import de.mediasystem.backend.api.dto.UserEntryResponse;
import de.mediasystem.backend.db.UserRepository;
import de.mediasystem.backend.model.MediaType;
import de.mediasystem.backend.model.SourceType;
import de.mediasystem.backend.model.roles.User;
import de.mediasystem.backend.service.exception.AlreadyInListException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Film und Serie mit derselben TMDB-ID gegen die echte Datenbank; wird nach jedem Test zurückgerollt. */
@SpringBootTest
@Transactional
class MediaServiceTmdbTest {

    private static final String TMDB_ID = "999999999";

    @Autowired
    private MediaService mediaService;

    @Autowired
    private UserRepository userRepository;

    @Test
    void movieAndSeriesWithSameTmdbIdAreDifferentMedia() {
        Long firstUser = createUser("tmdbtest1");
        Long secondUser = createUser("tmdbtest2");

        UserEntryResponse series = mediaService.addToUserList(request("Die Serie", MediaType.SERIES), firstUser);
        UserEntryResponse movie = mediaService.addToUserList(request("Der Film", MediaType.MOVIE), firstUser);
        UserEntryResponse sameMovie = mediaService.addToUserList(request("Der Film", MediaType.MOVIE), secondUser);

        assertThat(series.title()).isEqualTo("Die Serie");
        assertThat(movie.title()).isEqualTo("Der Film");
        assertThat(movie.mediaItemid()).isNotEqualTo(series.mediaItemid());
        assertThat(sameMovie.mediaItemid()).isEqualTo(movie.mediaItemid());
        assertThatThrownBy(() -> mediaService.addToUserList(request("Der Film", MediaType.MOVIE), firstUser))
                .isInstanceOf(AlreadyInListException.class);
    }

    private Long createUser(String username) {
        User user = new User();
        user.setUsername(username);
        user.setPasswordHash("hash");
        return userRepository.saveAndFlush(user).getId();
    }

    private AddToListRequest request(String title, MediaType mediaType) {
        return new AddToListRequest(title, null, null, mediaType, null, null, SourceType.TMDB, TMDB_ID);
    }
}
