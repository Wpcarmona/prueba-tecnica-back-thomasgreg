package com.tienda.application.command;

import com.tienda.domain.model.Role;

public record UserCommand(String name, String email, String password, Role role, boolean active) {
}
