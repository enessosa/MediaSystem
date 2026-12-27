package de.mediasystem.backend.config;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.springframework.boot.jackson.JacksonMixin;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * /auth/login gibt das Authentication-Objekt von Spring Security aus, und darin steckt der Nutzer als
 * {@link UserDetails}. Dessen Passwort-Feld (der Hash) leert Spring Security nach dem Login zwar, es soll aber
 * unabhängig davon gar nicht erst im JSON stehen.
 */
@JacksonMixin(UserDetails.class)
public interface UserDetailsMixin {

    @JsonIgnore
    String getPassword();
}
