package de.mediasystem.backend.service;

import de.mediasystem.backend.db.store.CodewordStore;
import de.mediasystem.backend.model.Codeword;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

@Service
public class AdminService {

    private final CodewordStore codewordStore;

    public AdminService(CodewordStore codewordStore) {
        this.codewordStore = codewordStore;
    }

    /**
     * Setzt/ändert das Signup-Codewort (ab dem 11. Nutzer Pflicht, siehe AuthService.register).
     * Zusätzlich zur URL-Regel in SecurityConfig ("/admin/**" -> ROLE_ADMIN) hier nochmal per
     * {@code @PreAuthorize} geprüft - zweite, unabhängige Schutzschicht direkt an der sensiblen Methode
     * (siehe learn-progress/Defense-in-Depth-Autorisierung.md).
     * @param codeword das neue Codewort
     */
    @PreAuthorize("hasRole('ADMIN')")
    public void updateCodeword(Codeword codeword) {
        codewordStore.save(codeword);
    }

    /**
     * Liefert das aktuelle Signup-Codewort, damit der Admin es einsehen und weitergeben kann.
     * @return das Codewort; sein Wert ist null, wenn keins gesetzt ist (Registrierung dann offen)
     */
    @PreAuthorize("hasRole('ADMIN')")
    public Codeword getCodeword() {
        return codewordStore.find().orElseGet(() -> new Codeword(null));
    }

    /**
     * Entfernt das Codewort - ab dann ist die Registrierung auch ab dem 11. Nutzer offen.
     */
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteCodeword() {
        codewordStore.delete();
    }
}
