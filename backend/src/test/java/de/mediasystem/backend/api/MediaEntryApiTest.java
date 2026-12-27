package de.mediasystem.backend.api;

import com.jayway.jsonpath.JsonPath;
import de.mediasystem.backend.db.entity.UserEntity;
import de.mediasystem.backend.db.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import javax.sql.DataSource;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Listeneinträge vom JSON bis zur echten Datenbank. Bewusst ohne {@code @Transactional}: eine Transaktion um den
 * ganzen Test würde verdecken, wenn Entities erst nach dem Ende der Service-Transaktion umgewandelt werden.
 */
@SpringBootTest
@AutoConfigureMockMvc
class MediaEntryApiTest {

    private static final String OWNER = "entrytest1";
    private static final String OTHER = "entrytest2";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DataSource dataSource;

    private JdbcClient jdbc;

    @BeforeEach
    void setUp() {
        jdbc = JdbcClient.create(dataSource);
        cleanUp();
        createUser(OWNER);
        createUser(OTHER);
    }

    @AfterEach
    void cleanUp() {
        jdbc.sql("DELETE FROM app_user WHERE username LIKE 'entrytest%'").update();
        jdbc.sql("DELETE FROM media_item WHERE title LIKE 'entrytest%'").update();
    }

    @Test
    void entryContainsNestedMediaItemButNoOwner() throws Exception {
        addEntry(OWNER, tmdbItem("entrytest Film", "entrytest-1"));

        mockMvc.perform(get("/media/entries").with(user(OWNER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status").value("PLANNED"))
                .andExpect(jsonPath("$[0].addedAt").isNotEmpty())
                .andExpect(jsonPath("$[0].title").doesNotExist())
                .andExpect(jsonPath("$[0].user").doesNotExist())
                .andExpect(jsonPath("$[0].mediaItem.id").isNumber())
                .andExpect(jsonPath("$[0].mediaItem.title").value("entrytest Film"))
                .andExpect(jsonPath("$[0].mediaItem.mediaType").value("MOVIE"))
                .andExpect(jsonPath("$[0].mediaItem.sourceType").value("TMDB"))
                .andExpect(jsonPath("$[0].mediaItem.externalId").value("entrytest-1"))
                .andExpect(jsonPath("$[0].mediaItem.externalIdPresentUnlessManual").doesNotExist());
    }

    @Test
    void updateTakesOnlyStatusRatingAndNote() throws Exception {
        long entryId = addEntry(OWNER, tmdbItem("entrytest Film", "entrytest-1"));
        long otherEntryId = addEntry(OTHER, tmdbItem("entrytest Serie", "entrytest-2"));
        Map<String, Object> before = entryRow(entryId);
        Map<String, Object> otherBefore = entryRow(otherEntryId);
        long otherUserId = (Long) otherBefore.get("user_id");
        long otherMediaItemId = (Long) otherBefore.get("media_item_id");

        update(OWNER, entryId, """
                {"status": "COMPLETED", "rating": 9, "note": "Gut",
                 "id": %d, "userId": %d, "user": {"id": %d}, "owner": "%s", "addedAt": "2001-01-01T00:00:00Z",
                 "mediaItem": {"id": %d, "title": "entrytest gekapert", "mediaType": "BOOK",
                               "sourceType": "MANUAL", "externalId": null}}
                """.formatted(otherEntryId, otherUserId, otherUserId, OTHER, otherMediaItemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(entryId))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.rating").value(9))
                .andExpect(jsonPath("$.note").value("Gut"))
                .andExpect(jsonPath("$.mediaItem.title").value("entrytest Film"));

        Map<String, Object> after = entryRow(entryId);
        assertThat(after).containsEntry("status", "COMPLETED").containsEntry("rating", 9).containsEntry("note", "Gut");
        assertThat(after.get("user_id")).isEqualTo(before.get("user_id"));
        assertThat(after.get("media_item_id")).isEqualTo(before.get("media_item_id"));
        assertThat(after.get("added_at")).isEqualTo(before.get("added_at"));
        assertThat(entryRow(otherEntryId)).isEqualTo(otherBefore);
        assertThat(mediaTitle(before.get("media_item_id"))).isEqualTo("entrytest Film");
        assertThat(mediaTitle(otherMediaItemId)).isEqualTo("entrytest Serie");
    }

    @Test
    void addIgnoresIdOfExistingMediaItem() throws Exception {
        long existingId = (Long) entryRow(addEntry(OTHER, tmdbItem("entrytest Original", "entrytest-1")))
                .get("media_item_id");

        long entryId = addEntry(OWNER, """
                {"id": %d, "title": "entrytest Eigenes", "mediaType": "BOOK", "sourceType": "MANUAL"}
                """.formatted(existingId));

        assertThat(entryRow(entryId).get("media_item_id")).isNotEqualTo(existingId);
        assertThat(mediaTitle(existingId)).isEqualTo("entrytest Original");
    }

    @Test
    void entryOfOtherUserCannotBeUpdatedOrDeleted() throws Exception {
        long otherEntryId = addEntry(OTHER, tmdbItem("entrytest Film", "entrytest-1"));
        Map<String, Object> before = entryRow(otherEntryId);

        update(OWNER, otherEntryId, "{\"status\": \"DROPPED\"}").andExpect(status().isNotFound());
        mockMvc.perform(delete("/media/entries/" + otherEntryId).with(user(OWNER)).with(csrf()))
                .andExpect(status().isNotFound());

        assertThat(entryRow(otherEntryId)).isEqualTo(before);
    }

    @Test
    void ownEntryCanBeDeleted() throws Exception {
        long entryId = addEntry(OWNER, tmdbItem("entrytest Film", "entrytest-1"));

        mockMvc.perform(delete("/media/entries/" + entryId).with(user(OWNER)).with(csrf()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/media/entries").with(user(OWNER))).andExpect(jsonPath("$", hasSize(0)));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{\"mediaType\": \"MOVIE\", \"sourceType\": \"TMDB\", \"externalId\": \"entrytest-1\"}",
        "{\"title\": \"entrytest\", \"sourceType\": \"TMDB\", \"externalId\": \"entrytest-1\"}",
        "{\"title\": \"entrytest\", \"mediaType\": \"MOVIE\", \"externalId\": \"entrytest-1\"}",
        "{\"title\": \"entrytest\", \"mediaType\": \"MOVIE\", \"sourceType\": \"TMDB\"}"
    })
    void addRejectsMissingRequiredFields(String body) throws Exception {
        add(OWNER, body).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{\"rating\": 5}",
        "{\"status\": \"COMPLETED\", \"rating\": 0}",
        "{\"status\": \"COMPLETED\", \"rating\": 11}"
    })
    void updateRejectsMissingStatusAndRatingOutOfRange(String body) throws Exception {
        long entryId = addEntry(OWNER, tmdbItem("entrytest Film", "entrytest-1"));

        update(OWNER, entryId, body).andExpect(status().isBadRequest());
    }

    private void createUser(String username) {
        UserEntity user = new UserEntity();
        user.setUsername(username);
        user.setPasswordHash("hash");
        userRepository.save(user);
    }

    private static String tmdbItem(String title, String externalId) {
        return """
                {"title": "%s", "mediaType": "MOVIE", "sourceType": "TMDB", "externalId": "%s"}
                """.formatted(title, externalId);
    }

    private ResultActions add(String username, String body) throws Exception {
        return mockMvc.perform(post("/media/entries").with(user(username)).with(csrf())
                .contentType("application/json").content(body));
    }

    private long addEntry(String username, String body) throws Exception {
        String json = add(username, body).andExpect(status().isCreated()).andReturn().getResponse()
                .getContentAsString();
        Number id = JsonPath.read(json, "$.id");
        return id.longValue();
    }

    private ResultActions update(String username, long entryId, String body) throws Exception {
        return mockMvc.perform(put("/media/entries/" + entryId).with(user(username)).with(csrf())
                .contentType("application/json").content(body));
    }

    private Map<String, Object> entryRow(long entryId) {
        return jdbc.sql("SELECT * FROM user_entry WHERE id = ?").param(entryId).query().singleRow();
    }

    private String mediaTitle(Object mediaItemId) {
        return jdbc.sql("SELECT title FROM media_item WHERE id = ?").param(mediaItemId).query(String.class).single();
    }
}
