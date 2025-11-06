package com.bankingsystem.repository;

import com.bankingsystem.model.Card;
import com.bankingsystem.model.User;
import com.bankingsystem.model.enums.CardType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface CardRepository extends JpaRepository<Card, Long> {

    // Basic queries
    Optional<Card> findByCardNumber(String cardNumber);
    Optional<Card> findByCardReference(String cardReference);
    List<Card> findByUser(User user);
    List<Card> findByUserId(Long userId);

    // Status-based queries
    List<Card> findByIsActiveTrue();
    List<Card> findByIsActiveFalse();
    List<Card> findByIsBlockedTrue();
    List<Card> findByIsBlockedFalse();

    // Card type queries
    List<Card> findByCardType(CardType cardType);
    List<Card> findByCardTypeAndIsActive(CardType cardType, boolean isActive);

    // Expiry queries
    List<Card> findByExpiresAtBefore(LocalDateTime date);
    List<Card> findByExpiresAtBetween(LocalDateTime start, LocalDateTime end);

    @Query("SELECT c FROM Card c WHERE c.expiresAt < :now AND c.isActive = true")
    List<Card> findExpiredActiveCards(@Param("now") LocalDateTime now);

    // Search by last four digits
    @Query("SELECT c FROM Card c WHERE c.lastFourDigits = :lastFour")
    List<Card> findByLastFourDigits(@Param("lastFour") String lastFour);

    // Update operations
    @Modifying
    @Query("UPDATE Card c SET c.isActive = :active, c.activatedAt = CASE WHEN :active = true THEN :now ELSE c.activatedAt END WHERE c.id = :cardId")
    int updateActivationStatus(@Param("cardId") Long cardId, @Param("active") boolean active, @Param("now") LocalDateTime now);

    @Modifying
    @Query("UPDATE Card c SET c.isBlocked = :blocked WHERE c.id = :cardId")
    int updateBlockStatus(@Param("cardId") Long cardId, @Param("blocked") boolean blocked);

    @Modifying
    @Query("UPDATE Card c SET c.creditLimit = :limit, c.availableCredit = :limit WHERE c.id = :cardId AND c.cardType = 'CREDIT'")
    int updateCreditLimit(@Param("cardId") Long cardId, @Param("limit") BigDecimal limit);

    // Statistics
    @Query("SELECT COUNT(c) FROM Card c")
    long countAllCards();

    @Query("SELECT c.cardType, COUNT(c) FROM Card c GROUP BY c.cardType")
    List<Object[]> countCardsByType();

    @Query("SELECT COUNT(c) FROM Card c WHERE c.isActive = true")
    long countActiveCards();

    @Query("SELECT COUNT(c) FROM Card c WHERE c.isBlocked = true")
    long countBlockedCards();

    // Find cards that need renewal (expiring in next 30 days)
    @Query("SELECT c FROM Card c WHERE c.expiresAt BETWEEN :start AND :end AND c.isActive = true")
    List<Card> findCardsExpiringSoon(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    // Find user's active cards
    @Query("SELECT c FROM Card c WHERE c.user.id = :userId AND c.isActive = true AND c.isBlocked = false AND c.expiresAt > :now")
    List<Card> findUserActiveCards(@Param("userId") Long userId, @Param("now") LocalDateTime now);
}