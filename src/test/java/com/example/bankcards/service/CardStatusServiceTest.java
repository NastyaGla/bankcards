package com.example.bankcards.service;

import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.repository.CardRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ExtendWith(MockitoExtension.class)
class CardStatusServiceTest {

    @Mock
    private CardRepository cardRepository;

    @InjectMocks
    private CardStatusService cardStatusService;

    private Card testCard;

    @BeforeEach
    void setUp() {
        testCard = new Card();
        testCard.setId(1L);
        testCard.setStatus(CardStatus.ACTIVE);
    }

    @Test
    void testExpireCard() {
        cardStatusService.expireCard(testCard);

        assertEquals(CardStatus.EXPIRED, testCard.getStatus());
    }
}
