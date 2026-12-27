package de.mediasystem.backend.service;

import de.mediasystem.backend.api.action.Login;
import de.mediasystem.backend.api.action.Registration;
import de.mediasystem.backend.db.store.CodewordStore;
import de.mediasystem.backend.db.store.UserStore;
import de.mediasystem.backend.model.Codeword;
import de.mediasystem.backend.model.User;
import de.mediasystem.backend.service.exception.InvalidCodewordException;
import de.mediasystem.backend.service.exception.UsernameAlreadyExistsException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.Optional;

@Service
public class AuthService {

    private final UserStore userStore;
    private final CodewordStore codewordStore;
    private final AuthenticationManager authenticationManager;

    public AuthService(UserStore userStore, CodewordStore codewordStore, AuthenticationManager authenticationManager) {
        this.userStore = userStore;
        this.codewordStore = codewordStore;
        this.authenticationManager = authenticationManager;
    }

    /**
     * Registriert einen neuen Nutzer, inkl. Signup-Cap/Codewort-Prüfung und Duplikat-Prüfung.
     * Ab dem 11. Nutzer ist das Codewort Pflicht - aber nur, wenn ein Admin eins gesetzt hat. Ohne Codewort
     * ist die Registrierung offen (bewusst, für privates Hosting; der Admin kann es jederzeit wieder setzen).
     * Der allererste Nutzer wird automatisch Admin, damit jede neue Instanz einen Betreiber hat.
     * @param registration die Registrierungsdaten
     * @return der neu angelegte Nutzer
     */
    public User register(Registration registration) {
        long userCount = userStore.count();
        if (userCount >= 10) {
            Optional<Codeword> codeword = codewordStore.find();
            if (codeword.isPresent() && !Objects.equals(registration.codeword(), codeword.get().codeword())) {
                throw new InvalidCodewordException();
            }
        }
        if (userStore.existsByUsername(registration.username())) {
            throw new UsernameAlreadyExistsException("Username is already registered");
        }

        return userStore.create(registration.username(), registration.password(), userCount == 0);
    }

    /**
     * Authentifiziert einen Nutzer per Username und Passwort.
     * @param login Login-Credentials
     * @return das Authentication-Objekt des eingeloggten Nutzers
     */
    public Authentication login(Login login) {
        UsernamePasswordAuthenticationToken token = new UsernamePasswordAuthenticationToken(
                login.identifier(),
                login.password());
        return authenticationManager.authenticate(token);
    }
}
