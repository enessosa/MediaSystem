package de.mediasystem.backend.db.store;

import de.mediasystem.backend.db.entity.AdminEntity;
import de.mediasystem.backend.db.entity.UserEntity;
import de.mediasystem.backend.db.repository.UserRepository;
import de.mediasystem.backend.model.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserStoreTest {

    private static final Instant CREATED_AT = Instant.parse("2026-12-01T10:00:00Z");

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserStore userStore;

    @Test
    void findByUsernameMapsUser() {
        when(userRepository.findByUsername("enes")).thenReturn(Optional.of(fill(new UserEntity())));

        assertThat(userStore.findByUsername("enes")).contains(new User(7L, "enes", false, CREATED_AT));
    }

    @Test
    void findByUsernameSetsAdminFlagForAdmin() {
        // Hibernate liefert für Zeilen mit role = 'ADMIN' eine AdminEntity - das simulieren wir hier
        when(userRepository.findByUsername("enes")).thenReturn(Optional.of(fill(new AdminEntity())));

        assertThat(userStore.findByUsername("enes")).contains(new User(7L, "enes", true, CREATED_AT));
    }

    @Test
    void createStoresHashInsteadOfPlaintextPassword() {
        UserEntity saved = create(false);

        assertThat(saved).isNotInstanceOf(AdminEntity.class);
        assertThat(saved.getUsername()).isEqualTo("newuser");
        assertThat(saved.getPasswordHash()).isEqualTo("hashed-password");
    }

    @Test
    void createAdminStoresAdminEntity() {
        assertThat(create(true)).isInstanceOf(AdminEntity.class);
    }

    @Test
    void passwordMatchesComparesWithStoredHash() {
        when(userRepository.findById(7L)).thenReturn(Optional.of(fill(new UserEntity())));
        when(passwordEncoder.matches("richtig", "hashed-password")).thenReturn(true);
        when(passwordEncoder.matches("falsch", "hashed-password")).thenReturn(false);

        assertThat(userStore.passwordMatches(7L, "richtig")).isTrue();
        assertThat(userStore.passwordMatches(7L, "falsch")).isFalse();
    }

    @Test
    void changePasswordStoresNewHash() {
        UserEntity entity = fill(new UserEntity());
        when(userRepository.findById(7L)).thenReturn(Optional.of(entity));
        when(passwordEncoder.encode("neuesPasswort")).thenReturn("neuer-hash");

        userStore.changePassword(7L, "neuesPasswort");

        assertThat(entity.getPasswordHash()).isEqualTo("neuer-hash");
        verify(userRepository).save(entity);
    }

    @Test
    void findUserDetailsContainsHashAndRoleUser() {
        when(userRepository.findByUsername("enes")).thenReturn(Optional.of(fill(new UserEntity())));

        UserDetails details = userStore.findUserDetails("enes").orElseThrow();

        assertThat(details.getUsername()).isEqualTo("enes");
        assertThat(details.getPassword()).isEqualTo("hashed-password");
        assertThat(details.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_USER");
    }

    @Test
    void findUserDetailsGrantsRoleAdminForAdmin() {
        when(userRepository.findByUsername("enes")).thenReturn(Optional.of(fill(new AdminEntity())));

        assertThat(userStore.findUserDetails("enes").orElseThrow().getAuthorities())
                .extracting(Object::toString)
                .containsExactlyInAnyOrder("ROLE_USER", "ROLE_ADMIN");
    }

    private UserEntity create(boolean admin) {
        when(passwordEncoder.encode("rawPassword")).thenReturn("hashed-password");
        when(userRepository.save(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User created = userStore.create("newuser", "rawPassword", admin);

        assertThat(created.username()).isEqualTo("newuser");
        assertThat(created.admin()).isEqualTo(admin);
        ArgumentCaptor<UserEntity> saved = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(saved.capture());
        return saved.getValue();
    }

    private static UserEntity fill(UserEntity entity) {
        entity.setId(7L);
        entity.setUsername("enes");
        entity.setPasswordHash("hashed-password");
        entity.setCreatedAt(CREATED_AT);
        return entity;
    }
}
