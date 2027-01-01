package quintino.finapp.expense.entry.service;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import quintino.finapp.TestcontainersConfiguration;
import quintino.finapp.expense.classification.service.ExpenseClassificationService;
import quintino.finapp.expense.entry.entity.Expense;
import quintino.finapp.expense.type.service.ExpenseTypeService;
import quintino.finapp.shared.ClockConfig;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import quintino.finapp.TestUsers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/** Proves in the database that the expenses created together are independent. */
@DataJpaTest
@Import({TestcontainersConfiguration.class, ClockConfig.class, ExpenseService.class, ExpenseTypeService.class,
        ExpenseClassificationService.class})
class ExpenseRecurrenceTest {

    private static final BigDecimal ESTIMATE = new BigDecimal("50.00");
    private static final LocalDate JAN_31 = LocalDate.of(2026, 1, 31);
    private static final LocalDate FEB_28 = LocalDate.of(2026, 2, 28);
    private static final LocalDate MAR_31 = LocalDate.of(2026, 3, 31);

    @Autowired
    private ExpenseService service;

    @Autowired
    private ExpenseTypeService typeService;

    @Autowired
    private EntityManager entityManager;

    private Long userId;
    private Long water;
    private Long secondId;

    @BeforeEach
    void setUp() {
        userId = TestUsers.create(entityManager, "Ana");
        water = typeService.create(userId, "Água", null).getId();
        secondId = service.create(userId, water, ESTIMATE, JAN_31, "Estimativa", 3).get(1).getId();
    }

    @Test
    void shouldStoreCopiesThatDifferOnlyByDate() {
        assertThat(storedExpenses())
                .extracting(Expense::getExpenseTypeId, Expense::getAmount, Expense::getEntryDate,
                        Expense::getDescription)
                .containsExactly(
                        tuple(water, ESTIMATE, JAN_31, "Estimativa"),
                        tuple(water, ESTIMATE, FEB_28, "Estimativa"),
                        tuple(water, ESTIMATE, MAR_31, "Estimativa"));
    }

    @Test
    void shouldNotChangeOtherCopiesWhenOneIsUpdated() {
        Long power = typeService.create(userId, "Luz", null).getId();

        service.update(userId, secondId, power, new BigDecimal("55.94"), FEB_28, "Real");

        assertThat(storedExpenses())
                .extracting(Expense::getExpenseTypeId, Expense::getAmount, Expense::getEntryDate,
                        Expense::getDescription)
                .containsExactly(
                        tuple(water, ESTIMATE, JAN_31, "Estimativa"),
                        tuple(power, new BigDecimal("55.94"), FEB_28, "Real"),
                        tuple(water, ESTIMATE, MAR_31, "Estimativa"));
    }

    @Test
    void shouldNotDeleteOtherCopiesWhenOneIsDeleted() {
        service.delete(userId, secondId);

        assertThat(storedExpenses())
                .extracting(Expense::getEntryDate, Expense::getAmount)
                .containsExactly(tuple(JAN_31, ESTIMATE), tuple(MAR_31, ESTIMATE));
    }

    /** Reads from the database, not from the objects still in memory. */
    private List<Expense> storedExpenses() {
        entityManager.flush();
        entityManager.clear();
        return entityManager.createQuery("select e from Expense e order by e.entryDate", Expense.class)
                .getResultList();
    }

}
