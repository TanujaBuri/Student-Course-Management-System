package scms.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import scms.dto.LoginRequestDTO;
import scms.entity.Role;
import scms.entity.User;
import scms.exception.UnauthorizedException;
import scms.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    private User alice;

    @BeforeEach
    void setUp() {
        alice = new User("alice@example.com", "hashedPass", Role.STUDENT);
        alice.setId(1L);
    }

    @Test
    void login_ValidCredentialsAndMixedCaseEmail_Success() {
        LoginRequestDTO request = new LoginRequestDTO();
        request.setEmail("ALICE@Example.com");
        request.setPassword("password123");

        when(userRepository.findByEmail("alice@example.com"))
                .thenReturn(Optional.of(alice));
        when(passwordEncoder.matches("password123", "hashedPass"))
                .thenReturn(true);

        User loggedIn = authService.login(request);

        assertEquals(1L, loggedIn.getId());
        assertEquals("alice@example.com", loggedIn.getEmail());
    }

    @Test
    void login_WrongPassword_ThrowsUnauthorizedException() {
        LoginRequestDTO request = new LoginRequestDTO();
        request.setEmail("alice@example.com");
        request.setPassword("wrongpass");

        when(userRepository.findByEmail("alice@example.com"))
                .thenReturn(Optional.of(alice));
        when(passwordEncoder.matches("wrongpass", "hashedPass"))
                .thenReturn(false);

        UnauthorizedException ex = assertThrows(
                UnauthorizedException.class,
                () -> authService.login(request));

        assertEquals("Invalid email or password", ex.getMessage());
    }

    @Test
    void login_UnknownEmail_ThrowsUnauthorizedException() {
        LoginRequestDTO request = new LoginRequestDTO();
        request.setEmail("nobody@example.com");
        request.setPassword("password123");

        when(userRepository.findByEmail("nobody@example.com"))
                .thenReturn(Optional.empty());

        UnauthorizedException ex = assertThrows(
                UnauthorizedException.class,
                () -> authService.login(request));

        assertEquals("Invalid email or password", ex.getMessage());
        verify(passwordEncoder, never()).matches(anyString(), anyString());
    }
}