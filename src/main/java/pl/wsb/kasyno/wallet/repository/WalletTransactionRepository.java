package pl.wsb.kasyno.wallet.repository;

import pl.wsb.kasyno.wallet.entity.TransactionType;
import pl.wsb.kasyno.wallet.entity.WalletTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Dostęp do historii portfela.
 */
public interface WalletTransactionRepository extends JpaRepository<WalletTransaction, Long> {

    /**
     * Historia operacji gracza, od najnowszej, stronicowana ({@link Pageable}: numer i rozmiar strony).
     * {@code countQuery} liczy wszystkie wiersze, żeby odpowiedź mogła podać {@code totalItems} i {@code totalPages}.
     */
    @Query(value = """
            select t from WalletTransaction t
            where t.wallet.player.id = :playerId
            order by t.createdAt desc, t.id desc
            """,
            countQuery = "select count(t) from WalletTransaction t where t.wallet.player.id = :playerId")
    Page<WalletTransaction> findPlayerHistory(@Param("playerId") Long playerId, Pageable pageable);

    /** Pytanie inwestora 4: łączna kwota danego rodzaju operacji (np. ile rozdaliśmy w bonusach ratunkowych). */
    @Query("select sum(t.amount) from WalletTransaction t where t.type = :type")
    Optional<BigDecimal> sumAmountByType(@Param("type") TransactionType type);

    long countByWalletIdAndType(Long walletId, TransactionType type);

    /**
     * LAB 04, P3: obrót portfeli w okresie od {@code since} (włącznie) do {@code until} (bez tej chwili), od
     * największej sumy. Dzięki temu dwa kolejne okresy nie policzą tej samej transakcji dwa razy.
     * Aliasy po {@code as} odpowiadają getterom projekcji {@link TransactionTurnover}.
     */
    @Query("""
            select t.type as transactionType, count(t) as transactionCount, sum(t.amount) as totalAmount
            from WalletTransaction t
            where t.createdAt >= :since and t.createdAt < :until
            group by t.type
            order by sum(t.amount) desc
            """)
    List<TransactionTurnover> findTurnover(@Param("since") Instant since, @Param("until") Instant until);
}
