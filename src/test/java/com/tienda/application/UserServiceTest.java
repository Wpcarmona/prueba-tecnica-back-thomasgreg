package com.tienda.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tienda.application.command.UserCommand;
import com.tienda.application.service.AuditService;
import com.tienda.application.service.UserService;
import com.tienda.domain.exception.BusinessRuleException;
import com.tienda.domain.exception.ConflictException;
import com.tienda.domain.exception.NotFoundException;
import com.tienda.domain.model.Role;
import com.tienda.domain.model.User;
import com.tienda.domain.port.PasswordHasher;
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
class UserServiceTest {

    private static final AuthenticatedUser ADMIN = new AuthenticatedUser(1L, "Admin", Role.ADMIN);

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordHasher passwordHasher;
    @Mock
    private AuditService auditService;

    private UserService service;

    private final User existing = new User(2L, "Luis", "luis@test.com", "hash-viejo", Role.CUSTOMER, true);

    @BeforeEach
    void setUp() {
        service = new UserService(userRepository, passwordHasher, auditService);
        when(passwordHasher.hash("nueva123")).thenReturn("hash-nuevo");
        when(userRepository.findById(2L)).thenReturn(Optional.of(existing));
        when(userRepository.save(any(User.class))).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    @DisplayName("Crear usuario cifra la contraseña y registra auditoría")
    void create() {
        UserCommand command = new UserCommand("Marta", "marta@test.com", "nueva123", Role.ADMIN, true);

        User created = service.create(command, ADMIN);

        assertThat(created.passwordHash()).isEqualTo("hash-nuevo");
        assertThat(created.role()).isEqualTo(Role.ADMIN);
        verify(auditService).record("Admin", "CREATE", "USER", null);
    }

    @Test
    @DisplayName("Crear usuario exige contraseña")
    void createWithoutPassword() {
        UserCommand command = new UserCommand("Marta", "marta@test.com", "  ", Role.CUSTOMER, true);

        assertThatThrownBy(() -> service.create(command, ADMIN)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    @DisplayName("La contraseña debe tener al menos 6 caracteres")
    void shortPassword() {
        UserCommand command = new UserCommand("Marta", "marta@test.com", "123", Role.CUSTOMER, true);

        assertThatThrownBy(() -> service.create(command, ADMIN)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    @DisplayName("No se puede crear un usuario con un correo repetido")
    void createDuplicatedEmail() {
        when(userRepository.existsByEmail("luis@test.com")).thenReturn(true);
        UserCommand command = new UserCommand("Otro", "luis@test.com", "nueva123", Role.CUSTOMER, true);

        assertThatThrownBy(() -> service.create(command, ADMIN)).isInstanceOf(ConflictException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Al editar con contraseña vacía se conserva la anterior")
    void updateKeepsPassword() {
        UserCommand command = new UserCommand("Luis Pérez", "luis@test.com", "", Role.CUSTOMER, true);

        User updated = service.update(2L, command, ADMIN);

        assertThat(updated.name()).isEqualTo("Luis Pérez");
        assertThat(updated.passwordHash()).isEqualTo("hash-viejo");
        verify(passwordHasher, never()).hash(any());
    }

    @Test
    @DisplayName("Al editar con contraseña nueva se vuelve a cifrar")
    void updateChangesPassword() {
        UserCommand command = new UserCommand("Luis", "luis@test.com", "nueva123", Role.CUSTOMER, true);

        User updated = service.update(2L, command, ADMIN);

        assertThat(updated.passwordHash()).isEqualTo("hash-nuevo");
    }

    @Test
    @DisplayName("Cambiar el correo a uno que ya existe se rechaza")
    void updateToTakenEmail() {
        when(userRepository.existsByEmail("ocupado@test.com")).thenReturn(true);
        UserCommand command = new UserCommand("Luis", "ocupado@test.com", "", Role.CUSTOMER, true);

        assertThatThrownBy(() -> service.update(2L, command, ADMIN)).isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("Editar con el mismo correo no cuenta como duplicado")
    void updateSameEmail() {
        UserCommand command = new UserCommand("Luis", "LUIS@test.com", "", Role.CUSTOMER, false);

        User updated = service.update(2L, command, ADMIN);

        assertThat(updated.active()).isFalse();
        verify(userRepository, never()).existsByEmail(any());
    }

    @Test
    @DisplayName("Editar un usuario que no existe da NotFound")
    void updateUnknown() {
        UserCommand command = new UserCommand("X", "x@test.com", "", Role.CUSTOMER, true);

        assertThatThrownBy(() -> service.update(99L, command, ADMIN)).isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("El administrador no puede eliminarse a sí mismo")
    void cannotDeleteSelf() {
        assertThatThrownBy(() -> service.delete(1L, ADMIN)).isInstanceOf(BusinessRuleException.class);
        verify(userRepository, never()).deleteById(any());
    }

    @Test
    @DisplayName("Eliminar otro usuario lo borra y deja auditoría")
    void delete() {
        service.delete(2L, ADMIN);

        verify(userRepository).deleteById(2L);
        ArgumentCaptor<Long> entityId = ArgumentCaptor.forClass(Long.class);
        verify(auditService).record(org.mockito.ArgumentMatchers.eq("Admin"),
                org.mockito.ArgumentMatchers.eq("DELETE"), org.mockito.ArgumentMatchers.eq("USER"), entityId.capture());
        assertThat(entityId.getValue()).isEqualTo(2L);
    }

    @Test
    @DisplayName("Eliminar un usuario que no existe da NotFound")
    void deleteUnknown() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(99L, ADMIN)).isInstanceOf(NotFoundException.class);
    }
}
