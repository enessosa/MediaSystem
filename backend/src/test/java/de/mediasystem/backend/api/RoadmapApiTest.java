package de.mediasystem.backend.api;

import de.mediasystem.backend.db.entity.UserEntity;
import de.mediasystem.backend.db.repository.UserRepository;
import de.mediasystem.backend.service.RoadmapService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import javax.sql.DataSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Roadmaps von der API bis zur echten Datenbank. Wie {@link MediaEntryApiTest} bewusst ohne
 * {@code @Transactional}, damit jeder Aufruf seine eigene Transaktion hat wie im Betrieb.
 */
@SpringBootTest
@AutoConfigureMockMvc
class RoadmapApiTest {

    private static final String OWNER = "roadmaptest1";
    private static final String OTHER = "roadmaptest2";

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

    /** Die Roadmaps löscht die Datenbank mit ihren Nutzern. */
    @AfterEach
    void cleanUp() {
        jdbc.sql("DELETE FROM app_user WHERE username LIKE 'roadmaptest%'").update();
    }

    @Test
    void roadmapIsEmptyUntilItIsSaved() throws Exception {
        expectRoadmap(OWNER, "ALL", RoadmapService.EMPTY_ROADMAP);
        assertThat(roadmapCount(OWNER)).isZero();
    }

    @Test
    void savedDocumentIsReturnedUnchanged() throws Exception {
        // Felder, die das Backend nicht kennt, und Leerzeichen müssen erhalten bleiben.
        String document = "{ \"version\": 1, \"nodes\": [{\"id\": \"n1\", \"x\": 1.50}], \"edges\": [] }";

        save(OWNER, "ALL", document).andExpect(status().isNoContent());

        expectRoadmap(OWNER, "ALL", document);
    }

    @Test
    void savingAgainOverwritesInsteadOfAddingARoadmap() throws Exception {
        save(OWNER, "ALL", document("alt")).andExpect(status().isNoContent());
        save(OWNER, "ALL", document("neu")).andExpect(status().isNoContent());

        expectRoadmap(OWNER, "ALL", document("neu"));
        assertThat(roadmapCount(OWNER)).isEqualTo(1);
    }

    @Test
    void roadmapsAreSeparatedByUserAndScope() throws Exception {
        save(OWNER, "ALL", document("owner-all")).andExpect(status().isNoContent());
        save(OWNER, "GAME", document("owner-game")).andExpect(status().isNoContent());

        expectRoadmap(OTHER, "ALL", RoadmapService.EMPTY_ROADMAP);
        save(OTHER, "ALL", document("other-all")).andExpect(status().isNoContent());

        expectRoadmap(OWNER, "ALL", document("owner-all"));
        expectRoadmap(OWNER, "GAME", document("owner-game"));
        expectRoadmap(OWNER, "ANIME", RoadmapService.EMPTY_ROADMAP);
        expectRoadmap(OTHER, "ALL", document("other-all"));
        expectRoadmap(OTHER, "GAME", RoadmapService.EMPTY_ROADMAP);
    }

    @Test
    void invalidDocumentIsRejectedAndKeepsSavedRoadmap() throws Exception {
        save(OWNER, "ALL", document("alt")).andExpect(status().isNoContent());

        save(OWNER, "ALL", "{\"nodes\":[]}").andExpect(status().isBadRequest());

        expectRoadmap(OWNER, "ALL", document("alt"));
    }

    private void createUser(String username) {
        UserEntity user = new UserEntity();
        user.setUsername(username);
        user.setPasswordHash("hash");
        userRepository.save(user);
    }

    private static String document(String nodeId) {
        return "{\"nodes\":[{\"id\":\"" + nodeId + "\"}],\"edges\":[]}";
    }

    private ResultActions save(String username, String scope, String document) throws Exception {
        return mockMvc.perform(put("/roadmaps/" + scope).with(user(username)).with(csrf())
                .contentType("application/json").content(document));
    }

    private void expectRoadmap(String username, String scope, String document) throws Exception {
        mockMvc.perform(get("/roadmaps/" + scope).with(user(username)))
                .andExpect(status().isOk())
                .andExpect(content().string(document));
    }

    private long roadmapCount(String username) {
        return jdbc.sql("SELECT count(*) FROM roadmap r JOIN app_user u ON u.id = r.user_id WHERE u.username = ?")
                .param(username).query(Long.class).single();
    }
}
