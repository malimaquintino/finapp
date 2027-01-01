package quintino.finapp.report.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import quintino.finapp.TestcontainersConfiguration;
import quintino.finapp.expense.classification.service.ExpenseClassificationService;
import quintino.finapp.expense.entry.service.ExpenseService;
import quintino.finapp.expense.type.service.ExpenseTypeService;
import quintino.finapp.income.entry.service.IncomeService;
import quintino.finapp.income.type.service.IncomeTypeService;
import quintino.finapp.shared.ClockConfig;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import quintino.finapp.TestUsers;
import jakarta.persistence.EntityManager;

import static org.assertj.core.api.Assertions.assertThat;

/** Uses the sample data and the expected result of section 4 of the specification. */
@DataJpaTest
@Import({TestcontainersConfiguration.class, ClockConfig.class, ReportService.class, ExpenseService.class,
        ExpenseTypeService.class, ExpenseClassificationService.class, IncomeService.class, IncomeTypeService.class})
class AnnualReportTest {

    @Autowired
    private ReportService service;

    @Autowired
    private ExpenseService expenseService;

    @Autowired
    private ExpenseTypeService expenseTypeService;

    @Autowired
    private IncomeService incomeService;

    @Autowired
    private IncomeTypeService incomeTypeService;

    @Autowired
    private EntityManager entityManager;

    private Long userId;
    private Long water;

    @BeforeEach
    void setUp() {
        userId = TestUsers.create(entityManager, "Ana");
        // Created out of alphabetical order on purpose
        Long car = expenseTypeService.create(userId, "Parcela do carro", null).getId();
        Long groceries = expenseTypeService.create(userId, "Mercado", null).getId();
        water = expenseTypeService.create(userId, "Água", null).getId();
        Long salary = incomeTypeService.create(userId, "Salário", null).getId();

        expense(water, "100.00", "2026-01-10");
        expense(groceries, "500.50", "2026-01-05");
        expense(groceries, "300.25", "2026-01-15");
        expense(groceries, "199.25", "2026-01-31");
        expense(car, "900.00", "2026-01-20");
        expense(car, "900.00", "2026-02-20");
        expense(groceries, "450.00", "2026-12-31");
        expense(water, "80.00", "2027-01-01");
        incomeService.create(userId, salary, new BigDecimal("3000.00"), LocalDate.of(2026, 1, 5), null, null);
        incomeService.create(userId, salary, new BigDecimal("800.00"), LocalDate.of(2026, 2, 5), null, null);
    }

    @Test
    void shouldMatchSpecificationFor2026() {
        AnnualReport report = service.findAnnualReport(userId, 2026);

        assertThat(report.rows()).extracting(AnnualReportRow::typeName)
                .containsExactly("Água", "Mercado", "Parcela do carro");
        assertThat(report.rows()).extracting(AnnualReportRow::amounts).containsExactly(
                amounts("100.00", "0.00", "0.00", "100.00"),
                amounts("1000.00", "0.00", "450.00", "1450.00"),
                amounts("900.00", "900.00", "0.00", "1800.00"));
        assertThat(report.incomeTotals()).isEqualTo(amounts("3000.00", "800.00", "0.00", "3800.00"));
        assertThat(report.expenseTotals()).isEqualTo(amounts("2000.00", "900.00", "450.00", "3350.00"));
        assertThat(report.balance()).isEqualTo(amounts("1000.00", "-100.00", "-450.00", "450.00"));
    }

    @Test
    void shouldMatchSpecificationFor2027() {
        AnnualReport report = service.findAnnualReport(userId, 2027);

        assertThat(report.rows()).containsExactly(
                new AnnualReportRow(water, "Água", amounts("80.00", "0.00", "0.00", "80.00")));
        assertThat(report.balance()).isEqualTo(amounts("-80.00", "0.00", "0.00", "-80.00"));
    }

    @Test
    void shouldIncludeFutureMonthsOfRecurringExpense() {
        expenseService.create(userId, water, new BigDecimal("50.00"), LocalDate.of(2040, 11, 30), null, 3);

        assertThat(service.findAnnualReport(userId, 2040).expenseTotals().amounts().subList(9, 12))
                .containsExactly(new BigDecimal("0.00"), new BigDecimal("50.00"), new BigDecimal("50.00"));
        assertThat(service.findAnnualReport(userId, 2041).expenseTotals())
                .isEqualTo(amounts("50.00", "0.00", "0.00", "50.00"));
    }

    @Test
    void shouldListYearsWithEntries() {
        assertThat(service.findYears(userId)).contains(2027, 2026).doesNotHaveDuplicates();
    }

    private void expense(Long typeId, String amount, String entryDate) {
        expenseService.create(userId, typeId, new BigDecimal(amount), LocalDate.parse(entryDate), null, null);
    }

    /** The months from March to November are zero in every sample. */
    private static MonthlyAmounts amounts(String january, String february, String december, String total) {
        BigDecimal zero = new BigDecimal("0.00");
        return new MonthlyAmounts(List.of(new BigDecimal(january), new BigDecimal(february), zero, zero, zero, zero,
                zero, zero, zero, zero, zero, new BigDecimal(december)), new BigDecimal(total));
    }

}
