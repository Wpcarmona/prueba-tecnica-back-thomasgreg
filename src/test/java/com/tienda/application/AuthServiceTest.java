package com.tienda.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tienda.application.service.AuditService;
import com.tienda.application.service.AuthService;
import com.tienda.domain.exception.ConflictException;
import com.tienda.domain.exception.InvalidCredentialsException;
import com.tienda.domain.model.Role;
import com.tienda.domain.model.User;
import com.tienda.domain.port.PasswordHasher;
import com.tienda.domain.port.TokenProvider;
import com.tienda.domain.port.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordHasher passwordHasher;
    @Mock
    private TokenProvider tokenProvider;
    @Mock
    private AuditService auditService;

    private AuthService service;

    private final User ana = new User(1L, "Ana", "ana@test.com", "hash", Role.CUSTOMER, true);

    @BeforeEach
    void setUp() {
        service = new AuthService(userRepository, passwordHasher, tokenProvider, auditService);
        when(passwordHasher.matches("secreto", "hash")).thenReturn(true);
        when(tokenProvider.generate(any())).thenReturn("token-123");
    }

    @Test
    @DisplayName("Login correcto devuelve token y usuario")
    void loginOk() {
        when(userRepository.findByEmail("ana@test.com")).thenReturn(Optional.of(ana));

        AuthService.LoginResult result = service.login("ana@test.com", "secreto");

        assertThat(result.token()).isEqualTo("token-123");
        assertThat(result.user()).isEqualTo(ana);
        verify(auditService).record("Ana", "LOGIN", "USER", 1L);
    }

    @Test
    @DisplayName("Contraseña incorrecta se rechaza")
    void wrongPassword() {
        when(userRepository.findByEmail("ana@test.com")).thenReturn(Optional.of(ana));

        assertThatThrownBy(() -> service.login("ana@test.com", "otra"))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    @DisplayName("Correo inexistente da el mismo error que contraseña incorrecta")
    void unknownEmail() {
        when(userRepository.findByEmail("nadie@test.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login("nadie@test.com", "secreto"))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Correo o contraseña incorrectos");
    }

    @Test
    @DisplayName("Un usuario inactivo no puede entrar")
    void inactiveUser() {
        User inactive = new User(1L, "Ana", "ana@test.com", "hash", Role.CUSTOMER, false);
        when(userRepository.findByEmail("ana@test.com")).thenReturn(Optional.of(inactive));

        assertThatThrownBy(() -> service.login("ana@test.com", "secreto"))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessageContaining("inactivo");
        verify(tokenProvider, never()).generate(any());
    }

    @Test
    @DisplayName("El registro crea un cliente activo con la contraseña cifrada")
    void registerCreatesCustomer() {
        when(userRepository.existsByEmail("nuevo@test.com")).thenReturn(false);
        when(passwordHasher.hash("secreto")).thenReturn("hash-nuevo");
        when(userRepository.save(any(User.class))).thenAnswer(call -> {
            User u = call.getArgument(0);
            return new User(5L, u.name(), u.email(), u.passwordHash(), u.role(), u.active());
        });

        service.register("Nuevo", "nuevo@test.com", "secreto");

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().role()).isEqualTo(Role.CUSTOMER);
        assertThat(saved.getValue().active()).isTrue();
        assertThat(saved.getValue().passwordHash()).isEqualTo("hash-nuevo");
    }

    @Test
    @DisplayName("No se puede registrar un correo repetido")
    void registerDuplicatedEmail() {
        when(userRepository.existsByEmail("ana@test.com")).thenReturn(true);

        assertThatThrownBy(() -> service.register("Ana", "ana@test.com", "secreto"))
                .isInstanceOf(ConflictException.class);
        verify(userRepository, never()).save(any());
    }
}
