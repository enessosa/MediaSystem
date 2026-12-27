package de.mediasystem.backend.service;

import de.mediasystem.backend.api.action.PasswordChange;
import de.mediasystem.backend.db.store.UserStore;
import de.mediasystem.backend.model.User;
import de.mediasystem.backend.service.exception.LastAdminException;
import de.mediasystem.backend.service.exception.WrongPasswordException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    private static final Instant CREATED_AT = Instant.parse("2026-12-01T10:00:00Z");
    private static final User USER = new User(7L, "enes", false, CREATED_AT);
    private static final User ADMIN = new User(1L, "chef", true, CREATED_AT);

    @Mock
    private UserStore userStore;

    @InjectMocks
    private UserService userService;

    @Test
    void getCurrentUserReturnsUser() {
        when(userStore.findByUsername("enes")).thenReturn(Optional.of(USER));

        assertThat(userService.getCurrentUser("enes")).isEqualTo(USER);
        assertThat(userService.getUserIdByUsername("enes")).isEqualTo(7L);
    }

    @Test
    void getCurrentUserThrowsWhenUserDoesNotExist() {
        when(userStore.findByUsername("geloescht")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getCurrentUser("geloescht"))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void changePasswordWithCorrectCurrentPasswordStoresNewPassword() {
        givenUserWithPassword(USER, "altesPasswort", true);

        userService.changePassword("enes", new PasswordChange("altesPasswort", "neuesPasswort"));

        verify(userStore).changePassword(7L, "neuesPasswort");
    }

    @Test
    void changePasswordWithWrongCurrentPasswordThrowsAndSavesNothing() {
        givenUserWithPassword(USER, "falsch", false);

        assertThatThrownBy(() -> userService.changePassword("enes", new PasswordChange("falsch", "neuesPasswort")))
                .isInstanceOf(WrongPasswordException.class);
        verify(userStore, never()).changePassword(any(), any());
    }

    @Test
    void deleteAccountWithCorrectPasswordDeletesUser() {
        givenUserWithPassword(USER, "passwort", true);

        userService.deleteAccount("enes", "passwort");

        verify(userStore).delete(7L);
    }

    @Test
    void deleteAccountWithWrongPasswordThrowsAndDeletesNothing() {
        givenUserWithPassword(USER, "falsch", false);

        assertThatThrownBy(() -> userService.deleteAccount("enes", "falsch"))
                .isInstanceOf(WrongPasswordException.class);
        verify(userStore, never()).delete(any());
    }

    @Test
    void deleteAccountOfLastAdminThrowsAndDeletesNothing() {
        givenUserWithPassword(ADMIN, "passwort", true);
        when(userStore.countAdmins()).thenReturn(1L);

        assertThatThrownBy(() -> userService.deleteAccount("chef", "passwort"))
                .isInstanceOf(LastAdminException.class);
        verify(userStore, never()).delete(any());
    }

    @Test
    void deleteAccountOfAdminWithOtherAdminsDeletesUser() {
        givenUserWithPassword(ADMIN, "passwort", true);
        when(userStore.countAdmins()).thenReturn(2L);

        userService.deleteAccount("chef", "passwort");

        verify(userStore).delete(1L);
    }

    private void givenUserWithPassword(User user, String password, boolean matches) {
        when(userStore.findByUsername(user.username())).thenReturn(Optional.of(user));
        when(userStore.passwordMatches(user.id(), password)).thenReturn(matches);
    }
}
