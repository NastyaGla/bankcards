package com.example.bankcards.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class CardRequest {
    @NotBlank(message = "Card number is required")
    @Pattern(regexp = "\\d{16}", message = "Card number must contain 16 digits")
    private String cardNumber;

    @NotNull(message = "End date is required")
    @Future(message = "Card must be valid in the future")
    private LocalDate expirationDate;

    @NotNull(message = "Balance required")
    @DecimalMin(value = "0.0", message = "Balance cannot be negative.")
    private BigDecimal balance;
}
