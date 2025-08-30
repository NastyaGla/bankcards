package com.example.bankcards.service;

import com.example.bankcards.dto.CardRequest;
import com.example.bankcards.dto.CardResponse;
import com.example.bankcards.dto.TransferRequest;
import com.example.bankcards.dto.TransferResponse;
import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.entity.Transaction;
import com.example.bankcards.entity.User;
import com.example.bankcards.repository.CardRepository;
import com.example.bankcards.util.CardEncryptionUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CardServiceTest {

    @Mock
    private CardRepository cardRepository;

    @Mock
    private TransactionService transactionService;

    @Mock
    private CardEncryptionUtil encryptionUtil;

    @Mock
    private CardStatusService cardStatusService;

    @InjectMocks
    private CardService cardService;

    private User testUser;
    private Card fromCard;
    private Card toCard;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setUsername("testuser");

        fromCard = new Card();
        fromCard.setId(1L);
        fromCard.setOwner(testUser);
        fromCard.setBalance(new BigDecimal("1000.00"));
        fromCard.setStatus(CardStatus.ACTIVE);
        fromCard.setExpirationDate(LocalDate.now().plusMonths(1));
        fromCard.setCardNumber("encryptedFrom");

        toCard = new Card();
        toCard.setId(2L);
        toCard.setOwner(testUser);
        toCard.setBalance(new BigDecimal("500.00"));
        toCard.setStatus(CardStatus.ACTIVE);
        toCard.setExpirationDate(LocalDate.now().plusMonths(1));
        toCard.setCardNumber("encryptedTo");
    }

    @Test
    void testTransferMoneySuccess() {
        TransferRequest request = new TransferRequest();
        request.setFromCardId(1L);
        request.setToCardId(2L);
        request.setAmount(new BigDecimal("200.00"));

        when(cardRepository.findById(1L)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findById(2L)).thenReturn(Optional.of(toCard));
        when(encryptionUtil.decrypt("encryptedFrom")).thenReturn("1111222233334444");
        when(encryptionUtil.decrypt("encryptedTo")).thenReturn("5555666677778888");

        Transaction transaction = new Transaction();
        transaction.setId(10L);
        transaction.setFromCard(fromCard);
        transaction.setToCard(toCard);
        transaction.setAmount(request.getAmount());
        transaction.setTimestamp(LocalDateTime.now());

        when(transactionService.saveTransaction(fromCard, toCard, request.getAmount()))
                .thenReturn(transaction);

        TransferResponse response = cardService.transferMoney(testUser, request);

        assertEquals(new BigDecimal("800.00"), fromCard.getBalance());
        assertEquals(new BigDecimal("700.00"), toCard.getBalance());
    }

    @Test
    void testTransferMoneyInsufficientFunds() {
        TransferRequest request = new TransferRequest();
        request.setFromCardId(1L);
        request.setToCardId(2L);
        request.setAmount(new BigDecimal("2000.00"));

        when(cardRepository.findById(1L)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findById(2L)).thenReturn(Optional.of(toCard));

        RuntimeException ex = assertThrows(RuntimeException.class, () ->
                cardService.transferMoney(testUser, request));
        assertEquals("Insufficient funds", ex.getMessage());
    }

    @Test
    void testTransferMoneyCardNotFoundFrom() {
        TransferRequest request = new TransferRequest();
        request.setFromCardId(1L);
        request.setToCardId(2L);
        request.setAmount(new BigDecimal("100"));

        when(cardRepository.findById(1L)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> cardService.transferMoney(testUser, request));
        assertEquals("Write-off card not found: 1", ex.getMessage());
    }

    @Test
    void testTransferMoneyCardNotFoundTo() {
        TransferRequest request = new TransferRequest();
        request.setFromCardId(1L);
        request.setToCardId(2L);
        request.setAmount(new BigDecimal("100"));

        when(cardRepository.findById(1L)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findById(2L)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> cardService.transferMoney(testUser, request));
        assertEquals("Credit card not found: 2", ex.getMessage());
    }

    @Test
    void testTransferMoneyExpiredCard() {
        fromCard.setExpirationDate(LocalDate.now().minusDays(1));
        TransferRequest request = new TransferRequest();
        request.setFromCardId(1L);
        request.setToCardId(2L);
        request.setAmount(new BigDecimal("100"));

        when(cardRepository.findById(1L)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findById(2L)).thenReturn(Optional.of(toCard));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> cardService.transferMoney(testUser, request));
        assertEquals("The write-off card has expired", ex.getMessage());
    }

    @Test
    void testTransferMoneyInactiveCard() {
        fromCard.setStatus(CardStatus.BLOCKED);
        TransferRequest request = new TransferRequest();
        request.setFromCardId(1L);
        request.setToCardId(2L);
        request.setAmount(new BigDecimal("100"));

        when(cardRepository.findById(1L)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findById(2L)).thenReturn(Optional.of(toCard));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> cardService.transferMoney(testUser, request));
        assertEquals("The write-off card is not available for transactions", ex.getMessage());
    }

    @Test
    void testTransferMoneyInvalidUser() {
        User otherUser = new User();
        otherUser.setUsername("other");

        TransferRequest request = new TransferRequest();
        request.setFromCardId(1L);
        request.setToCardId(2L);
        request.setAmount(new BigDecimal("100"));

        when(cardRepository.findById(1L)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findById(2L)).thenReturn(Optional.of(toCard));

        AccessDeniedException ex = assertThrows(AccessDeniedException.class,
                () -> cardService.transferMoney(otherUser, request));
        assertEquals("Transfer is possible only between your own cards", ex.getMessage());
    }

    @Test
    void testRequestBlockCardSuccess() {
        when(cardRepository.findById(1L)).thenReturn(Optional.of(fromCard));

        cardService.requestBlockCard(1L, testUser);

        assertEquals(true, fromCard.isBlockRequested());
    }

    @Test
    void testRequestBlockCardNotFound() {
        when(cardRepository.findById(1L)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> cardService.requestBlockCard(1L, testUser));
        assertEquals("Card not found: 1", ex.getMessage());
    }

    @Test
    void testRequestBlockCardExpired() {
        fromCard.setExpirationDate(LocalDate.now().minusDays(1));
        when(cardRepository.findById(1L)).thenReturn(Optional.of(fromCard));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> cardService.requestBlockCard(1L, testUser));
        assertEquals("The card cannot be blocked: its validity period has already expired", ex.getMessage());
    }



    @Test
    void testBlockCardAlreadyBlocked() {
        fromCard.setStatus(CardStatus.BLOCKED);
        when(cardRepository.findById(1L)).thenReturn(Optional.of(fromCard));

        cardService.blockCard(1L);

        assertEquals(CardStatus.BLOCKED, fromCard.getStatus());
    }

    @Test
    void testRequestBlockCardInvalidUser() {
        User anotherUser = new User();
        anotherUser.setUsername("otheruser");
        when(cardRepository.findById(1L)).thenReturn(Optional.of(fromCard));

        AccessDeniedException ex = assertThrows(AccessDeniedException.class, () ->
                cardService.requestBlockCard(1L, anotherUser));
        assertEquals("You can only block your own cards", ex.getMessage());
    }

    @Test
    void testCreateCardSuccess() {
        CardRequest request = new CardRequest();
        request.setCardNumber("1234567890123456");
        request.setBalance(new BigDecimal("100.00"));
        request.setExpirationDate(LocalDate.now().plusMonths(12));

        when(encryptionUtil.encrypt("1234567890123456")).thenReturn("encryptedCard");
        when(encryptionUtil.decrypt("encryptedCard")).thenReturn("1234567890123456");
        when(cardRepository.save(any(Card.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CardResponse response = cardService.createCard(request, testUser);

        assertEquals("**** **** **** 3456", response.getMaskedNumber());
        assertEquals(testUser.getUsername(), response.getOwner());
        assertEquals(new BigDecimal("100.00"), response.getBalance());
    }

    @Test
    void testGetAllCards() {
        when(cardRepository.findAll()).thenReturn(List.of(fromCard, toCard));
        when(encryptionUtil.decrypt(anyString())).thenReturn("1111222233334444");

        List<CardResponse> responses = cardService.getAllCards();
        assertEquals(2, responses.size());
    }

    @Test
    void testGetUserCardsWithSearch() {
        Page<Card> page = new PageImpl<>(List.of(fromCard));
        when(cardRepository.findByOwnerAndCardNumberContainingIgnoreCase(eq(testUser), eq("1234"), any(Pageable.class)))
                .thenReturn(page);
        when(encryptionUtil.decrypt(anyString())).thenReturn("1111222233334444");

        Page<CardResponse> responses = cardService.getUserCards(testUser, 0,10,"1234", null);
        assertEquals(1, responses.getTotalElements());
    }

    @Test
    void testGetUserCardsWithStatus() {
        Page<Card> page = new PageImpl<>(List.of(fromCard, toCard));
        when(cardRepository.findByOwnerAndStatus(eq(testUser), eq(CardStatus.ACTIVE), any(Pageable.class)))
                .thenReturn(page);
        when(encryptionUtil.decrypt(anyString())).thenReturn("1111222233334444");

       Page<CardResponse> responses = cardService.getUserCards(testUser, 0, 10, null,CardStatus.ACTIVE);
        assertEquals(2, responses.getTotalElements());
    }

    @Test
    void testGetUserCardsWithSearchAndStatus() {
        Page<Card> page = new PageImpl<>(List.of(fromCard, toCard));
        when(cardRepository.findByOwnerAndCardNumberContainingIgnoreCaseAndStatus(eq(testUser), eq("1234"), eq(CardStatus.ACTIVE), any(Pageable.class)))
                .thenReturn(page);
        when(encryptionUtil.decrypt(anyString())).thenReturn("1111222233334444");

        Page<CardResponse> responses = cardService.getUserCards(testUser, 0,10,"1234", CardStatus.ACTIVE);
        assertEquals(2, responses.getTotalElements());
    }

    @Test
    void testGetUserCardsWithoutFilters() {
        Page<Card> page = new PageImpl<>(List.of(fromCard, toCard));
        when(cardRepository.findByOwner(eq(testUser), any(Pageable.class))).thenReturn(page);
        when(encryptionUtil.decrypt(anyString())).thenReturn("1111222233334444");

        Page<CardResponse> responses = cardService.getUserCards(testUser, 0,10,null, null);
        assertEquals(2, responses.getTotalElements());
    }

    @Test
    void testActivateCardSuccess() {
        fromCard.setStatus(CardStatus.BLOCKED);
        when(cardRepository.findById(1L)).thenReturn(Optional.of(fromCard));

        cardService.activateCard(1L);

        assertEquals(CardStatus.ACTIVE, fromCard.getStatus());
    }

    @Test
    void testActivateCardNotFound() {
        when(cardRepository.findById(1L)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> cardService.activateCard(1L));
        assertEquals("Card not found: 1", ex.getMessage());
    }

    @Test
    void testActivateCardExpired() {
        fromCard.setExpirationDate(LocalDate.now().minusDays(1));
        when(cardRepository.findById(1L)).thenReturn(Optional.of(fromCard));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> cardService.activateCard(1L));
        assertEquals("The card cannot be activated: its validity period has expired", ex.getMessage());
    }

    @Test
    void testDeleteCardSuccess() {
        when(cardRepository.existsById(1L)).thenReturn(true);

        cardService.deleteCard(1L);
    }

    @Test
    void testDeleteCardNotFound() {
        when(cardRepository.existsById(1L)).thenReturn(false);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> cardService.deleteCard(1L));
        assertEquals("Card not found: 1", ex.getMessage());
    }
}
