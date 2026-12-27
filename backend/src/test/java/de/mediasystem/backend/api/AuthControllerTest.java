package de.mediasystem.backend.api;

import de.mediasystem.backend.api.action.Login;
import de.mediasystem.backend.api.action.Registration;
import de.mediasystem.backend.model.User;
import de.mediasystem.backend.service.AuthService;

import java.time.Instant;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @Mock
    private SecurityContextRepository securityContextRepository;

    @Mock
    private SessionAuthenticationStrategy sessionStrategy;

    @InjectMocks
    private AuthController authController;

    @Test
    void registerValidRequestReturnsCreatedAndCallsService() {
        User user = new User(1L, "newuser", false, Instant.now());
        when(authService.register(any(Registration.class))).thenReturn(user);

        Registration registration = new Registration("newuser", "rawPassword", null);

        ResponseEntity<?> response = authController.register(registration);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isEqualTo(user);
        verify(authService).register(registration);
    }

    @Test
    void loginValidCredentialsReturnsOkAndPersistsSecurityContext() {
        Authentication authentication = mock(Authentication.class);
        when(authService.login(any(Login.class))).thenReturn(authentication);

        Login login = new Login("testuser", "rawPassword");
        HttpServletRequest httpRequest = mock(HttpServletRequest.class);
        HttpServletResponse httpResponse = mock(HttpServletResponse.class);

        ResponseEntity<?> response = authController.login(login, httpRequest, httpResponse);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(authentication);
        verify(sessionStrategy).onAuthentication(authentication, httpRequest, httpResponse);
        verify(securityContextRepository)
                .saveContext(any(SecurityContext.class), eq(httpRequest), eq(httpResponse));
    }
}