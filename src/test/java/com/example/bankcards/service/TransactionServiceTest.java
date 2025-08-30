package com.example.bankcards.service;


import com.example.bankcards.dto.TransactionResponse;
import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.Transaction;
import com.example.bankcards.entity.User;
import com.example.bankcards.repository.TransactionRepository;
import com.example.bankcards.util.CardEncryptionUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private CardEncryptionUtil encryptionUtil;

    @InjectMocks
    private TransactionService transactionService;

    private User testUser;
    private Card fromCard;
    private Card toCard;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setUsername("testuser");

        fromCard = new Card();
        fromCard.setId(1L);
        fromCard.setCardNumber("encryptedFrom");
        fromCard.setOwner(testUser);

        toCard = new Card();
        toCard.setId(2L);
        toCard.setCardNumber("encryptedTo");
        toCard.setOwner(testUser);
    }

    @Test
    void testSaveTransactionSuccess() {
        BigDecimal amount = new BigDecimal("100.00");

        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> {
            Transaction t = invocation.getArgument(0);
            t.setId(10L);
            return t;
        });

        Transaction transaction = transactionService.saveTransaction(fromCard, toCard, amount);

        assertEquals(10L, transaction.getId());
        assertEquals(fromCard, transaction.getFromCard());
        assertEquals(toCard, transaction.getToCard());
        assertEquals(amount, transaction.getAmount());
        assertNotNull(transaction.getTimestamp());
    }

    @Test
    void testGetUserTransactionsEmpty() {
        when(transactionRepository.findByUser(testUser)).thenReturn(List.of());

        List<TransactionResponse> responses = transactionService.getUserTransactions(testUser);

        assertTrue(responses.isEmpty());
    }

    @Test
    void testGetUserTransactionsWithData() {
        Transaction transaction = new Transaction();
        transaction.setId(1L);
        transaction.setFromCard(fromCard);
        transaction.setToCard(toCard);
        transaction.setAmount(new BigDecimal("50.00"));
        transaction.setTimestamp(LocalDateTime.now());

        when(transactionRepository.findByUser(testUser)).thenReturn(List.of(transaction));
        when(encryptionUtil.decrypt("encryptedFrom")).thenReturn("1111222233334444");
        when(encryptionUtil.decrypt("encryptedTo")).thenReturn("5555666677778888");

        List<TransactionResponse> responses = transactionService.getUserTransactions(testUser);

        assertEquals(1, responses.size());
        TransactionResponse response = responses.get(0);
        assertEquals(1L, response.getId());
        assertEquals("**** **** **** 4444", response.getFromCardMasked());
        assertEquals("**** **** **** 8888", response.getToCardMasked());
        assertEquals(new BigDecimal("50.00"), response.getAmount());
        assertNotNull(response.getTimestamp());
    }

    @Test
    void testGetUserTransactionsDecryptThrows() {
        Transaction transaction = new Transaction();
        transaction.setId(1L);
        transaction.setFromCard(fromCard);
        transaction.setToCard(toCard);
        transaction.setAmount(new BigDecimal("50.00"));
        transaction.setTimestamp(LocalDateTime.now());

        when(transactionRepository.findByUser(testUser)).thenReturn(List.of(transaction));
        when(encryptionUtil.decrypt(anyString())).thenThrow(new RuntimeException("Decryption failed"));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> transactionService.getUserTransactions(testUser));
        assertEquals("Decryption failed", ex.getMessage());
    }
}
