package de.mediasystem.backend.service;

import de.mediasystem.backend.api.action.Login;
import de.mediasystem.backend.api.action.Registration;
import de.mediasystem.backend.db.store.CodewordStore;
import de.mediasystem.backend.db.store.UserStore;
import de.mediasystem.backend.model.Codeword;
import de.mediasystem.backend.model.User;
import de.mediasystem.backend.service.exception.InvalidCodewordException;
import de.mediasystem.backend.service.exception.UsernameAlreadyExistsException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final User CREATED = new User(1L, "newuser", false, Instant.parse("2026-12-01T10:00:00Z"));

    @Mock
    private UserStore userStore;

    @Mock
    private CodewordStore codewordStore;

    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthService authService;

    @Test
    void registerBelowCapCreatesUserWithoutCodewordCheck() {
        when(userStore.count()).thenReturn(9L);
        when(userStore.create("newuser", "rawPassword", false)).thenReturn(CREATED);

        assertThat(authService.register(registration(null))).isEqualTo(CREATED);

        verifyNoInteractions(codewordStore);
    }

    @Test
    void registerAtCapWithCorrectCodewordCreatesUser() {
        when(userStore.count()).thenReturn(10L);
        when(codewordStore.find()).thenReturn(Optional.of(new Codeword("geheim")));
        when(userStore.create("newuser", "rawPassword", false)).thenReturn(CREATED);

        assertThat(authService.register(registration("geheim"))).isEqualTo(CREATED);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = "falsch")
    void registerAtCapWithWrongOrMissingCodewordThrowsAndDoesNotSave(String codeword) {
        when(userStore.count()).thenReturn(10L);
        when(codewordStore.find()).thenReturn(Optional.of(new Codeword("geheim")));

        assertThatExceptionOfType(InvalidCodewordException.class)
                .isThrownBy(() -> authService.register(registration(codeword)));
        verify(userStore, never()).create(any(), any(), anyBoolean());
    }

    @Test
    void registerAtCapWithNoCodewordConfiguredIsOpenAndCreatesUser() {
        when(userStore.count()).thenReturn(10L);
        when(codewordStore.find()).thenReturn(Optional.empty());
        when(userStore.create("newuser", "rawPassword", false)).thenReturn(CREATED);

        assertThat(authService.register(registration(null))).isEqualTo(CREATED);
    }

    @Test
    void registerFirstUserBecomesAdmin() {
        when(userStore.count()).thenReturn(0L);

        authService.register(registration(null));

        verify(userStore).create("newuser", "rawPassword", true);
    }

    @Test
    void registerLaterUserIsNoAdmin() {
        when(userStore.count()).thenReturn(1L);

        authService.register(registration(null));

        verify(userStore).create("newuser", "rawPassword", false);
    }

    @Test
    void registerUsernameAlreadyTakenThrowsAndDoesNotSave() {
        when(userStore.count()).thenReturn(0L);
        when(userStore.existsByUsername("newuser")).thenReturn(true);

        assertThatExceptionOfType(UsernameAlreadyExistsException.class)
                .isThrownBy(() -> authService.register(registration(null)));
        verify(userStore, never()).create(any(), any(), anyBoolean());
    }

    @Test
    void loginDelegatesToAuthenticationManagerAndReturnsItsResult() {
        Authentication expectedAuthentication = mock(Authentication.class);
        ArgumentCaptor<UsernamePasswordAuthenticationToken> tokenCaptor =
                ArgumentCaptor.forClass(UsernamePasswordAuthenticationToken.class);
        when(authenticationManager.authenticate(tokenCaptor.capture())).thenReturn(expectedAuthentication);

        Authentication result = authService.login(new Login("testuser", "rawPassword"));

        assertThat(result).isEqualTo(expectedAuthentication);
        assertThat(tokenCaptor.getValue().getPrincipal()).isEqualTo("testuser");
        assertThat(tokenCaptor.getValue().getCredentials()).isEqualTo("rawPassword");
    }

    private static Registration registration(String codeword) {
        return new Registration("newuser", "rawPassword", codeword);
    }
}
