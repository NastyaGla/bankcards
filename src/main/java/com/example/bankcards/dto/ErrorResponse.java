package com.example.bankcards.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ErrorResponse {
    private String error;
    private LocalDateTime timestamp = LocalDateTime.now();

    public ErrorResponse(String error){
        this.error = error;
    }
}
