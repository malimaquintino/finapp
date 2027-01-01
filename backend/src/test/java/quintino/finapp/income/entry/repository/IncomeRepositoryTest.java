package quintino.finapp.income.entry.repository;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import quintino.finapp.TestcontainersConfiguration;
import quintino.finapp.income.entry.entity.Income;
import quintino.finapp.income.entry.service.MonthlyIncomeTotal;
import quintino.finapp.income.type.entity.IncomeType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import quintino.finapp.TestUsers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class IncomeRepositoryTest {

    private static final Instant NOW = Instant.parse("2026-01-10T12:00:00Z");
    private static final LocalDate JAN_1 = LocalDate.of(2026, 1, 1);
    private static final LocalDate JAN_31 = LocalDate.of(2026, 1, 31);
    private static final LocalDate DEC_31 = LocalDate.of(2026, 12, 31);

    @Autowired
    private IncomeRepository repository;

    @Autowired
    private EntityManager entityManager;

    private Long userId;
    private Long salary;
    private Long freelance;

    @BeforeEach
    void setUp() {
        // Everything below ignores the records of this other user
        userId = TestUsers.create(entityManager, "Bruno");
        Long typeOfAnotherUser = saveType("Mercado");
        save(typeOfAnotherUser, "2026-01-15", "another user");
        save(typeOfAnotherUser, "2030-01-15", "another user");
        userId = TestUsers.create(entityManager, "Ana");
        salary = saveType("Salário");
        freelance = saveType("Freelance");
        save(salary, "2025-12-31", "previous year");
        save(freelance, "2026-01-01", "first day");
        save(salary, "2026-01-31", "last day of january");
        save(freelance, "2026-02-01", "february");
        save(salary, "2026-12-31", "last day");
        save(salary, "2027-01-01", "next year");
    }

    @Test
    void shouldReturnEverythingMostRecentFirstWithoutFilters() {
        assertThat(find(null, null, null)).containsExactly("next year", "last day", "february",
                "last day of january", "first day", "previous year");
    }

    @Test
    void shouldFilterByYearIncludingItsFirstAndLastDays() {
        assertThat(find(JAN_1, DEC_31, null))
                .containsExactly("last day", "february", "last day of january", "first day");
    }

    @Test
    void shouldFilterByMonthIncludingItsFirstAndLastDays() {
        assertThat(find(JAN_1, JAN_31, null)).containsExactly("last day of january", "first day");
    }

    @Test
    void shouldFilterByType() {
        assertThat(find(null, null, freelance)).containsExactly("february", "first day");
    }

    @Test
    void shouldCombinePeriodAndType() {
        assertThat(find(JAN_1, JAN_31, salary)).containsExactly("last day of january");
    }

    @Test
    void shouldReturnNothingForUnknownType() {
        assertThat(find(null, null, -1L)).isEmpty();
    }

    @Test
    void shouldListLastCreatedFirstOnSameDate() {
        save(salary, "2026-02-01", "created later");

        assertThat(find(LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28), null))
                .containsExactly("created later", "february");
    }

    @Test
    void shouldPaginate() {
        Page<Income> page = repository.findAllByFilters(userId, null, null, null, PageRequest.of(1, 4));

        assertThat(page.getContent()).extracting(Income::getDescription).containsExactly("first day", "previous year");
        assertThat(page.getTotalElements()).isEqualTo(6);
        assertThat(page.getTotalPages()).isEqualTo(2);
    }

    @Test
    void shouldSumByTypeAndMonthOnlyWithinPeriod() {
        save(salary, "2026-01-01", "same type and month");

        assertThat(repository.sumByTypeAndMonth(userId, JAN_1, DEC_31)).containsExactlyInAnyOrder(
                new MonthlyIncomeTotal(salary, 1, new BigDecimal("20.00")),
                new MonthlyIncomeTotal(freelance, 1, new BigDecimal("10.00")),
                new MonthlyIncomeTotal(freelance, 2, new BigDecimal("10.00")),
                new MonthlyIncomeTotal(salary, 12, new BigDecimal("10.00")));
    }

    @Test
    void shouldFindEachYearOnce() {
        assertThat(repository.findYears(userId)).containsExactlyInAnyOrder(2025, 2026, 2027);
    }

    @Test
    void shouldRejectNonPositiveAmountInDatabase() {
        assertThatThrownBy(() -> repository.save(new Income(userId, salary, BigDecimal.ZERO, JAN_1, null, NOW)))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ck_income_amount_positive");
    }

    @Test
    void shouldRejectUnknownTypeInDatabase() {
        assertThatThrownBy(() -> repository.save(new Income(userId, -1L, BigDecimal.TEN, JAN_1, null, NOW)))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("fk_income_income_type");
    }

    private List<String> find(LocalDate from, LocalDate to, Long typeId) {
        return repository.findAllByFilters(userId, from, to, typeId, PageRequest.of(0, 20)).stream()
                .map(Income::getDescription)
                .toList();
    }

    private Long saveType(String name) {
        IncomeType type = new IncomeType(userId, name, null, NOW);
        entityManager.persist(type);
        return type.getId();
    }

    private void save(Long typeId, String entryDate, String description) {
        repository.save(
                new Income(userId, typeId, new BigDecimal("10.00"), LocalDate.parse(entryDate), description, NOW));
    }

}
