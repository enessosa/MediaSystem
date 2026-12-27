package de.mediasystem.backend.api;

import de.mediasystem.backend.db.entity.UserEntity;
import de.mediasystem.backend.db.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Login und Account-Löschung mit echter Security-Konfiguration; die Daten werden nach jedem Test zurückgerollt. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SessionHandlingTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        createUser("sessiontest1");
        createUser("sessiontest2");
    }

    @Test
    void loginChangesIdOfExistingSession() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String idBeforeLogin = session.getId();

        login("sessiontest1", session);

        assertThat(session.getId()).isNotEqualTo(idBeforeLogin);
        mockMvc.perform(get("/users/me").session(session)).andExpect(status().isOk());
    }

    @Test
    void deleteAccountEndsAllSessionsOfThatUserOnly() throws Exception {
        MockHttpSession laptop = login("sessiontest1", new MockHttpSession());
        MockHttpSession phone = login("sessiontest1", new MockHttpSession());
        MockHttpSession otherUser = login("sessiontest2", new MockHttpSession());

        deleteAccount(laptop);

        assertThat(laptop.isInvalid()).isTrue();
        mockMvc.perform(get("/users/me").session(phone)).andExpect(status().isForbidden());
        assertThat(phone.isInvalid()).isTrue();
        mockMvc.perform(get("/users/me").session(otherUser)).andExpect(status().isOk());
    }

    @Test
    void oldSessionDoesNotWorkForNewAccountWithSameUsername() throws Exception {
        MockHttpSession laptop = login("sessiontest1", new MockHttpSession());
        MockHttpSession phone = login("sessiontest1", new MockHttpSession());
        deleteAccount(laptop);

        createUser("sessiontest1");
        MockHttpSession newAccount = login("sessiontest1", new MockHttpSession());

        mockMvc.perform(get("/users/me").session(phone)).andExpect(status().isForbidden());
        mockMvc.perform(get("/users/me").session(newAccount)).andExpect(status().isOk());
    }

    private void createUser(String username) {
        UserEntity user = new UserEntity();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode("passwort"));
        userRepository.saveAndFlush(user);
    }

    private MockHttpSession login(String username, MockHttpSession session) throws Exception {
        mockMvc.perform(post("/auth/login").session(session).with(this::withValidSessionCookie)
                        .contentType("application/json")
                        .content("{\"identifier\":\"" + username + "\",\"password\":\"passwort\"}"))
                .andExpect(status().isOk());
        return session;
    }

    /** Ein Server erkennt die Session am mitgeschickten Cookie, im Mock-Request muss man das selbst setzen. */
    private MockHttpServletRequest withValidSessionCookie(MockHttpServletRequest request) {
        request.setRequestedSessionIdValid(true);
        return request;
    }

    private void deleteAccount(MockHttpSession session) throws Exception {
        mockMvc.perform(delete("/users/me").session(session).with(csrf()).contentType("application/json")
                        .content("{\"password\":\"passwort\"}"))
                .andExpect(status().isNoContent());
        userRepository.flush();
    }
}
