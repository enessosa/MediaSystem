package de.mediasystem.backend.service;

import de.mediasystem.backend.db.store.UserStore;
import org.jspecify.annotations.NonNull;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;


@Service
public class AppUserDetailsService implements UserDetailsService {

    private final UserStore userStore;

    public AppUserDetailsService(UserStore userStore) {
        this.userStore = userStore;
    }

    /**
     * Lädt die Login-Daten zum Username. Aufgerufen von Spring Security beim Login.
     *
     * @param username der eingegebene Username
     * @return UserDetails des Nutzers
     * @throws UsernameNotFoundException wenn kein solcher Nutzer existiert
     */
    @Override
    public @NonNull UserDetails loadUserByUsername(@NonNull String username) throws UsernameNotFoundException {
        return userStore.findUserDetails(username).orElseThrow(() -> new UsernameNotFoundException(username));
    }

}
