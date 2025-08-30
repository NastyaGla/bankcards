package com.example.bankcards.controller;

import com.example.bankcards.dto.*;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.entity.User;
import com.example.bankcards.service.CardService;
import com.example.bankcards.service.TransactionService;
import com.example.bankcards.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final CardService cardService;
    private final UserService userService;
    private final TransactionService transactionService;

    @GetMapping("/cards")
    public ResponseEntity<Page<CardResponse>> getUserCards(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) CardStatus status
    ) {
        User user = userService.getByUserName(userDetails.getUsername());
        Page<CardResponse> cards = cardService.getUserCards(user, page, size, search, status);
        return ResponseEntity.ok(cards);
    }

    @GetMapping("/transactions")
    public List<TransactionResponse> getUserTransactions(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userService.getByUserName(userDetails.getUsername());
        return transactionService.getUserTransactions(user);
    }

    @PostMapping("/transfer")
    public ResponseEntity<?> transfer(@Valid @RequestBody TransferRequest request,
                                      @AuthenticationPrincipal UserDetails userDetails) {
        User user = userService.getByUserName(userDetails.getUsername());
        TransferResponse response = cardService.transferMoney(user, request);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/cards/{id}/request-block")
    public ResponseEntity<?> requestBlockCard(@PathVariable Long id,
                                              @AuthenticationPrincipal UserDetails userDetails) {
        if (id == null || id <= 0) {
            throw new IllegalStateException("Invalid ID");
        }

        User user = userService.getByUserName(userDetails.getUsername());
        cardService.requestBlockCard(id, user);
        return ResponseEntity.ok("Card blocking request sent");
    }

}
