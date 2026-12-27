package de.mediasystem.backend.api;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Registrierung, Login, Passwort, Account-Löschung und Codewort vom JSON bis zur echten Datenbank. Tests, die
 * einen bestimmten Gesamtbestand brauchen (erster Nutzer, 11. Nutzer), leeren die Tabellen und sind deshalb
 * {@code @Transactional}: danach wird alles zurückgerollt.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AccountApiTest {

    private static final String USERNAME = "accounttest1";
    private static final String PASSWORD = "klartext-alt";
    private static final String NEW_PASSWORD = "klartext-neu";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private DataSource dataSource;

    private JdbcClient jdbc;

    @BeforeEach
    void setUp() {
        jdbc = JdbcClient.create(dataSource);
        cleanUp();
    }

    @AfterEach
    void cleanUp() {
        jdbc.sql("DELETE FROM app_user WHERE username LIKE 'accounttest%'").update();
    }

    @Test
    @Transactional
    void registerLoginAndMeReturnUserButNeverThePassword() throws Exception {
        emptyDatabase();

        String registered = body(register(USERNAME, null).andExpect(status().isCreated()));
        MockHttpSession session = new MockHttpSession();
        String loggedIn = body(login(PASSWORD, session).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(USERNAME))
                .andExpect(jsonPath("$.authorities").isArray()));
        String me = body(mockMvc.perform(get("/users/me").session(session)).andExpect(status().isOk()));

        for (String user : List.of(registered, me)) {
            Map<String, Object> fields = JsonPath.read(user, "$");
            assertThat(fields).containsOnlyKeys("id", "username", "admin", "createdAt")
                    .containsEntry("username", USERNAME).containsEntry("admin", true)
                    .doesNotContainValue(null);
        }
        String hash = passwordHash();
        assertThat(passwordEncoder.matches(PASSWORD, hash)).isTrue();
        for (String response : List.of(registered, loggedIn, me)) {
            assertThat(JsonPath.<List<Object>>read(response, "$..['password']")).isEmpty();
            assertThat(JsonPath.<List<Object>>read(response, "$..['passwordHash']")).isEmpty();
            assertThat(response).doesNotContain(PASSWORD, hash);
        }
    }

    @Test
    @Transactional
    void onlyFirstRegisteredUserBecomesAdmin() throws Exception {
        emptyDatabase();

        register(USERNAME, null).andExpect(status().isCreated()).andExpect(jsonPath("$.admin").value(true));
        register("accounttest2", null).andExpect(status().isCreated()).andExpect(jsonPath("$.admin").value(false));
    }

    @Test
    @Transactional
    void eleventhUserNeedsCodewordOnlyWhileOneIsSet() throws Exception {
        emptyDatabase();
        for (int i = 0; i < 10; i++) {
            insertUser("accountfull" + i);
        }
        putCodeword("{\"codeword\": \"geheim\"}").andExpect(status().isNoContent());

        register(USERNAME, null).andExpect(status().isBadRequest());
        register(USERNAME, "falsch").andExpect(status().isBadRequest());
        register(USERNAME, "geheim").andExpect(status().isCreated()).andExpect(jsonPath("$.admin").value(false));

        mockMvc.perform(delete("/admin/codeword").with(user("chef").roles("ADMIN")).with(csrf()))
                .andExpect(status().isNoContent());
        register("accounttest2", null).andExpect(status().isCreated());
    }

    @Test
    @Transactional
    void registerRejectsTakenUsername() throws Exception {
        emptyDatabase();
        insertUser(USERNAME);

        register(USERNAME, null).andExpect(status().isConflict());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{\"password\": \"passwort\"}",
        "{\"username\": \"abc\", \"password\": \"passwort\"}",
        "{\"username\": \"accounttest12345\", \"password\": \"passwort\"}",
        "{\"username\": \"accounttest1\", \"password\": \" \"}"
    })
    void registerRejectsInvalidInput(String body) throws Exception {
        mockMvc.perform(post("/auth/register").contentType("application/json").content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loginWithWrongPasswordIsUnauthorized() throws Exception {
        insertUser(USERNAME);

        login("falsch", new MockHttpSession()).andExpect(status().isUnauthorized());
    }

    @Test
    void changePasswordReplacesHashAndKeepsCurrentSession() throws Exception {
        insertUser(USERNAME);
        MockHttpSession session = new MockHttpSession();
        login(PASSWORD, session).andExpect(status().isOk());

        changePassword(session, "falsch", NEW_PASSWORD).andExpect(status().isBadRequest());
        changePassword(session, PASSWORD, " ").andExpect(status().isBadRequest());
        assertThat(passwordEncoder.matches(PASSWORD, passwordHash())).isTrue();

        changePassword(session, PASSWORD, NEW_PASSWORD).andExpect(status().isNoContent());

        assertThat(passwordEncoder.matches(NEW_PASSWORD, passwordHash())).isTrue();
        mockMvc.perform(get("/users/me").session(session)).andExpect(status().isOk());
        login(PASSWORD, new MockHttpSession()).andExpect(status().isUnauthorized());
        login(NEW_PASSWORD, new MockHttpSession()).andExpect(status().isOk());
    }

    @Test
    void deleteAccountNeedsPasswordAndEndsSession() throws Exception {
        insertUser(USERNAME);
        MockHttpSession session = new MockHttpSession();
        login(PASSWORD, session).andExpect(status().isOk());

        deleteAccount(session, "falsch").andExpect(status().isBadRequest());
        deleteAccount(session, "").andExpect(status().isBadRequest());
        assertThat(userExists()).isTrue();

        deleteAccount(session, PASSWORD).andExpect(status().isNoContent());

        assertThat(userExists()).isFalse();
        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    @Transactional
    void lastAdminCannotDeleteAccount() throws Exception {
        emptyDatabase();
        register(USERNAME, null).andExpect(status().isCreated());
        MockHttpSession session = new MockHttpSession();
        login(PASSWORD, session).andExpect(status().isOk());

        deleteAccount(session, PASSWORD).andExpect(status().isConflict());

        assertThat(userExists()).isTrue();
        mockMvc.perform(get("/users/me").session(session)).andExpect(status().isOk());
    }

    @Test
    @Transactional
    void codewordIsNullUntilItIsSet() throws Exception {
        emptyDatabase();
        getCodeword().andExpect(content().string("{\"codeword\":null}"));

        putCodeword("{\"codeword\": \"geheim\"}").andExpect(status().isNoContent());

        getCodeword().andExpect(content().string("{\"codeword\":\"geheim\"}"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"codeword\": null}", "{\"codeword\": \"\"}", "{\"codeword\": \"  \"}"})
    void codewordMustNotBeBlank(String body) throws Exception {
        putCodeword(body).andExpect(status().isBadRequest());
    }

    /** Nur in {@code @Transactional}-Tests verwenden, sonst wären die Daten wirklich weg. */
    private void emptyDatabase() {
        jdbc.sql("DELETE FROM app_user").update();
        jdbc.sql("DELETE FROM app_setting").update();
    }

    private void insertUser(String username) {
        jdbc.sql("INSERT INTO app_user (username, password_hash, role) VALUES (?, ?, 'USER')")
                .param(username).param(passwordEncoder.encode(PASSWORD)).update();
    }

    private boolean userExists() {
        return jdbc.sql("SELECT count(*) FROM app_user WHERE username = ?").param(USERNAME)
                .query(Long.class).single() == 1;
    }

    private String passwordHash() {
        return jdbc.sql("SELECT password_hash FROM app_user WHERE username = ?").param(USERNAME)
                .query(String.class).single();
    }

    private ResultActions register(String username, String codeword) throws Exception {
        String codewordJson = codeword == null ? "null" : "\"" + codeword + "\"";
        return mockMvc.perform(post("/auth/register").contentType("application/json").content("""
                {"username": "%s", "password": "%s", "codeword": %s}
                """.formatted(username, PASSWORD, codewordJson)));
    }

    private ResultActions login(String password, MockHttpSession session) throws Exception {
        return mockMvc.perform(post("/auth/login").session(session).contentType("application/json").content("""
                {"identifier": "%s", "password": "%s"}
                """.formatted(USERNAME, password)));
    }

    private ResultActions changePassword(MockHttpSession session, String current, String next) throws Exception {
        return mockMvc.perform(put("/users/me/password").session(session).with(csrf())
                .contentType("application/json").content("""
                        {"currentPassword": "%s", "newPassword": "%s"}
                        """.formatted(current, next)));
    }

    private ResultActions deleteAccount(MockHttpSession session, String password) throws Exception {
        return mockMvc.perform(delete("/users/me").session(session).with(csrf())
                .contentType("application/json").content("{\"password\": \"" + password + "\"}"));
    }

    private ResultActions putCodeword(String body) throws Exception {
        return mockMvc.perform(put("/admin/codeword").with(user("chef").roles("ADMIN")).with(csrf())
                .contentType("application/json").content(body));
    }

    private ResultActions getCodeword() throws Exception {
        return mockMvc.perform(get("/admin/codeword").with(user("chef").roles("ADMIN"))).andExpect(status().isOk());
    }

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }
}
