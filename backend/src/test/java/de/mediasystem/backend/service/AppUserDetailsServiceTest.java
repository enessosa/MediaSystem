package de.mediasystem.backend.service;

import de.mediasystem.backend.db.store.UserStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppUserDetailsServiceTest {

    @Mock
    private UserStore userStore;

    @InjectMocks
    private AppUserDetailsService appUserDetailsService;

    @Test
    void loadUserByUsernameReturnsDetailsOfExistingUser() {
        UserDetails details = User.withUsername("testuser").password("hashed-password").roles("USER").build();
        when(userStore.findUserDetails("testuser")).thenReturn(Optional.of(details));

        assertThat(appUserDetailsService.loadUserByUsername("testuser")).isSameAs(details);
    }

    @Test
    void loadUserByUsernameThrowsWhenUserNotFound() {
        when(userStore.findUserDetails("ghost")).thenReturn(Optional.empty());

        assertThatExceptionOfType(UsernameNotFoundException.class)
                .isThrownBy(() -> appUserDetailsService.loadUserByUsername("ghost"));
    }
}
