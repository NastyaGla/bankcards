package com.example.bankcards.service;

import com.example.bankcards.dto.TransactionResponse;
import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.Transaction;
import com.example.bankcards.entity.User;
import com.example.bankcards.repository.TransactionRepository;
import com.example.bankcards.util.CardEncryptionUtil;
import com.example.bankcards.util.CardNumberUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TransactionService {
    private final TransactionRepository transactionRepository;
    private final CardEncryptionUtil encryptionUtil;

    @Transactional
    public Transaction saveTransaction(Card fromCard, Card toCard, BigDecimal amount) {
        Transaction transaction = new Transaction();
        transaction.setFromCard(fromCard);
        transaction.setToCard(toCard);
        transaction.setAmount(amount);
        transaction.setTimestamp(LocalDateTime.now());

        transactionRepository.save(transaction);
        return transaction;
    }

    public List<TransactionResponse> getUserTransactions(User user) {
        List<Transaction> transactions = transactionRepository.findByUser(user);
        return transactions.stream()
                .map(this::mapToResponse)
                .toList();
    }

    private TransactionResponse mapToResponse(Transaction transaction) {
        String fromCard = encryptionUtil.decrypt(transaction.getFromCard().getCardNumber());
        String toCard = encryptionUtil.decrypt(transaction.getToCard().getCardNumber());
        return new TransactionResponse(
                transaction.getId(),
                CardNumberUtil.maskCardNumber(fromCard),
                CardNumberUtil.maskCardNumber(toCard),
                transaction.getAmount(),
                transaction.getTimestamp()
        );
    }
}

