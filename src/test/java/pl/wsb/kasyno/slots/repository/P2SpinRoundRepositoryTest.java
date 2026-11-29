package pl.wsb.kasyno.slots.repository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import pl.wsb.kasyno.account.domain.UserAccount;
import pl.wsb.kasyno.slots.entity.SpinStatus;
import pl.wsb.kasyno.slots.entity.WinTier;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** LAB 04, pytanie P2 na danych z {@code data.sql} i dodatkowych rundach z {@code sql/p2.sql}. */
@DataJpaTest(showSql = false)
@ActiveProfiles("test")
class P2SpinRoundRepositoryTest {

    @Autowired
    private SpinRoundRepository rounds;

    @Test
    @Sql("/sql/p2.sql")
    @DisplayName("P2 Którzy gracze osiągnęli co najmniej jedną wygraną podanego poziomu? Każdy gracz tylko raz")
    void p2PlayersByWinTier() {
        List<UserAccount> players = rounds.findPlayersByWinTier(WinTier.MEGA, SpinStatus.SETTLED);

        // Konrad ma dwie wygrane MEGA (data.sql i p2.sql), a jest raz; Dominik ma jedną (p2.sql);
        // runda MEGA Dawida jest przerwana (FAILED), więc się nie liczy
        assertThat(players).extracting(UserAccount::getDisplayName)
                .containsExactly("Dominik Pacanowski", "Konrad Paulus");
    }

    @Test
    @DisplayName("P2 Na samych danych z data.sql: wygrane SMALL mają Dawid i Dominik")
    void p2PlayersFromStarterData() {
        assertThat(rounds.findPlayersByWinTier(WinTier.SMALL, SpinStatus.SETTLED))
                .extracting(UserAccount::getDisplayName)
                .containsExactly("Dawid Majewski", "Dominik Pacanowski");
    }
}
