package com.example.bankcards.service;

import com.example.bankcards.dto.CardRequest;
import com.example.bankcards.dto.CardResponse;
import com.example.bankcards.dto.TransferRequest;
import com.example.bankcards.dto.TransferResponse;
import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.entity.Transaction;
import com.example.bankcards.entity.User;
import com.example.bankcards.exception.InsufficientFundsException;
import com.example.bankcards.exception.NotFoundException;
import com.example.bankcards.repository.CardRepository;
import com.example.bankcards.repository.TransactionRepository;
import com.example.bankcards.util.CardEncryptionUtil;
import com.example.bankcards.util.CardNumberUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CardService {

    private final CardRepository cardRepository;
    private final TransactionService transactionService;
    private final CardEncryptionUtil encryptionUtil;
    private final CardStatusService cardStatusService;

    @Transactional
    public CardResponse createCard(CardRequest request, User owner) {
        Card card = new Card();
        card.setCardNumber(encryptionUtil.encrypt(request.getCardNumber()));
        card.setExpirationDate(request.getExpirationDate());
        card.setStatus(CardStatus.ACTIVE);
        card.setBalance(request.getBalance());
        card.setOwner(owner);

        cardRepository.save(card);

        return mapToResponse(card);
    }

    public List<CardResponse> getAllCards(){
        return cardRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public Page<CardResponse> getUserCards(User owner, int page, int size, String search, CardStatus status) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());

        Page<Card> cardPage;

        if ((search != null && !search.isEmpty()) && status != null) {
            cardPage = cardRepository.findByOwnerAndCardNumberContainingIgnoreCaseAndStatus(owner, search, status, pageable);
        } else if (search != null && !search.isEmpty()) {
            cardPage = cardRepository.findByOwnerAndCardNumberContainingIgnoreCase(owner, search, pageable);
        } else if (status != null) {
            cardPage = cardRepository.findByOwnerAndStatus(owner, status, pageable);
        } else {
            cardPage = cardRepository.findByOwner(owner, pageable);
        }

        return cardPage.map(this::mapToResponse);
    }

    @Transactional
    public TransferResponse transferMoney(User user, TransferRequest request) {
        Card fromCard = cardRepository.findById(request.getFromCardId())
                .orElseThrow(() -> new NotFoundException("Write-off card not found: " + request.getFromCardId()));
        Card toCard = cardRepository.findById(request.getToCardId())
                .orElseThrow(() -> new NotFoundException("Credit card not found: " + request.getToCardId()));

        if (fromCard.getExpirationDate().isBefore(LocalDate.now())) {
            cardStatusService.expireCard(fromCard);
            throw new IllegalStateException("The write-off card has expired");
        }
        if (toCard.getExpirationDate().isBefore(LocalDate.now())) {
            cardStatusService.expireCard(toCard);
            throw new IllegalStateException("The credit card has expired");
        }

        if (fromCard.getStatus() != CardStatus.ACTIVE) {
            throw new IllegalStateException("The write-off card is not available for transactions");
        }
        if (toCard.getStatus() != CardStatus.ACTIVE) {
            throw new IllegalStateException("The credit card is not available for transactions");
        }

        if (!fromCard.getOwner().equals(user) || !toCard.getOwner().equals(user)) {
            throw new AccessDeniedException("Transfer is possible only between your own cards");
        }

        if (fromCard.getBalance().compareTo(request.getAmount()) < 0) {
            throw new InsufficientFundsException("Insufficient funds");
        }

        fromCard.setBalance(fromCard.getBalance().subtract(request.getAmount()));
        toCard.setBalance(toCard.getBalance().add(request.getAmount()));

        Transaction transaction = transactionService.saveTransaction(fromCard, toCard, request.getAmount());

        cardRepository.save(fromCard);
        cardRepository.save(toCard);
        return new TransferResponse(
                transaction.getId(),
                CardNumberUtil.maskCardNumber(encryptionUtil.decrypt(fromCard.getCardNumber())),
                CardNumberUtil.maskCardNumber(encryptionUtil.decrypt(toCard.getCardNumber())),
                request.getAmount(),
                fromCard.getBalance(),
                transaction.getTimestamp()
        );
    }

    public void blockCard(Long cardId) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new NotFoundException("Card not found: " + cardId));
        card.setStatus(CardStatus.BLOCKED);
        card.setBlockRequested(false);
        cardRepository.save(card);
    }

    public void activateCard(Long cardId) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new NotFoundException("Card not found: " + cardId));

        if (card.getExpirationDate().isBefore(LocalDate.now())) {
            cardStatusService.expireCard(card);
            throw new IllegalStateException("The card cannot be activated: its validity period has expired");
        }
        card.setStatus(CardStatus.ACTIVE);
        cardRepository.save(card);
    }

    public void deleteCard(Long cardId) {
        if (!cardRepository.existsById(cardId)) {
            throw new NotFoundException("Card not found: " + cardId);
        }
        cardRepository.deleteById(cardId);
    }


    public void requestBlockCard(Long cardId, User user) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new NotFoundException("Card not found: " + cardId));

        if (!card.getOwner().equals(user)) {
            throw new AccessDeniedException("You can only block your own cards");
        }

        if (card.getExpirationDate().isBefore(LocalDate.now())) {
            cardStatusService.expireCard(card);
            throw new IllegalStateException("The card cannot be blocked: its validity period has already expired");
        }

        if (card.isBlockRequested() || card.getStatus() == CardStatus.BLOCKED) {
            throw new IllegalStateException("Blocking has already been requested or the card is blocked");
        }

        card.setBlockRequested(true);
        cardRepository.save(card);
    }

    private CardResponse mapToResponse(Card card) {
        String decrypted = encryptionUtil.decrypt(card.getCardNumber());
        return new CardResponse(
                card.getId(),
                CardNumberUtil.maskCardNumber(decrypted),
                card.getExpirationDate(),
                card.getStatus(),
                card.getBalance(),
                card.getOwner().getUsername()
        );
    }
}
