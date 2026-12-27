package de.mediasystem.backend.service;

import de.mediasystem.backend.db.store.CodewordStore;
import de.mediasystem.backend.model.Codeword;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock
    private CodewordStore codewordStore;

    @InjectMocks
    private AdminService adminService;

    @Test
    void updateCodewordSavesCodeword() {
        Codeword codeword = new Codeword("neuesGeheimnis");

        adminService.updateCodeword(codeword);

        verify(codewordStore).save(codeword);
    }

    @Test
    void getCodewordReturnsStoredCodeword() {
        when(codewordStore.find()).thenReturn(Optional.of(new Codeword("geheim")));

        assertThat(adminService.getCodeword()).isEqualTo(new Codeword("geheim"));
    }

    @Test
    void getCodewordWithoutSettingReturnsNullValue() {
        when(codewordStore.find()).thenReturn(Optional.empty());

        assertThat(adminService.getCodeword().codeword()).isNull();
    }

    @Test
    void deleteCodewordRemovesCodeword() {
        adminService.deleteCodeword();

        verify(codewordStore).delete();
    }
}
