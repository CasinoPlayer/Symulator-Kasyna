package pl.wsb.kasyno.slots.repository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import pl.wsb.kasyno.slots.entity.SpinRound;
import pl.wsb.kasyno.slots.entity.SpinStatus;
import pl.wsb.kasyno.slots.entity.Volatility;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** LAB 04, pytanie P1 na danych z {@code data.sql}. */
@DataJpaTest(showSql = false)
@ActiveProfiles("test")
class P1SpinRoundRepositoryTest {

    @Autowired
    private SpinRoundRepository rounds;

    @Test
    @DisplayName("P1 Jakie rundy rozegrano na automatach o podanej zmienności? Od największej wygranej")
    void p1RoundsByVolatility() {
        List<SpinRound> found = rounds.findBySlotMachine_VolatilityAndStatusOrderByTotalWinDescIdAsc(
                Volatility.MEDIUM_HIGH, SpinStatus.SETTLED);

        // MEDIUM_HIGH ma tylko Złoty Faraon: wygrana 8740 i runda bez wygranej
        assertThat(found).extracting(r -> r.getSlotMachine().getCode())
                .containsExactly("zloty-faraon", "zloty-faraon");
        assertThat(found).extracting(SpinRound::getTotalWin)
                .usingElementComparator(BigDecimal::compareTo)
                .containsExactly(new BigDecimal("8740"), BigDecimal.ZERO);
    }

    @Test
    @DisplayName("P1 Kolejność wynika z wygranej, a nie z kolejności zapisu w bazie")
    void p1SortsByWinNotByInsertionOrder() {
        List<SpinRound> found = rounds.findBySlotMachine_VolatilityAndStatusOrderByTotalWinDescIdAsc(
                Volatility.LOW_MEDIUM, SpinStatus.SETTLED);

        // w data.sql runda Cebulowego 777 bez wygranej jest zapisana przed rundą z wygraną 100
        assertThat(found).extracting(SpinRound::getTotalWin)
                .usingElementComparator(BigDecimal::compareTo)
                .containsExactly(new BigDecimal("100"), BigDecimal.ZERO);
    }

    @Test
    @DisplayName("P1 Rundy o innym statusie nie wchodzą do wyniku")
    void p1FiltersByStatus() {
        // wszystkie rundy w data.sql są rozliczone (SETTLED)
        assertThat(rounds.findBySlotMachine_VolatilityAndStatusOrderByTotalWinDescIdAsc(
                Volatility.MEDIUM_HIGH, SpinStatus.FAILED)).isEmpty();
    }
}
