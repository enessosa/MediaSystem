package de.mediasystem.backend.model;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class MediaItemTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    void validExternalItemHasNoViolations() {
        MediaItem item = mediaItem("Naruto", MediaType.MANGA, SourceType.ANILIST, "1");

        Set<ConstraintViolation<MediaItem>> violations = validator.validate(item);

        assertThat(violations).isEmpty();
    }

    @Test
    void validManualItemWithoutExternalIdHasNoViolations() {
        MediaItem item = mediaItem("Eigener Eintrag", MediaType.BOOK, SourceType.MANUAL, null);

        Set<ConstraintViolation<MediaItem>> violations = validator.validate(item);

        assertThat(violations).isEmpty();
    }

    @Test
    void blankTitleIsRejected() {
        MediaItem item = mediaItem("", MediaType.MANGA, SourceType.ANILIST, "1");

        Set<ConstraintViolation<MediaItem>> violations = validator.validate(item);

        assertThat(violations).isNotEmpty();
    }

    @Test
    void nullMediaTypeIsRejected() {
        MediaItem item = mediaItem("Naruto", null, SourceType.ANILIST, "1");

        Set<ConstraintViolation<MediaItem>> violations = validator.validate(item);

        assertThat(violations).isNotEmpty();
    }

    @Test
    void nullSourceTypeIsRejected() {
        MediaItem item = mediaItem("Naruto", MediaType.MANGA, null, "1");

        Set<ConstraintViolation<MediaItem>> violations = validator.validate(item);

        assertThat(violations).isNotEmpty();
    }

    @Test
    void missingExternalIdForNonManualSourceIsRejected() {
        MediaItem item = mediaItem("Naruto", MediaType.MANGA, SourceType.ANILIST, null);

        Set<ConstraintViolation<MediaItem>> violations = validator.validate(item);

        assertThat(violations).isNotEmpty();
    }

    @Test
    void blankExternalIdForNonManualSourceIsRejected() {
        MediaItem item = mediaItem("Naruto", MediaType.MANGA, SourceType.ANILIST, "   ");

        Set<ConstraintViolation<MediaItem>> violations = validator.validate(item);

        assertThat(violations).isNotEmpty();
    }

    private static MediaItem mediaItem(String title, MediaType mediaType, SourceType sourceType, String externalId) {
        MediaItem item = new MediaItem();
        item.setTitle(title);
        item.setMediaType(mediaType);
        item.setSourceType(sourceType);
        item.setExternalId(externalId);
        return item;
    }
}
