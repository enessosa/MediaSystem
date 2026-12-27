package de.mediasystem.backend.api;

import de.mediasystem.backend.model.Codeword;
import de.mediasystem.backend.service.AdminService;
import jakarta.validation.Valid;
import lombok.NonNull;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    /**
     * Setzt/ändert das Signup-Codewort. Nur für ROLE_ADMIN erreichbar (SecurityConfig + zusätzlich
     * {@code @PreAuthorize} direkt auf AdminService.updateCodeword).
     * @param codeword das neue Codewort
     * @return 204, kein Body nötig
     */
    @PutMapping("/admin/codeword")
    public ResponseEntity<@NonNull Void> updateCodeword(@RequestBody @Valid Codeword codeword) {
        adminService.updateCodeword(codeword);
        return ResponseEntity.noContent().build();
    }

    /**
     * Liefert das aktuelle Signup-Codewort (Wert null, wenn keins gesetzt ist).
     * @return das Codewort
     */
    @GetMapping("/admin/codeword")
    public ResponseEntity<@NonNull Codeword> getCodeword() {
        return ResponseEntity.ok(adminService.getCodeword());
    }

    /**
     * Entfernt das Signup-Codewort, die Registrierung ist danach offen.
     * @return 204, kein Body nötig
     */
    @DeleteMapping("/admin/codeword")
    public ResponseEntity<@NonNull Void> deleteCodeword() {
        adminService.deleteCodeword();
        return ResponseEntity.noContent().build();
    }
}
