package com.example.bankcards.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class TransferRequest {
    @NotNull(message = "Sender card ID is required")
    private Long fromCardId;

    @NotNull(message = "Recipient card ID is required")
    private Long toCardId;

    @NotNull(message = "Transfer amount is required")
    @DecimalMin(value = "1.0", message = "Minimum transfer amount is 1.0")
    private BigDecimal amount;
}
