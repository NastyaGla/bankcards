package com.example.bankcards.controller;

import com.example.bankcards.dto.CardRequest;
import com.example.bankcards.dto.CardResponse;
import com.example.bankcards.dto.UserResponse;
import com.example.bankcards.entity.User;
import com.example.bankcards.exception.NotFoundException;
import com.example.bankcards.service.CardService;
import com.example.bankcards.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminControllerTest {

    @Mock
    private CardService cardService;

    @Mock
    private UserService userService;

    @InjectMocks
    private AdminController adminController;

    @Test
    void testActivateCardSuccess() {
        ResponseEntity<?> response = adminController.activateCard(1L);
        assertEquals(200, response.getStatusCodeValue());
        assertEquals("Card activated", response.getBody());
    }

    @Test
    void testBlockCardSuccess() {
        ResponseEntity<?> response = adminController.blockCard(2L);
        assertEquals(200, response.getStatusCodeValue());
        assertEquals("Card blocked", response.getBody());
    }

    @Test
    void testDeleteCardSuccess() {
        ResponseEntity<?> response = adminController.deleteCard(3L);
        assertEquals(200, response.getStatusCodeValue());
        assertEquals("Card deleted", response.getBody());
    }

    @Test
    void testCreateCardForUserSuccess() {
        User user = new User();
        when(userService.getByUserId(1L)).thenReturn(user);

        CardRequest request = new CardRequest();
        request.setCardNumber("1234567812345678");
        request.setExpirationDate(LocalDate.now().plusYears(1));
        request.setBalance(BigDecimal.valueOf(100));

        when(cardService.createCard(request, user)).thenReturn(new CardResponse());

        ResponseEntity<?> response = adminController.createCardForUser(1L, request);

        assertEquals(200, response.getStatusCodeValue());
    }

    @Test
    void testGetAllCardsEmpty() {
        when(cardService.getAllCards()).thenReturn(Collections.emptyList());
        ResponseEntity<List<CardResponse>> response = adminController.getAllCards();
        assertTrue(response.getBody().isEmpty());
    }

    @Test
    void testGetAllUsersEmpty() {
        when(userService.getAllUsers()).thenReturn(Collections.emptyList());
        ResponseEntity<List<UserResponse>> response = adminController.getAllUsers();
        assertTrue(response.getBody().isEmpty());
    }

    @Test
    void testDeleteUserSuccess() {
        ResponseEntity<?> response = adminController.deleteUser(1L);
        assertEquals(200, response.getStatusCodeValue());
        assertEquals("User deleted", response.getBody());
    }

    @Test
    void testBlockUserSuccess() {
        ResponseEntity<?> response = adminController.blockUser(2L);
        assertEquals(200, response.getStatusCodeValue());
        assertEquals("User is blocked", response.getBody());
    }

    @Test
    void testUnblockUserSuccess() {
        ResponseEntity<?> response = adminController.unblockUser(3L);
        assertEquals(200, response.getStatusCodeValue());
        assertEquals("User is unblocked", response.getBody());
    }

    @Test
    void testCreateCardForUserThrowsException() {
        when(userService.getByUserId(1L)).thenThrow(new RuntimeException("User not found"));

        CardRequest request = new CardRequest();
        request.setCardNumber("1234567812345678");
        request.setExpirationDate(LocalDate.now().plusYears(1));
        request.setBalance(BigDecimal.valueOf(100));

        Exception exception = assertThrows(RuntimeException.class,
                () -> adminController.createCardForUser(1L, request));
        assertEquals("User not found", exception.getMessage());
    }

    @Test
    void testActivateCardInvalidId() {
        Exception ex = assertThrows(IllegalStateException.class,
                () -> adminController.activateCard(0L));
        assertEquals("Invalid ID", ex.getMessage());
    }

    @Test
    void testBlockCardInvalidId() {
        Exception ex = assertThrows(IllegalStateException.class,
                () -> adminController.blockCard(-10L));
        assertEquals("Invalid ID", ex.getMessage());
    }

    @Test
    void testDeleteUserInvalidId() {
        Exception ex = assertThrows(IllegalStateException.class,
                () -> adminController.deleteUser(null));
        assertEquals("Invalid ID", ex.getMessage());
    }

    @Test
    void testDeleteCardNotFound() {
        doThrow(new NotFoundException("Card not found")).when(cardService).deleteCard(1L);

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> adminController.deleteCard(1L));
        assertEquals("Card not found", ex.getMessage());
    }

    @Test
    void testCreateCardForUserUserNotFound() {
        when(userService.getByUserId(1L)).thenThrow(new NotFoundException("User not found"));

        CardRequest request = new CardRequest();
        request.setCardNumber("1234567812345678");
        request.setExpirationDate(LocalDate.now().plusYears(1));
        request.setBalance(BigDecimal.valueOf(100));

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> adminController.createCardForUser(1L, request));
        assertEquals("User not found", ex.getMessage());
    }

    @Test
    void testBlockUserNotFound() {
        doThrow(new NotFoundException("User not found")).when(userService).blockUser(1L);

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> adminController.blockUser(1L));
        assertEquals("User not found", ex.getMessage());
    }

    @Test
    void testUnblockUserNotFound() {
        doThrow(new NotFoundException("User not found")).when(userService).unblockUser(2L);

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> adminController.unblockUser(2L));
        assertEquals("User not found", ex.getMessage());
    }

    @Test
    void testValidateIdThrows() {
        assertThrows(IllegalStateException.class, () -> adminController.activateCard(0L));
        assertThrows(IllegalStateException.class, () -> adminController.deleteUser(null));
    }
}
