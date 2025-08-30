package com.example.bankcards.controller;


import com.example.bankcards.dto.CardRequest;
import com.example.bankcards.dto.CardResponse;
import com.example.bankcards.dto.UserResponse;
import com.example.bankcards.entity.User;
import com.example.bankcards.service.CardService;
import com.example.bankcards.service.UserService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final CardService cardService;
    private final UserService userService;

    @PatchMapping("/cards/{id}/activate")
    public ResponseEntity<?> activateCard(@PathVariable Long id) {
        validateId(id);
        cardService.activateCard(id);
        return ResponseEntity.ok("Card activated");
    }

    @PatchMapping("/cards/{id}/block")
    public ResponseEntity<?> blockCard(@PathVariable Long id) {
        validateId(id);
        cardService.blockCard(id);
        return ResponseEntity.ok("Card blocked");
    }

    @DeleteMapping("/cards/{id}")
    public ResponseEntity<?> deleteCard(@PathVariable Long id) {
        validateId(id);
        cardService.deleteCard(id);
        return ResponseEntity.ok("Card deleted");
    }

    @PostMapping("/cards/{id}")
    public ResponseEntity<?> createCardForUser(@PathVariable Long id,
                                               @Valid @RequestBody CardRequest request) {
        validateId(id);
        User user = userService.getByUserId(id);
        return ResponseEntity.ok(cardService.createCard(request, user));
    }

    @GetMapping("/cards")
    public ResponseEntity<List<CardResponse>> getAllCards() {
        return ResponseEntity.ok(cardService.getAllCards());
    }

    @GetMapping("/users")
    public ResponseEntity<List<UserResponse>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable Long id) {
        validateId(id);
        userService.deleteUser(id);
        return ResponseEntity.ok("User deleted");
    }

    @PatchMapping("/users/{id}/block")
    public ResponseEntity<?> blockUser(@PathVariable Long id) {
        validateId(id);
        userService.blockUser(id);
        return ResponseEntity.ok("User is blocked");
    }

    @PatchMapping("/users/{id}/unblock")
    public ResponseEntity<?> unblockUser(@PathVariable Long id) {
        validateId(id);
        userService.unblockUser(id);
        return ResponseEntity.ok("User is unblocked");
    }

    private void validateId(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalStateException("Invalid ID");
        }
    }
}
