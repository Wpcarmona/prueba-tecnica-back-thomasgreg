package com.tienda.application;

import com.tienda.domain.model.Role;

// Quién está haciendo la petición. Lo arma el filtro JWT a partir del token.
public record AuthenticatedUser(Long id, String name, Role role) {

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}
