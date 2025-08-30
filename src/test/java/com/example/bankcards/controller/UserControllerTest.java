package com.example.bankcards.controller;

import com.example.bankcards.dto.CardResponse;
import com.example.bankcards.dto.TransactionResponse;
import com.example.bankcards.dto.TransferRequest;
import com.example.bankcards.dto.TransferResponse;
import com.example.bankcards.entity.User;
import com.example.bankcards.service.CardService;
import com.example.bankcards.service.TransactionService;
import com.example.bankcards.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UserDetails;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private CardService cardService;

    @Mock
    private UserService userService;

    @Mock
    private TransactionService transactionService;

    @InjectMocks
    private UserController userController;

    @Mock
    private UserDetails userDetails;

    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setUsername("testuser");
    }

    @Test
    void testGetUserCards() {
        when(userDetails.getUsername()).thenReturn("testuser");
        when(userService.getByUserName("testuser")).thenReturn(testUser);

        CardResponse card = new CardResponse();
        Page<CardResponse> page = new PageImpl<>(List.of(card), PageRequest.of(0, 10), 1);
        when(cardService.getUserCards(testUser, 0, 10, null, null)).thenReturn(page);

        ResponseEntity<Page<CardResponse>> response = userController.getUserCards(userDetails, 0, 10, null, null);

        assertEquals(200, response.getStatusCodeValue());
        assertEquals(1, response.getBody().getTotalElements());
        assertEquals(card, response.getBody().getContent().get(0));
    }

    @Test
    void testGetUserTransactions() {
        when(userDetails.getUsername()).thenReturn("testuser");
        when(userService.getByUserName("testuser")).thenReturn(testUser);

        TransactionResponse transaction = new TransactionResponse(1L, "********1111", "*******2222",
                new BigDecimal("100.00"), LocalDateTime.now());
        when(transactionService.getUserTransactions(testUser)).thenReturn(List.of(transaction));

        List<TransactionResponse> response = userController.getUserTransactions(userDetails);

        assertEquals(1, response.size());
        assertEquals(transaction, response.get(0));
    }

    @Test
    void testTransfer() {
        TransferRequest request = new TransferRequest();
        request.setFromCardId(1L);
        request.setToCardId(2L);
        request.setAmount(new BigDecimal("50.00"));

        TransferResponse transferResponse = new TransferResponse(
                1L, "************1111",
                "************2222",
                new BigDecimal("50.00"),
                new BigDecimal("950.00"),
                LocalDateTime.now()
        );

        when(userService.getByUserName(userDetails.getUsername())).thenReturn(testUser);

        when(cardService.transferMoney(eq(testUser), eq(request))).thenReturn(transferResponse);

        ResponseEntity<?> response = userController.transfer(request, userDetails);

        assertEquals(200, response.getStatusCodeValue());
        assertEquals(transferResponse, response.getBody());
    }

    @Test
    void testRequestBlockCard() {
        Long cardId = 1L;

        ResponseEntity<?> response = userController.requestBlockCard(cardId, userDetails);

        assertEquals(200, response.getStatusCodeValue());
        assertEquals("Card blocking request sent", response.getBody());
    }

    @Test
    void testRequestBlockCardInvalidId() {
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> userController.requestBlockCard(0L, userDetails));
        assertEquals("Invalid ID", ex.getMessage());
    }
}
