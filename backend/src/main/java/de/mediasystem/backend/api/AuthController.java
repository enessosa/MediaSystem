package de.mediasystem.backend.api;

import de.mediasystem.backend.api.action.Login;
import de.mediasystem.backend.api.action.Registration;
import de.mediasystem.backend.model.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.NonNull;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import de.mediasystem.backend.service.AuthService;

@RestController
public class AuthController {

    private final AuthService authService;
    private final SecurityContextRepository repository;
    private final SessionAuthenticationStrategy sessionStrategy;

    public AuthController(AuthService authService, SecurityContextRepository repository,
                          SessionAuthenticationStrategy sessionStrategy) {
        this.authService = authService;
        this.repository = repository;
        this.sessionStrategy = sessionStrategy;
    }

    @PostMapping("/auth/register")
    public ResponseEntity<@NonNull User> register(@RequestBody @Valid Registration registration) {
        return ResponseEntity.status(201).body(authService.register(registration));
    }

    /**
     * Loggt einen Nutzer per Username ein und persistiert die Server-Side Session. Eine schon bestehende
     * Session bekommt dabei eine neue ID (Schutz vor Session-Fixation).
     * @param login Login-Credentials
     * @param httpServletRequest die eingehende HTTP-Anfrage, für die die Session gespeichert wird
     * @param httpServletResponse die HTTP-Antwort, in die das Session-Cookie geschrieben wird
     * @return das Authentication-Objekt des eingeloggten Nutzers
     */
    @PostMapping("/auth/login")
    public ResponseEntity<@NonNull Authentication> login(@RequestBody @Valid Login login,
                                                         HttpServletRequest httpServletRequest,
                                                         HttpServletResponse httpServletResponse) {
        Authentication auth = authService.login(login);
        sessionStrategy.onAuthentication(auth, httpServletRequest, httpServletResponse);
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        repository.saveContext(context, httpServletRequest, httpServletResponse);
        return ResponseEntity.ok(auth);
    }

}
