package com.taskmanager;

import com.taskmanager.dto.request.LoginRequest;
import com.taskmanager.dto.request.RegisterRequest;
import com.taskmanager.dto.response.AuthResponse;
import com.taskmanager.entity.RefreshToken;
import com.taskmanager.entity.User;
import com.taskmanager.exception.BadRequestException;
import com.taskmanager.exception.TokenException;
import com.taskmanager.repository.RefreshTokenRepository;
import com.taskmanager.repository.UserRepository;
import com.taskmanager.security.JwtUtil;
import com.taskmanager.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock UserRepository userRepository;
    @Mock RefreshTokenRepository refreshTokenRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtUtil jwtUtil;
    @Mock AuthenticationManager authenticationManager;
    @Mock UserDetailsService userDetailsService;
    @Mock UserDetails mockUserDetails;

    @InjectMocks AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "accessTokenExpiration", 900000L);
        ReflectionTestUtils.setField(authService, "refreshTokenExpiration", 86400000L);
    }

    // ──────────────── REGISTER ────────────────

    @Test
    void register_success() {
        RegisterRequest req = new RegisterRequest();
        req.setName("John Doe");
        req.setEmail("john@test.com");
        req.setMobile("01712345678");
        req.setPassword("secret123");

        when(userRepository.existsByEmail("john@test.com")).thenReturn(false);
        when(userRepository.existsByMobile("01712345678")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("hashed");
        when(userDetailsService.loadUserByUsername("john@test.com")).thenReturn(mockUserDetails);
        when(jwtUtil.generateAccessToken(mockUserDetails)).thenReturn("access-token");
        when(userRepository.save(any())).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });

        AuthResponse res = authService.register(req);

        assertThat(res.getAccessToken()).isEqualTo("access-token");
        assertThat(res.getUser().getEmail()).isEqualTo("john@test.com");
        verify(userRepository).save(any(User.class));
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void register_duplicateEmail_throwsBadRequest() {
        RegisterRequest req = new RegisterRequest();
        req.setEmail("dup@test.com");
        req.setMobile("017000");
        when(userRepository.existsByEmail("dup@test.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Email is already registered");
    }

    // ──────────────── LOGIN ────────────────

    @Test
    void login_success() {
        User user = User.builder().id(1L).email("john@test.com")
                .name("John").role(User.Role.USER).active(true).build();

        LoginRequest req = new LoginRequest();
        req.setEmail("john@test.com");
        req.setPassword("secret123");

        when(userRepository.findByEmail("john@test.com")).thenReturn(Optional.of(user));
        when(userDetailsService.loadUserByUsername("john@test.com")).thenReturn(mockUserDetails);
        when(jwtUtil.generateAccessToken(mockUserDetails)).thenReturn("new-access-token");

        AuthResponse res = authService.login(req);

        assertThat(res.getAccessToken()).isEqualTo("new-access-token");
        verify(refreshTokenRepository).revokeAllByUser(user);
    }

    // ──────────────── REFRESH TOKEN ────────────────

    @Test
    void refreshToken_success() {
        User user = User.builder().id(1L).email("john@test.com")
                .name("John").role(User.Role.USER).active(true).build();

        RefreshToken storedToken = RefreshToken.builder()
                .token("valid-refresh-token")
                .user(user)
                .expiresAt(LocalDateTime.now().plusDays(1))
                .revoked(false)
                .build();

        when(refreshTokenRepository.findByToken("valid-refresh-token")).thenReturn(Optional.of(storedToken));
        when(userDetailsService.loadUserByUsername("john@test.com")).thenReturn(mockUserDetails);
        when(jwtUtil.generateAccessToken(mockUserDetails)).thenReturn("refreshed-access");

        AuthResponse res = authService.refreshToken("valid-refresh-token");

        assertThat(res.getAccessToken()).isEqualTo("refreshed-access");
        assertThat(res.getRefreshToken()).isEqualTo("valid-refresh-token");
    }

    @Test
    void refreshToken_expired_throwsTokenException() {
        RefreshToken expiredToken = RefreshToken.builder()
                .token("expired-token")
                .user(User.builder().email("x@x.com").build())
                .expiresAt(LocalDateTime.now().minusDays(1))
                .revoked(false)
                .build();

        when(refreshTokenRepository.findByToken("expired-token")).thenReturn(Optional.of(expiredToken));

        assertThatThrownBy(() -> authService.refreshToken("expired-token"))
                .isInstanceOf(TokenException.class)
                .hasMessageContaining("expired");
    }

    @Test
    void refreshToken_revoked_throwsTokenException() {
        RefreshToken revokedToken = RefreshToken.builder()
                .token("revoked-token")
                .user(User.builder().email("x@x.com").build())
                .expiresAt(LocalDateTime.now().plusDays(1))
                .revoked(true)
                .build();

        when(refreshTokenRepository.findByToken("revoked-token")).thenReturn(Optional.of(revokedToken));

        assertThatThrownBy(() -> authService.refreshToken("revoked-token"))
                .isInstanceOf(TokenException.class)
                .hasMessageContaining("revoked");
    }
}