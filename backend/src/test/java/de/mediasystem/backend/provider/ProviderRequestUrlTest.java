package de.mediasystem.backend.provider;

import de.mediasystem.backend.model.MediaItem;
import de.mediasystem.backend.provider.openlibrary.OpenLibraryProvider;
import de.mediasystem.backend.provider.rawg.RawgProvider;
import de.mediasystem.backend.provider.tmdb.TmdbProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** Die externalId kommt vom Client und darf nie bestimmen, welcher Server oder Endpoint angefragt wird. */
class ProviderRequestUrlTest {

    private final RestClient.Builder builder = RestClient.builder().baseUrl("https://api.example.org");
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final RestClient restClient = builder.build();

    @Test
    void openLibraryRequestsValidWorkKey() {
        server.expect(requestTo("https://api.example.org/works/OL45804W.json"))
                .andRespond(withSuccess("{\"key\":\"/works/OL45804W\",\"title\":\"Der Hobbit\"}",
                        MediaType.APPLICATION_JSON));

        MediaItem item = new OpenLibraryProvider(restClient).fetchById("/works/OL45804W");

        assertThat(item.getTitle()).isEqualTo("Der Hobbit");
        server.verify();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "OL45804W", "/works/OL45804W/editions", "/works/OL45804W?a=b", "/works/OL45804W\n",
            "/authors/OL1A", "/works/../authors/OL1A", "//example.com/works/OL1W", "https://example.com/works/OL1W",
            "/works/{id}"})
    void openLibraryInvalidWorkKeyReturnsNullWithoutRequest(String id) {
        // Ohne expect() lässt der MockRestServiceServer jeden Request fehlschlagen.
        assertThat(new OpenLibraryProvider(restClient).fetchById(id)).isNull();
    }

    @Test
    void rawgKeepsIdInsideOnePathSegment() {
        server.expect(requestTo("https://api.example.org/games/https%3A%2F%2Fexample.com%2F%3Fa?key=test-key"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThat(new RawgProvider(restClient, "test-key").fetchById("https://example.com/?a")).isNull();
        server.verify();
    }

    @Test
    void tmdbKeepsIdInsideOnePathSegment() {
        server.expect(requestTo("https://api.example.org/movie/https%3A%2F%2Fexample.com%2F%3Fa"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));
        server.expect(requestTo("https://api.example.org/tv/https%3A%2F%2Fexample.com%2F%3Fa"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThat(new TmdbProvider(restClient, "test-key").fetchById("https://example.com/?a")).isNull();
        server.verify();
    }
}
