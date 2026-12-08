package com.tienda.application.service;

import com.tienda.domain.exception.ConflictException;
import com.tienda.domain.exception.InvalidCredentialsException;
import com.tienda.domain.model.Role;
import com.tienda.domain.model.User;
import com.tienda.domain.port.PasswordHasher;
import com.tienda.domain.port.TokenProvider;
import com.tienda.domain.port.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    public record LoginResult(String token, User user) {
    }

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final TokenProvider tokenProvider;
    private final AuditService auditService;

    public AuthService(UserRepository userRepository, PasswordHasher passwordHasher,
                       TokenProvider tokenProvider, AuditService auditService) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.tokenProvider = tokenProvider;
        this.auditService = auditService;
    }

    @Transactional
    public LoginResult login(String email, String password) {
        User user = userRepository.findByEmail(email)
                .filter(found -> passwordHasher.matches(password, found.passwordHash()))
                .orElseThrow(() -> new InvalidCredentialsException("Correo o contraseña incorrectos"));

        if (!user.active()) {
            throw new InvalidCredentialsException("El usuario está inactivo");
        }

        auditService.record(user.name(), "LOGIN", "USER", user.id());
        return new LoginResult(tokenProvider.generate(user), user);
    }

    // El registro público siempre crea clientes, nunca administradores
    @Transactional
    public User register(String name, String email, String password) {
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Ya existe un usuario con ese correo");
        }
        User created = userRepository.save(
                new User(null, name, email, passwordHasher.hash(password), Role.CUSTOMER, true));
        auditService.record(created.name(), "REGISTER", "USER", created.id());
        return created;
    }
}
