package de.mediasystem.backend.api;

import de.mediasystem.backend.model.Codeword;
import de.mediasystem.backend.service.AdminService;
import lombok.NonNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminControllerTest {

    @Mock
    private AdminService adminService;

    @InjectMocks
    private AdminController adminController;

    @Test
    void updateCodewordValidRequestReturnsNoContentAndCallsService() {
        Codeword codeword = new Codeword("neuesGeheimnis");

        ResponseEntity<@NonNull Void> response = adminController.updateCodeword(codeword);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(adminService).updateCodeword(codeword);
    }

    @Test
    void getCodewordReturnsOkWithCurrentCodeword() {
        when(adminService.getCodeword()).thenReturn(new Codeword("geheim"));

        ResponseEntity<@NonNull Codeword> response = adminController.getCodeword();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(new Codeword("geheim"));
    }

    @Test
    void deleteCodewordReturnsNoContentAndCallsService() {
        ResponseEntity<@NonNull Void> response = adminController.deleteCodeword();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(adminService).deleteCodeword();
    }
}
