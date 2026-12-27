package de.mediasystem.backend.db.store;

import de.mediasystem.backend.db.entity.AppSettingEntity;
import de.mediasystem.backend.db.repository.AppSettingRepository;
import de.mediasystem.backend.model.Codeword;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CodewordStoreTest {

    private static final String CODEWORD_KEY = "signup_codeword";

    @Mock
    private AppSettingRepository appSettingRepository;

    @InjectMocks
    private CodewordStore codewordStore;

    @Test
    void saveCreatesNewSettingWhenNoneExists() {
        when(appSettingRepository.findById(CODEWORD_KEY)).thenReturn(Optional.empty());

        codewordStore.save(new Codeword("neuesGeheimnis"));

        ArgumentCaptor<AppSettingEntity> saved = ArgumentCaptor.forClass(AppSettingEntity.class);
        verify(appSettingRepository).save(saved.capture());
        assertThat(saved.getValue().getKey()).isEqualTo(CODEWORD_KEY);
        assertThat(saved.getValue().getValue()).isEqualTo("neuesGeheimnis");
    }

    @Test
    void saveOverwritesExistingSetting() {
        AppSettingEntity existing = setting("altesGeheimnis");
        when(appSettingRepository.findById(CODEWORD_KEY)).thenReturn(Optional.of(existing));

        codewordStore.save(new Codeword("neuesGeheimnis"));

        verify(appSettingRepository).save(existing);
        assertThat(existing.getValue()).isEqualTo("neuesGeheimnis");
    }

    @Test
    void findReturnsStoredCodeword() {
        when(appSettingRepository.findById(CODEWORD_KEY)).thenReturn(Optional.of(setting("geheim")));

        assertThat(codewordStore.find()).contains(new Codeword("geheim"));
    }

    @Test
    void findWithoutSettingIsEmpty() {
        when(appSettingRepository.findById(CODEWORD_KEY)).thenReturn(Optional.empty());

        assertThat(codewordStore.find()).isEmpty();
    }

    @Test
    void deleteRemovesSetting() {
        codewordStore.delete();

        verify(appSettingRepository).deleteById(CODEWORD_KEY);
    }

    private static AppSettingEntity setting(String value) {
        AppSettingEntity setting = new AppSettingEntity();
        setting.setKey(CODEWORD_KEY);
        setting.setValue(value);
        return setting;
    }
}
