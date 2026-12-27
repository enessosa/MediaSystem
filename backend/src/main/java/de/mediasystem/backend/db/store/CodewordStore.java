package de.mediasystem.backend.db.store;

import de.mediasystem.backend.db.entity.AppSettingEntity;
import de.mediasystem.backend.db.repository.AppSettingRepository;
import de.mediasystem.backend.model.Codeword;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Speichert das Signup-Codewort. Nur hier werden {@link Codeword} und {@link AppSettingEntity} ineinander
 * umgewandelt. Es ist ein gemeinsamer Einladungscode, kein persönliches Passwort - deshalb im Klartext.
 */
@Component
@Transactional
public class CodewordStore {

    private static final String CODEWORD_KEY = "signup_codeword";

    private final AppSettingRepository appSettingRepository;

    public CodewordStore(AppSettingRepository appSettingRepository) {
        this.appSettingRepository = appSettingRepository;
    }

    public Optional<Codeword> find() {
        return appSettingRepository.findById(CODEWORD_KEY).map(entity -> new Codeword(entity.getValue()));
    }

    /**
     * Legt das Codewort an oder überschreibt das bestehende.
     * @param codeword das neue Codewort
     */
    public void save(Codeword codeword) {
        AppSettingEntity entity = appSettingRepository.findById(CODEWORD_KEY).orElseGet(AppSettingEntity::new);
        entity.setKey(CODEWORD_KEY);
        entity.setValue(codeword.codeword());
        appSettingRepository.save(entity);
    }

    public void delete() {
        appSettingRepository.deleteById(CODEWORD_KEY);
    }
}
