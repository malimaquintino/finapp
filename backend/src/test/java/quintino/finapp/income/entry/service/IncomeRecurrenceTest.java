package quintino.finapp.income.entry.service;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import quintino.finapp.TestcontainersConfiguration;
import quintino.finapp.income.entry.entity.Income;
import quintino.finapp.income.type.service.IncomeTypeService;
import quintino.finapp.shared.ClockConfig;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import quintino.finapp.TestUsers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/** Proves in the database that the incomes created together are independent. */
@DataJpaTest
@Import({TestcontainersConfiguration.class, ClockConfig.class, IncomeService.class, IncomeTypeService.class})
class IncomeRecurrenceTest {

    private static final BigDecimal ESTIMATE = new BigDecimal("50.00");
    private static final LocalDate JAN_31 = LocalDate.of(2026, 1, 31);
    private static final LocalDate FEB_28 = LocalDate.of(2026, 2, 28);
    private static final LocalDate MAR_31 = LocalDate.of(2026, 3, 31);

    @Autowired
    private IncomeService service;

    @Autowired
    private IncomeTypeService typeService;

    @Autowired
    private EntityManager entityManager;

    private Long userId;
    private Long salary;
    private Long secondId;

    @BeforeEach
    void setUp() {
        userId = TestUsers.create(entityManager, "Ana");
        salary = typeService.create(userId, "Salário", null).getId();
        secondId = service.create(userId, salary, ESTIMATE, JAN_31, "Estimativa", 3).get(1).getId();
    }

    @Test
    void shouldStoreCopiesThatDifferOnlyByDate() {
        assertThat(storedIncomes())
                .extracting(Income::getIncomeTypeId, Income::getAmount, Income::getEntryDate,
                        Income::getDescription)
                .containsExactly(
                        tuple(salary, ESTIMATE, JAN_31, "Estimativa"),
                        tuple(salary, ESTIMATE, FEB_28, "Estimativa"),
                        tuple(salary, ESTIMATE, MAR_31, "Estimativa"));
    }

    @Test
    void shouldNotChangeOtherCopiesWhenOneIsUpdated() {
        Long freelance = typeService.create(userId, "Freelance", null).getId();

        service.update(userId, secondId, freelance, new BigDecimal("55.94"), FEB_28, "Real");

        assertThat(storedIncomes())
                .extracting(Income::getIncomeTypeId, Income::getAmount, Income::getEntryDate,
                        Income::getDescription)
                .containsExactly(
                        tuple(salary, ESTIMATE, JAN_31, "Estimativa"),
                        tuple(freelance, new BigDecimal("55.94"), FEB_28, "Real"),
                        tuple(salary, ESTIMATE, MAR_31, "Estimativa"));
    }

    @Test
    void shouldNotDeleteOtherCopiesWhenOneIsDeleted() {
        service.delete(userId, secondId);

        assertThat(storedIncomes())
                .extracting(Income::getEntryDate, Income::getAmount)
                .containsExactly(tuple(JAN_31, ESTIMATE), tuple(MAR_31, ESTIMATE));
    }

    /** Reads from the database, not from the objects still in memory. */
    private List<Income> storedIncomes() {
        entityManager.flush();
        entityManager.clear();
        return entityManager.createQuery("select i from Income i order by i.entryDate", Income.class)
                .getResultList();
    }

}
