package com.tienda.presentation.dto;

import jakarta.validation.constraints.Min;

public record InventoryRequest(@Min(value = 0, message = "Las existencias no pueden ser negativas") int quantity) {
}
