package com.tienda.domain.model;

public record User(Long id, String name, String email, String passwordHash, Role role, boolean active) {

    public User withPasswordHash(String newHash) {
        return new User(id, name, email, newHash, role, active);
    }
}
