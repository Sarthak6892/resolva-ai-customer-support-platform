package com.resolva.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.resolva.auth.dto.request.LoginRequest;
import com.resolva.auth.dto.request.RegisterRequest;
import com.resolva.auth.dto.response.AuthResponse;
import com.resolva.auth.entity.Role;
import com.resolva.auth.entity.User;
import com.resolva.auth.exception.ConflictException;
import com.resolva.auth.exception.InvalidCredentialsException;
import com.resolva.auth.mapper.UserMapper;
import com.resolva.auth.repository.UserRepository;
import com.resolva.auth.security.JwtTokenProvider;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    private PasswordEncoder passwordEncoder;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        authService = new AuthService(userRepository, passwordEncoder, jwtTokenProvider, new UserMapper());
    }

    @Test
    void registerAssignsCustomerRoleAndHashesPassword() {
        RegisterRequest request = new RegisterRequest("Jane Doe", "Jane@Resolva.io", "StrongPass@123");
        when(userRepository.existsByEmailIgnoreCase("jane@resolva.io")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(UUID.randomUUID());
            u.setCreatedAt(Instant.now());
            u.setUpdatedAt(Instant.now());
            return u;
        });
        when(jwtTokenProvider.generateToken(any(User.class))).thenReturn("mock-jwt-token");
        when(jwtTokenProvider.getExpirationSeconds()).thenReturn(3600L);

        AuthResponse response = authService.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();

        assertThat(saved.getEmail()).isEqualTo("jane@resolva.io");
        assertThat(saved.getRole()).isEqualTo(Role.CUSTOMER);
        assertThat(passwordEncoder.matches("StrongPass@123", saved.getPassword())).isTrue();
        assertThat(saved.getPassword()).isNotEqualTo("StrongPass@123");
        assertThat(response.accessToken()).isEqualTo("mock-jwt-token");
        assertThat(response.user().role()).isEqualTo(Role.CUSTOMER);
    }

    @Test
    void registerRejectsDuplicateEmail() {
        RegisterRequest request = new RegisterRequest("Jane Doe", "existing@resolva.io", "StrongPass@123");
        when(userRepository.existsByEmailIgnoreCase("existing@resolva.io")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void loginReturnsJwtForValidCredentials() {
        User user = User.builder()
                .id(UUID.randomUUID())
                .name("Jordan")
                .email("customer@resolva.io")
                .password(passwordEncoder.encode("Customer@123"))
                .role(Role.CUSTOMER)
                .enabled(true)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        when(userRepository.findByEmailIgnoreCase("customer@resolva.io")).thenReturn(Optional.of(user));
        when(jwtTokenProvider.generateToken(user)).thenReturn("valid-jwt");
        when(jwtTokenProvider.getExpirationSeconds()).thenReturn(3600L);

        AuthResponse response = authService.login(new LoginRequest("customer@resolva.io", "Customer@123"));

        assertThat(response.accessToken()).isEqualTo("valid-jwt");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.user().email()).isEqualTo("customer@resolva.io");
    }

    @Test
    void loginRejectsWrongPassword() {
        User user = User.builder()
                .id(UUID.randomUUID())
                .name("Jordan")
                .email("customer@resolva.io")
                .password(passwordEncoder.encode("Customer@123"))
                .role(Role.CUSTOMER)
                .enabled(true)
                .build();
        when(userRepository.findByEmailIgnoreCase("customer@resolva.io")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(new LoginRequest("customer@resolva.io", "WrongPass")))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void loginRejectsDisabledAccount() {
        User user = User.builder()
                .id(UUID.randomUUID())
                .name("Jordan")
                .email("customer@resolva.io")
                .password(passwordEncoder.encode("Customer@123"))
                .role(Role.CUSTOMER)
                .enabled(false)
                .build();
        when(userRepository.findByEmailIgnoreCase("customer@resolva.io")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(new LoginRequest("customer@resolva.io", "Customer@123")))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessageContaining("disabled");
    }
}
