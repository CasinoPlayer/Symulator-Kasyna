package pl.wsb.kasyno.wallet.repository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import pl.wsb.kasyno.wallet.entity.TransactionType;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** LAB 04, pytanie P3 na danych z {@code data.sql} i transakcjach o stałych datach z {@code sql/p3.sql}. */
@DataJpaTest(showSql = false)
@ActiveProfiles("test")
class P3WalletTransactionRepositoryTest {

    @Autowired
    private WalletTransactionRepository transactions;

    @Test
    @DisplayName("P3 Jak wygląda obrót portfeli w podanym okresie? Typ, liczba transakcji, suma kwot, od największej sumy")
    void p3TurnoverFromStarterData() {
        // data.sql zapisuje czas względem startu (do 60 minut wstecz), więc okres ±1 dzień obejmuje wszystko
        Instant now = Instant.now();
        List<TransactionTurnover> turnover =
                transactions.findTurnover(now.minus(Duration.ofDays(1)), now.plus(Duration.ofDays(1)));

        // bonusy 3 × 10000; wygrane 8740 + 11870 + 100 + 440; zakłady −(100 + 200 + 100 + 50 + 400 + 200)
        assertThat(turnover).hasSize(3);
        assertRow(turnover.get(0), TransactionType.WELCOME_BONUS, 3, "30000");
        assertRow(turnover.get(1), TransactionType.WIN, 4, "21150");
        assertRow(turnover.get(2), TransactionType.BET, 6, "-1050");
    }

    @Test
    @Sql("/sql/p3.sql")
    @DisplayName("P3 Początek okresu wchodzi do zestawienia, a koniec już nie")
    void p3PeriodBoundaries() {
        List<TransactionTurnover> january = transactions.findTurnover(
                Instant.parse("2020-01-01T00:00:00Z"), Instant.parse("2020-02-01T00:00:00Z"));

        // pominięte: bonus z 31.12.2019 23:59:59 i wygrana dokładnie z 1.02.2020 00:00
        assertThat(january).hasSize(3);
        assertRow(january.get(0), TransactionType.RESCUE_BONUS, 1, "10000");
        assertRow(january.get(1), TransactionType.WIN, 1, "500");
        assertRow(january.get(2), TransactionType.BET, 2, "-500");
    }

    private static void assertRow(TransactionTurnover row, TransactionType type, long count, String amount) {
        assertThat(row.getTransactionType()).isEqualTo(type);
        assertThat(row.getTransactionCount()).isEqualTo(count);
        assertThat(row.getTotalAmount()).isEqualByComparingTo(new BigDecimal(amount));
    }
}
