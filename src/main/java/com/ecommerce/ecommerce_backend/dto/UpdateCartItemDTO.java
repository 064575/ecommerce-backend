package com.ecommerce.ecommerce_backend.dto;

import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
public class UpdateCartItemDTO {
    @Min(value = 1, message = "Quantity must be at least 1")
    private Integer quantity;
}
