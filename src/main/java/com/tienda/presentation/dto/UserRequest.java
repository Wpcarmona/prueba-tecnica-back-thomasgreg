package com.tienda.presentation.dto;

import com.tienda.application.command.UserCommand;
import com.tienda.domain.model.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UserRequest(
        @NotBlank(message = "El nombre es obligatorio") String name,
        @NotBlank(message = "El correo es obligatorio") @Email(message = "El correo no es válido") String email,
        String password,
        @NotNull(message = "El rol es obligatorio") Role role,
        boolean active) {

    public UserCommand toCommand() {
        return new UserCommand(name, email, password, role, active);
    }
}
