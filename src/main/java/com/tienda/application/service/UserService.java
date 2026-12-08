package com.tienda.application.service;

import com.tienda.application.AuthenticatedUser;
import com.tienda.application.command.UserCommand;
import com.tienda.domain.exception.BusinessRuleException;
import com.tienda.domain.exception.ConflictException;
import com.tienda.domain.exception.NotFoundException;
import com.tienda.domain.model.User;
import com.tienda.domain.port.PasswordHasher;
import com.tienda.domain.port.UserRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private static final int MIN_PASSWORD_LENGTH = 6;

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final AuditService auditService;

    public UserService(UserRepository userRepository, PasswordHasher passwordHasher, AuditService auditService) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.auditService = auditService;
    }

    public List<User> findAll() {
        return userRepository.findAll();
    }

    @Transactional
    public User create(UserCommand command, AuthenticatedUser actor) {
        if (isBlank(command.password())) {
            throw new BusinessRuleException("La contraseña es obligatoria");
        }
        validatePasswordLength(command.password());
        if (userRepository.existsByEmail(command.email())) {
            throw new ConflictException("Ya existe un usuario con ese correo");
        }

        User created = userRepository.save(new User(null, command.name(), command.email(),
                passwordHasher.hash(command.password()), command.role(), command.active()));
        auditService.record(actor.name(), "CREATE", "USER", created.id());
        return created;
    }

    @Transactional
    public User update(Long id, UserCommand command, AuthenticatedUser actor) {
        User current = userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Usuario no encontrado"));

        boolean emailChanged = !current.email().equalsIgnoreCase(command.email());
        if (emailChanged && userRepository.existsByEmail(command.email())) {
            throw new ConflictException("Ya existe un usuario con ese correo");
        }

        // Contraseña vacía = se conserva la actual
        String hash = current.passwordHash();
        if (!isBlank(command.password())) {
            validatePasswordLength(command.password());
            hash = passwordHasher.hash(command.password());
        }

        User updated = userRepository.save(
                new User(id, command.name(), command.email(), hash, command.role(), command.active()));
        auditService.record(actor.name(), "UPDATE", "USER", id);
        return updated;
    }

    @Transactional
    public void delete(Long id, AuthenticatedUser actor) {
        if (id.equals(actor.id())) {
            throw new BusinessRuleException("No puedes eliminar tu propio usuario");
        }
        if (userRepository.findById(id).isEmpty()) {
            throw new NotFoundException("Usuario no encontrado");
        }
        userRepository.deleteById(id);
        auditService.record(actor.name(), "DELETE", "USER", id);
    }

    private void validatePasswordLength(String password) {
        if (password.length() < MIN_PASSWORD_LENGTH) {
            throw new BusinessRuleException("La contraseña debe tener al menos " + MIN_PASSWORD_LENGTH + " caracteres");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
