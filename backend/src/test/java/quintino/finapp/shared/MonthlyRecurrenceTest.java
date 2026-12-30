package quintino.finapp.shared;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class MonthlyRecurrenceTest {

    @Test
    void shouldCountStartDateAmongTwelveDates() {
        assertThat(MonthlyRecurrence.datesFrom(LocalDate.of(2026, 1, 10), 12))
                .hasSize(12)
                .startsWith(LocalDate.of(2026, 1, 10), LocalDate.of(2026, 2, 10))
                .endsWith(LocalDate.of(2026, 12, 10));
    }

    @Test
    void shouldReturnToDay31AfterShorterMonths() {
        assertThat(MonthlyRecurrence.datesFrom(LocalDate.of(2026, 1, 31), 4)).containsExactly(
                LocalDate.of(2026, 1, 31),
                LocalDate.of(2026, 2, 28),
                LocalDate.of(2026, 3, 31),
                LocalDate.of(2026, 4, 30));
    }

    @Test
    void shouldUseFebruary29InLeapYear() {
        assertThat(MonthlyRecurrence.datesFrom(LocalDate.of(2028, 1, 31), 3)).containsExactly(
                LocalDate.of(2028, 1, 31),
                LocalDate.of(2028, 2, 29),
                LocalDate.of(2028, 3, 31));
    }

    @Test
    void shouldCrossYearBoundary() {
        assertThat(MonthlyRecurrence.datesFrom(LocalDate.of(2026, 11, 30), 4)).containsExactly(
                LocalDate.of(2026, 11, 30),
                LocalDate.of(2026, 12, 30),
                LocalDate.of(2027, 1, 30),
                LocalDate.of(2027, 2, 28));
    }

    @Test
    void shouldAcceptPastStartDate() {
        assertThat(MonthlyRecurrence.datesFrom(LocalDate.of(2020, 5, 15), 2))
                .containsExactly(LocalDate.of(2020, 5, 15), LocalDate.of(2020, 6, 15));
    }

    @Test
    void shouldAcceptUpTo60Dates() {
        assertThat(MonthlyRecurrence.datesFrom(LocalDate.of(2026, 1, 10), 60))
                .hasSize(60)
                .endsWith(LocalDate.of(2030, 12, 10));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 1, 61})
    void shouldRejectCountOutOfLimits(int count) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> MonthlyRecurrence.datesFrom(LocalDate.of(2026, 1, 10), count));
    }

}
