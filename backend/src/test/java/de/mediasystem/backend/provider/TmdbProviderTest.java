package de.mediasystem.backend.provider;

import de.mediasystem.backend.model.MediaItem;
import de.mediasystem.backend.model.MediaType;
import de.mediasystem.backend.model.Source;
import de.mediasystem.backend.model.SourceType;
import de.mediasystem.backend.provider.tmdb.TmdbProvider;
import de.mediasystem.backend.provider.tmdb.TmdbSearchResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class TmdbProviderTest {

    private static final org.springframework.http.MediaType JSON = org.springframework.http.MediaType.APPLICATION_JSON;
    private static final String MOVIE_42 = "{\"id\":42,\"title\":\"Der Film\",\"release_date\":\"1999-03-30\"}";
    private static final String SERIES_42 = "{\"id\":42,\"name\":\"Die Serie\",\"first_air_date\":\"2008-01-20\"}";

    private final TmdbProvider tmdbProvider = new TmdbProvider(mock(RestClient.class), "test-key");

    private final RestClient.Builder builder = RestClient.builder().baseUrl("https://api.example.org");
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final TmdbProvider httpProvider = new TmdbProvider(builder.build(), "test-key");

    @Test
    void mapToMediaItemsMapsMovie() {
        TmdbSearchResponse.Result movie = new TmdbSearchResponse.Result(
                603L, "movie", "The Matrix", "A computer hacker learns...",
                "1999-03-30", "/abc123.jpg", null, null);
        TmdbSearchResponse response = new TmdbSearchResponse(List.of(movie));

        List<MediaItem> result = tmdbProvider.mapToMediaItems(response);

        assertThat(result).hasSize(1);
        MediaItem item = result.getFirst();
        assertThat(item.getTitle()).isEqualTo("The Matrix");
        assertThat(item.getDescription()).isEqualTo("A computer hacker learns...");
        assertThat(item.getReleaseYear()).isEqualTo(1999);
        assertThat(item.getMediaType()).isEqualTo(MediaType.MOVIE);
        assertThat(item.getCoverUrl()).isEqualTo("https://image.tmdb.org/t/p/w500/abc123.jpg");

        assertThat(item.getSources()).hasSize(1);
        Source source = item.getSources().iterator().next();
        assertThat(source.getSourceType()).isEqualTo(SourceType.TMDB);
        assertThat(source.getExternalId()).isEqualTo("603");
    }

    @Test
    void mapToMediaItemsMapsSeriesUsesNameAndFirstAirDate() {
        TmdbSearchResponse.Result series = new TmdbSearchResponse.Result(
                1396L, "tv", null, "A chemistry teacher...",
                null, "/xyz456.jpg", "Breaking Bad", "2008-01-20");
        TmdbSearchResponse response = new TmdbSearchResponse(List.of(series));

        List<MediaItem> result = tmdbProvider.mapToMediaItems(response);

        assertThat(result).hasSize(1);
        MediaItem item = result.getFirst();
        assertThat(item.getTitle()).isEqualTo("Breaking Bad");
        assertThat(item.getReleaseYear()).isEqualTo(2008);
        assertThat(item.getMediaType()).isEqualTo(MediaType.SERIES);
    }

    @Test
    void mapToMediaItemsFiltersOutPersonResults() {
        TmdbSearchResponse.Result person = new TmdbSearchResponse.Result(
                99L, "person", null, null, null, null, "Keanu Reeves", null);
        TmdbSearchResponse response = new TmdbSearchResponse(List.of(person));

        List<MediaItem> result = tmdbProvider.mapToMediaItems(response);

        assertThat(result).isEmpty();
    }

    @Test
    void mapToMediaItemsMissingPosterAndReleaseDateCoverUrlAndReleaseYearAreNull() {
        TmdbSearchResponse.Result movie = new TmdbSearchResponse.Result(
                1L, "movie", "Unknown Movie", "", "", null, null, null);
        TmdbSearchResponse response = new TmdbSearchResponse(List.of(movie));

        List<MediaItem> result = tmdbProvider.mapToMediaItems(response);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getCoverUrl()).isNull();
        assertThat(result.getFirst().getReleaseYear()).isNull();
    }

    @Test
    void mapToMediaItemsNullResponseReturnsEmptyList() {
        List<MediaItem> result = tmdbProvider.mapToMediaItems(null);

        assertThat(result).isEmpty();
    }

    @Test
    void mapToMediaItemsNoResultsReturnsEmptyList() {
        TmdbSearchResponse response = new TmdbSearchResponse(List.of());

        List<MediaItem> result = tmdbProvider.mapToMediaItems(response);

        assertThat(result).isEmpty();
    }

    @Test
    void buildMediaItemMapsMovie() {
        MediaItem item = tmdbProvider.buildMediaItem(
                603L, "The Matrix", "A computer hacker learns...", "1999-03-30", "/abc123.jpg", true);

        assertThat(item.getTitle()).isEqualTo("The Matrix");
        assertThat(item.getDescription()).isEqualTo("A computer hacker learns...");
        assertThat(item.getReleaseYear()).isEqualTo(1999);
        assertThat(item.getMediaType()).isEqualTo(MediaType.MOVIE);
        assertThat(item.getCoverUrl()).isEqualTo("https://image.tmdb.org/t/p/w500/abc123.jpg");

        assertThat(item.getSources()).hasSize(1);
        Source source = item.getSources().iterator().next();
        assertThat(source.getSourceType()).isEqualTo(SourceType.TMDB);
        assertThat(source.getExternalId()).isEqualTo("603");
    }

    @Test
    void buildMediaItemMapsSeries() {
        MediaItem item = tmdbProvider.buildMediaItem(
                1396L, "Breaking Bad", "A chemistry teacher...", "2008-01-20", "/xyz456.jpg", false);

        assertThat(item.getTitle()).isEqualTo("Breaking Bad");
        assertThat(item.getReleaseYear()).isEqualTo(2008);
        assertThat(item.getMediaType()).isEqualTo(MediaType.SERIES);
    }

    @Test
    void buildMediaItemMissingPosterAndDateCoverUrlAndReleaseYearAreNull() {
        MediaItem item = tmdbProvider.buildMediaItem(1L, "Unknown Movie", "", "", null, true);

        assertThat(item.getCoverUrl()).isNull();
        assertThat(item.getReleaseYear()).isNull();
    }

    @Test
    void isAvailableWithApiKeyReturnsTrue() {
        assertThat(tmdbProvider.isAvailable()).isTrue();
    }

    @Test
    void isAvailableWithoutApiKeyReturnsFalse() {
        assertThat(new TmdbProvider(mock(RestClient.class), "").isAvailable()).isFalse();
        assertThat(new TmdbProvider(mock(RestClient.class), "   ").isAvailable()).isFalse();
    }

    @Test
    void fetchByIdWithMediaTypeOnlyAsksForThatType() {
        server.expect(requestTo("https://api.example.org/tv/42")).andRespond(withSuccess(SERIES_42, JSON));
        server.expect(requestTo("https://api.example.org/movie/42")).andRespond(withSuccess(MOVIE_42, JSON));

        MediaItem series = httpProvider.fetchById("42", MediaType.SERIES);
        MediaItem movie = httpProvider.fetchById("42", MediaType.MOVIE);

        assertThat(series.getTitle()).isEqualTo("Die Serie");
        assertThat(series.getMediaType()).isEqualTo(MediaType.SERIES);
        assertThat(movie.getTitle()).isEqualTo("Der Film");
        assertThat(movie.getMediaType()).isEqualTo(MediaType.MOVIE);
        server.verify();
    }

    @Test
    void fetchByIdUnknownMovieDoesNotFallBackToSeries() {
        server.expect(requestTo("https://api.example.org/movie/42")).andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThat(httpProvider.fetchById("42", MediaType.MOVIE)).isNull();
        server.verify();
    }

    @Test
    void fetchByIdWithoutMediaTypeTriesMovieThenSeries() {
        server.expect(requestTo("https://api.example.org/movie/42")).andRespond(withStatus(HttpStatus.NOT_FOUND));
        server.expect(requestTo("https://api.example.org/tv/42")).andRespond(withSuccess(SERIES_42, JSON));

        assertThat(httpProvider.fetchById("42", null).getMediaType()).isEqualTo(MediaType.SERIES);
        server.verify();
    }

    @Test
    void fetchByIdUnsupportedMediaTypeReturnsNullWithoutRequest() {
        assertThat(httpProvider.fetchById("42", MediaType.BOOK)).isNull();
    }
}
