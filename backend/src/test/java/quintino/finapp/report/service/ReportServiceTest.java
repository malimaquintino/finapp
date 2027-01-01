package quintino.finapp.report.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import quintino.finapp.expense.entry.service.ExpenseService;
import quintino.finapp.expense.entry.service.MonthlyExpenseTotal;
import quintino.finapp.expense.type.entity.ExpenseType;
import quintino.finapp.expense.type.service.ExpenseTypeService;
import quintino.finapp.income.entry.service.IncomeService;
import quintino.finapp.income.entry.service.MonthlyIncomeTotal;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.eq;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    private static final Long USER_ID = 3L;
    /** Already 2027 in UTC, but still 2026 in Sao Paulo. */
    private static final Instant NOW = Instant.parse("2027-01-01T01:00:00Z");
    private static final BigDecimal ZERO = new BigDecimal("0.00");

    @Mock
    private ExpenseService expenseService;

    @Mock
    private ExpenseTypeService expenseTypeService;

    @Mock
    private IncomeService incomeService;

    private ReportService service;

    @BeforeEach
    void setUp() {
        service = new ReportService(expenseService, expenseTypeService, incomeService,
                Clock.fixed(NOW, ZoneId.of("America/Sao_Paulo")));
    }

    @Test
    void shouldFillMissingMonthsWithZeroAndSumYear() {
        when(expenseService.findMonthlyTotals(USER_ID, 2026)).thenReturn(List.of(expense(1L, 1, "100.00"),
                expense(1L, 12, "50.50")));
        when(expenseTypeService.findAllByIds(USER_ID, Set.of(1L))).thenReturn(List.of(type(1L, "Água")));

        AnnualReport report = service.findAnnualReport(USER_ID, 2026);

        assertThat(report.year()).isEqualTo(2026);
        assertThat(report.rows()).singleElement().satisfies(row -> {
            assertThat(row.typeId()).isEqualTo(1L);
            assertThat(row.typeName()).isEqualTo("Água");
            assertThat(row.amounts().amounts()).containsExactly(new BigDecimal("100.00"), ZERO, ZERO, ZERO, ZERO,
                    ZERO, ZERO, ZERO, ZERO, ZERO, ZERO, new BigDecimal("50.50"));
            assertThat(row.amounts().total()).isEqualTo(new BigDecimal("150.50"));
        });
    }

    @Test
    void shouldSumEveryTypeInTotalsAndAllowNegativeBalance() {
        when(expenseService.findMonthlyTotals(USER_ID, 2026)).thenReturn(List.of(expense(1L, 1, "100.00"),
                expense(2L, 1, "200.00"), expense(2L, 2, "900.00")));
        when(expenseTypeService.findAllByIds(eq(USER_ID), any()))
                .thenReturn(List.of(type(1L, "Água"), type(2L, "Mercado")));
        when(incomeService.findMonthlyTotals(USER_ID, 2026)).thenReturn(List.of(income(7L, 1, "1000.00"),
                income(8L, 1, "50.00"), income(7L, 2, "800.00")));

        AnnualReport report = service.findAnnualReport(USER_ID, 2026);

        assertThat(report.expenseTotals().amounts()).startsWith(new BigDecimal("300.00"), new BigDecimal("900.00"));
        assertThat(report.expenseTotals().total()).isEqualTo(new BigDecimal("1200.00"));
        assertThat(report.incomeTotals().amounts()).startsWith(new BigDecimal("1050.00"), new BigDecimal("800.00"));
        assertThat(report.incomeTotals().total()).isEqualTo(new BigDecimal("1850.00"));
        assertThat(report.balance().amounts())
                .hasSize(12)
                .startsWith(new BigDecimal("750.00"), new BigDecimal("-100.00"), ZERO);
        assertThat(report.balance().total()).isEqualTo(new BigDecimal("650.00"));
    }

    @Test
    void shouldReturnOnlyZerosForYearWithoutEntries() {
        AnnualReport report = service.findAnnualReport(USER_ID, 2020);

        assertThat(report.rows()).isEmpty();
        assertThat(List.of(report.incomeTotals(), report.expenseTotals(), report.balance())).allSatisfy(amounts -> {
            assertThat(amounts.amounts()).hasSize(12).containsOnly(ZERO);
            assertThat(amounts.total()).isEqualTo(ZERO);
        });
    }

    @Test
    void shouldHaveNoRowsWhenThereAreOnlyIncomes() {
        when(incomeService.findMonthlyTotals(USER_ID, 2026)).thenReturn(List.of(income(7L, 3, "500.00")));

        AnnualReport report = service.findAnnualReport(USER_ID, 2026);

        assertThat(report.rows()).isEmpty();
        assertThat(report.balance().amounts().get(2)).isEqualTo(new BigDecimal("500.00"));
        assertThat(report.balance().total()).isEqualTo(new BigDecimal("500.00"));
    }

    @Test
    void shouldSortTypesAlphabeticallyInPortuguese() {
        when(expenseService.findMonthlyTotals(USER_ID, 2026)).thenReturn(List.of(expense(1L, 1, "1.00"),
                expense(2L, 1, "1.00"), expense(3L, 1, "1.00"), expense(4L, 1, "1.00")));
        when(expenseTypeService.findAllByIds(eq(USER_ID), any()))
                .thenReturn(List.of(type(1L, "Mercado"), type(2L, "luz"),
                type(3L, "Zoológico"), type(4L, "Água")));

        assertThat(service.findAnnualReport(USER_ID, 2026).rows()).extracting(AnnualReportRow::typeName)
                .containsExactly("Água", "luz", "Mercado", "Zoológico");
    }

    @Test
    void shouldUseCurrentYearInSaoPauloWhenYearIsMissing() {
        assertThat(service.findAnnualReport(USER_ID, null).year()).isEqualTo(2026);

        verify(expenseService).findMonthlyTotals(USER_ID, 2026);
        verify(incomeService).findMonthlyTotals(USER_ID, 2026);
    }

    @Test
    void shouldMergeYearsWithCurrentOneMostRecentFirst() {
        when(expenseService.findYears(USER_ID)).thenReturn(List.of(2024, 2027));
        when(incomeService.findYears(USER_ID)).thenReturn(List.of(2025, 2024));

        assertThat(service.findYears(USER_ID)).containsExactly(2027, 2026, 2025, 2024);
    }

    @Test
    void shouldReturnOnlyCurrentYearWithoutEntries() {
        assertThat(service.findYears(USER_ID)).containsExactly(2026);
    }

    private static MonthlyExpenseTotal expense(Long typeId, int month, String total) {
        return new MonthlyExpenseTotal(typeId, month, new BigDecimal(total));
    }

    private static MonthlyIncomeTotal income(Long typeId, int month, String total) {
        return new MonthlyIncomeTotal(typeId, month, new BigDecimal(total));
    }

    private static ExpenseType type(Long id, String name) {
        ExpenseType type = new ExpenseType(USER_ID, name, null, NOW);
        ReflectionTestUtils.setField(type, "id", id);
        return type;
    }

}
