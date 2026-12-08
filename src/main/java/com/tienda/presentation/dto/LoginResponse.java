package com.tienda.presentation.dto;

public record LoginResponse(String token, UserResponse user) {
}
