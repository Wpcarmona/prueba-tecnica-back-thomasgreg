package com.tienda.presentation.dto;

import com.tienda.domain.model.Role;
import com.tienda.domain.model.User;

// Igual que User pero sin el hash de la contraseña
public record UserResponse(Long id, String name, String email, Role role, boolean active) {

    public static UserResponse from(User user) {
        return new UserResponse(user.id(), user.name(), user.email(), user.role(), user.active());
    }
}
