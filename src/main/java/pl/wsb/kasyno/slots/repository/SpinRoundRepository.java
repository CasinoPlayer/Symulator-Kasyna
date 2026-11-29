package pl.wsb.kasyno.slots.repository;

import pl.wsb.kasyno.account.domain.UserAccount;
import pl.wsb.kasyno.slots.entity.RoundSummary;
import pl.wsb.kasyno.slots.entity.SpinRound;
import pl.wsb.kasyno.slots.entity.SpinStatus;
import pl.wsb.kasyno.slots.entity.Volatility;
import pl.wsb.kasyno.slots.entity.WinTier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.wsb.kasyno.slots.api.GamePopularity;
import pl.wsb.kasyno.slots.api.GameRtp;
import pl.wsb.kasyno.slots.api.HourlyActivity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Dostęp do rund gry oraz zapytania raportowe („pytania inwestora” 1, 2 i 5).
 *
 * <p>Zapytania raportowe zwracają rekordy ({@code select new pl.wsb...Rekord(...)}), a nie encje: baza liczy
 * sumy i średnie ({@code GROUP BY}), a do Javy trafia kilka wierszy zamiast tysięcy rund. Liczymy tylko rundy
 * rozliczone ({@code SETTLED}).
 */
public interface SpinRoundRepository extends JpaRepository<SpinRound, Long> {

    /**
     * LAB 04, P1: rundy o podanym statusie na automatach o podanej zmienności, od największej wygranej.
     * Zapytanie pochodne przez relację: {@code SlotMachine_Volatility} = pole relacji {@code slotMachine},
     * a w automacie pole {@code volatility}. Przy równych wygranych o kolejności decyduje {@code id}.
     */
    List<SpinRound> findBySlotMachine_VolatilityAndStatusOrderByTotalWinDescIdAsc(Volatility volatility,
                                                                                  SpinStatus status);

    /**
     * LAB 04, P2: gracze, którzy mają co najmniej jedną rundę o podanym poziomie wygranej i statusie.
     * {@code distinct}: gracz z kilkoma takimi rundami pojawia się raz.
     *
     * <p>Metoda jest tutaj, a nie w {@code UserAccountRepository}, bo moduł {@code account} nie może zależeć
     * od {@code slots} (typ {@link WinTier}); pilnuje tego {@code ArchitectureTest}.
     */
    @Query("""
            select distinct p
            from SpinRound r join r.player p
            where r.tier = :tier and r.status = :status
            order by p.displayName asc, p.id asc
            """)
    List<UserAccount> findPlayersByWinTier(@Param("tier") WinTier tier, @Param("status") SpinStatus status);

    /**
     * Runda gracza o danym kluczu idempotencji (powtórzone żądanie spinu). {@code join fetch} pobiera od razu
     * automat, bo porównujemy kod gry.
     */
    @Query("""
            select r from SpinRound r join fetch r.slotMachine
            where r.player.id = :playerId and r.idempotencyKey = :key
            """)
    Optional<SpinRound> findByPlayerAndIdempotencyKey(@Param("playerId") Long playerId, @Param("key") String key);

    /**
     * Historia gracza (od najnowszej), stronicowana. Projekcja {@link RoundSummary} zamiast encji: bez kolumny
     * {@code result_json} (uzasadnienie w Javadoc rekordu), z nazwą gry w tym samym zapytaniu.
     */
    @Query(value = """
            select new pl.wsb.kasyno.slots.entity.RoundSummary(r.id, p.displayName, m.code, m.name, r.bet,
                   r.totalWin, r.multiplier, r.tier, r.status, r.createdAt, r.settledAt)
            from SpinRound r join r.player p join r.slotMachine m
            where p.id = :playerId
            order by r.createdAt desc, r.id desc
            """,
            countQuery = "select count(r) from SpinRound r where r.player.id = :playerId")
    Page<RoundSummary> findPlayerHistory(@Param("playerId") Long playerId, Pageable pageable);

    /**
     * Pytanie inwestora 1: które automaty są najpopularniejsze od {@code since} (np. ostatnie 7 dni)?
     * {@code left join ... on} z warunkami w {@code on}: automat bez rund też pojawi się w wyniku (z zerem).
     */
    @Query("""
            select new pl.wsb.kasyno.slots.api.GamePopularity(m.code, m.name, count(r.id), sum(r.bet))
            from SlotMachine m
            left join SpinRound r on r.slotMachine = m and r.status = :status and r.createdAt >= :since
            where m.active = true
            group by m.id, m.code, m.name
            order by count(r.id) desc, m.id asc
            """)
    List<GamePopularity> findPopularity(@Param("since") Instant since, @Param("status") SpinStatus status);

    /** Pytanie inwestora 2: jaki jest rzeczywisty RTP każdego automatu w porównaniu z docelowym? */
    @Query("""
            select new pl.wsb.kasyno.slots.api.GameRtp(m.code, m.name, m.targetRtp, count(r.id), sum(r.bet), sum(r.totalWin))
            from SlotMachine m
            left join SpinRound r on r.slotMachine = m and r.status = :status
            group by m.id, m.code, m.name, m.targetRtp
            order by m.id asc
            """)
    List<GameRtp> findRtp(@Param("status") SpinStatus status);

    /**
     * Pytanie inwestora 5: o jakich godzinach gra się najwięcej i jaki jest średni zakład?
     * {@code extract(hour from ...)} wyciąga godzinę z daty (UTC), a {@code group by} grupuje po niej.
     */
    @Query("""
            select new pl.wsb.kasyno.slots.api.HourlyActivity(extract(hour from r.createdAt), count(r.id), avg(r.bet))
            from SpinRound r
            where r.status = :status
            group by extract(hour from r.createdAt)
            order by extract(hour from r.createdAt) asc
            """)
    List<HourlyActivity> findHourlyActivity(@Param("status") SpinStatus status);

    /**
     * Feed dużych wygranych: ostatnie rundy z wygraną ≥ {@code minMultiplier} × zakład. Gracz i automat dołączone
     * w tym samym zapytaniu (jedno zapytanie zamiast 1 + 2·N, problem N+1), a wynik to lekka projekcja
     * {@link RoundSummary} bez kolumny {@code result_json}: lobby odpytuje feed co chwilę.
     * Porównujemy {@code totalWin >= bet × próg} (dokładnie), a nie zaokrąglony {@code multiplier}.
     */
    @Query("""
            select new pl.wsb.kasyno.slots.entity.RoundSummary(r.id, p.displayName, m.code, m.name, r.bet,
                   r.totalWin, r.multiplier, r.tier, r.status, r.createdAt, r.settledAt)
            from SpinRound r join r.player p join r.slotMachine m
            where r.status = :status and r.totalWin >= r.bet * :minMultiplier
            order by r.createdAt desc, r.id desc
            """)
    List<RoundSummary> findBigWins(@Param("status") SpinStatus status, @Param("minMultiplier") BigDecimal minMultiplier,
                                   Pageable pageable);

    /**
     * Zadanie cykliczne (LAB 06): zapomina klucze idempotencji rund rozpoczętych przed {@code before}.
     *
     * <p>Zapytanie modyfikujące ({@code @Modifying}): jedno {@code UPDATE} w bazie zamiast wczytywania tysięcy encji.
     * Rundy zostają nietknięte (historia, saldo, statystyki), znika tylko klucz z nagłówka {@code Idempotency-Key}.
     * {@code clearAutomatically}: po zapytaniu kontekst utrwalania jest czyszczony, żeby nie trzymał encji ze starą
     * wartością klucza (zapytanie omija Hibernate i zmienia wiersze bezpośrednio w bazie).
     *
     * @return liczba rund, którym usunięto klucz
     */
    @Modifying(clearAutomatically = true)
    @Query("""
            update SpinRound r set r.idempotencyKey = null
            where r.idempotencyKey is not null and r.createdAt < :before
            """)
    int clearIdempotencyKeysCreatedBefore(@Param("before") Instant before);
}
