package de.mediasystem.backend.model;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class UserEntryTest {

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
    void validEntryHasNoViolations() {
        UserEntry entry = userEntry(Status.WATCHING, 8, "Sehr gut bisher.");

        Set<ConstraintViolation<UserEntry>> violations = validator.validate(entry);

        assertThat(violations).isEmpty();
    }

    @Test
    void nullStatusIsRejected() {
        UserEntry entry = userEntry(null, 8, "Sehr gut bisher.");

        Set<ConstraintViolation<UserEntry>> violations = validator.validate(entry);

        assertThat(violations).isNotEmpty();
    }

    @Test
    void ratingAboveTenIsRejected() {
        UserEntry entry = userEntry(Status.WATCHING, 11, null);

        Set<ConstraintViolation<UserEntry>> violations = validator.validate(entry);

        assertThat(violations).isNotEmpty();
    }

    @Test
    void ratingBelowOneIsRejected() {
        UserEntry entry = userEntry(Status.WATCHING, 0, null);

        Set<ConstraintViolation<UserEntry>> violations = validator.validate(entry);

        assertThat(violations).isNotEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 10})
    void ratingLimitsAreAllowed(int rating) {
        assertThat(validator.validate(userEntry(Status.COMPLETED, rating, null))).isEmpty();
    }

    @Test
    void nullRatingAndNoteAreAllowed() {
        UserEntry entry = userEntry(Status.PLANNED, null, null);

        Set<ConstraintViolation<UserEntry>> violations = validator.validate(entry);

        assertThat(violations).isEmpty();
    }

    private static UserEntry userEntry(Status status, Integer rating, String note) {
        UserEntry entry = new UserEntry();
        entry.setStatus(status);
        entry.setRating(rating);
        entry.setNote(note);
        return entry;
    }
}
