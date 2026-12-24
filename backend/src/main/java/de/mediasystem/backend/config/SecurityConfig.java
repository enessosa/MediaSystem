package de.mediasystem.backend.config;


import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.RegisterSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.session.HttpSessionEventPublisher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@EnableWebSecurity
@EnableMethodSecurity
@Configuration
public class SecurityConfig {


    /**
     * hier kommen die Security Regeln rein.
     * @param http wird von Spring boot erstellt und der methode ohne aufruf übergeben.
     * @return gibt eine liste an Filtern zurück, die angewandt werden soll
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) {
        http.authorizeHttpRequests(auth -> {
            auth.requestMatchers("/auth/**", "/error").permitAll();
            auth.requestMatchers("/admin/**").hasRole("ADMIN");
            auth.anyRequest().authenticated();
        });
        http.csrf(customizer -> {
            customizer.csrfTokenRepository(csrfTokenRepository());
            customizer.csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler());
            customizer.ignoringRequestMatchers("/auth/**");
        });
        http.addFilterAfter(new CsrfCookieFilter(), BasicAuthenticationFilter.class);
        // -1: beliebig viele Sessions pro Nutzer. Gebraucht wird nur der Filter, der beendete Sessions abweist.
        http.sessionManagement(session -> session.sessionConcurrency(concurrency -> concurrency
                .maximumSessions(-1)
                .sessionRegistry(sessionRegistry())
                .expiredSessionStrategy(event -> event.getResponse().setStatus(HttpServletResponse.SC_FORBIDDEN))));
        http.cors(customizer -> customizer.configurationSource(corsConfigurationSource()));
        return http.build();
    }

    /**
     * Cookie-basiertes CSRF fuer die SPA: der Token liegt in einem fuer JavaScript lesbaren
     * Cookie (XSRF-TOKEN, kein HttpOnly), das Frontend liest ihn aus und schickt ihn bei
     * state-veraendernden Requests als Header (X-XSRF-TOKEN) mit.
     * @return das CSRF-Token-Repository
     */
    private CsrfTokenRepository csrfTokenRepository() {
        return CookieCsrfTokenRepository.withHttpOnlyFalse();
    }

    /**
     * Erlaubt Cross-Origin-Anfragen vom Frontend (Vite-Dev-Server, anderer Origin/Port als das Backend).
     * allowCredentials ist nötig, damit das Session-Cookie (ADR-005) bei den Anfragen mitgeschickt wird.
     * @return die CORS-Regeln für alle Endpunkte
     */
    private CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of("http://localhost:5173"));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    /**
     * diese Methode stellt den zentralen Password-Hasher als bean bereit. wird dann zu mHashen beim registrieren  und
     * login benutzt.
     * @return das hasher objekt
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }


    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    /**
     * Kennt alle Sessions pro Nutzer, damit sie sich gezielt beenden lassen (z.B. beim Löschen des Accounts).
     * @return die Registry
     */
    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    /**
     * Meldet der SessionRegistry abgelaufene Sessions, sonst würde sie immer weiter wachsen.
     * @return der Publisher
     */
    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    /**
     * Schritte beim Login: erst die Session-ID wechseln, dann die Session in der Registry eintragen. Der Login
     * läuft über einen eigenen Controller, deshalb muss dieser die Strategie selbst aufrufen.
     * @param sessionRegistry die Registry
     * @return die Strategie
     */
    @Bean
    public SessionAuthenticationStrategy sessionAuthenticationStrategy(SessionRegistry sessionRegistry) {
        return new CompositeSessionAuthenticationStrategy(List.of(
                new ChangeSessionIdAuthenticationStrategy(),
                new RegisterSessionAuthenticationStrategy(sessionRegistry)));
    }

}
