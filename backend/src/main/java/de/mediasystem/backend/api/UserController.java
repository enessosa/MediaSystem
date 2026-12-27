package de.mediasystem.backend.api;

import de.mediasystem.backend.api.action.AccountDeletion;
import de.mediasystem.backend.api.action.PasswordChange;
import de.mediasystem.backend.model.User;
import de.mediasystem.backend.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.NonNull;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class UserController {

    private final UserService userService;
    private final SessionRegistry sessionRegistry;

    public UserController(UserService userService, SessionRegistry sessionRegistry) {
        this.userService = userService;
        this.sessionRegistry = sessionRegistry;
    }

    /**
     * Liefert die Daten des aktuell eingeloggten Nutzers aus der Session.
     * @param authentication der eingeloggte Nutzer, von Spring Security aus der Session eingesetzt
     * @return der Nutzer, ohne Passwort-Hash
     */
    @GetMapping("/users/me")
    public ResponseEntity<@NonNull User> getCurrentUser(Authentication authentication) {
        String username = authentication.getName();
        return ResponseEntity.ok(userService.getCurrentUser(username));
    }

    /**
     * Ändert das Passwort des eingeloggten Nutzers. Die aktuelle Session bleibt gültig.
     * @param change aktuelles und neues Passwort
     * @param authentication der eingeloggte Nutzer
     * @return 204 ohne Body
     */
    @PutMapping("/users/me/password")
    public ResponseEntity<@NonNull Void> changePassword(@RequestBody @Valid PasswordChange change,
                                                        Authentication authentication) {
        userService.changePassword(authentication.getName(), change);
        return ResponseEntity.noContent().build();
    }

    /**
     * Löscht den Account des eingeloggten Nutzers und beendet danach alle seine Sessions, auch auf anderen
     * Geräten - sonst hinge eine Session an einem User, den es nicht mehr gibt.
     * @param deletion das Passwort zur Bestätigung
     * @param authentication der eingeloggte Nutzer
     * @param httpServletRequest die Anfrage, deren Session beendet wird
     * @param httpServletResponse die Antwort
     * @return 204 ohne Body
     */
    @DeleteMapping("/users/me")
    public ResponseEntity<@NonNull Void> deleteAccount(@RequestBody @Valid AccountDeletion deletion,
                                                       Authentication authentication,
                                                       HttpServletRequest httpServletRequest,
                                                       HttpServletResponse httpServletResponse) {
        userService.deleteAccount(authentication.getName(), deletion.password());
        sessionRegistry.getAllSessions(authentication.getPrincipal(), false).forEach(SessionInformation::expireNow);
        new SecurityContextLogoutHandler().logout(httpServletRequest, httpServletResponse, authentication);
        return ResponseEntity.noContent().build();
    }
}
