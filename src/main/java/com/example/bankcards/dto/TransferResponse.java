package com.example.bankcards.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class TransferResponse {
    private Long transactionId;
    private String fromCardMasked;
    private String toCardMasked;
    private BigDecimal amount;
    private BigDecimal senderBalanceAfter;
    private LocalDateTime timestamp;
}
