package de.mediasystem.backend.service;

import de.mediasystem.backend.db.entity.UserEntity;
import de.mediasystem.backend.db.repository.UserRepository;
import de.mediasystem.backend.model.MediaItem;
import de.mediasystem.backend.model.MediaType;
import de.mediasystem.backend.model.SourceType;
import de.mediasystem.backend.model.UserEntry;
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

        UserEntry series = mediaService.addToUserList(tmdbItem("Die Serie", MediaType.SERIES), firstUser);
        UserEntry movie = mediaService.addToUserList(tmdbItem("Der Film", MediaType.MOVIE), firstUser);
        UserEntry sameMovie = mediaService.addToUserList(tmdbItem("Der Film", MediaType.MOVIE), secondUser);

        assertThat(series.getMediaItem().getTitle()).isEqualTo("Die Serie");
        assertThat(movie.getMediaItem().getTitle()).isEqualTo("Der Film");
        assertThat(movie.getMediaItem().getId()).isNotEqualTo(series.getMediaItem().getId());
        assertThat(sameMovie.getMediaItem().getId()).isEqualTo(movie.getMediaItem().getId());
        assertThatThrownBy(() -> mediaService.addToUserList(tmdbItem("Der Film", MediaType.MOVIE), firstUser))
                .isInstanceOf(AlreadyInListException.class);
    }

    private Long createUser(String username) {
        UserEntity user = new UserEntity();
        user.setUsername(username);
        user.setPasswordHash("hash");
        return userRepository.saveAndFlush(user).getId();
    }

    private MediaItem tmdbItem(String title, MediaType mediaType) {
        MediaItem item = new MediaItem();
        item.setTitle(title);
        item.setMediaType(mediaType);
        item.setSourceType(SourceType.TMDB);
        item.setExternalId(TMDB_ID);
        return item;
    }
}
