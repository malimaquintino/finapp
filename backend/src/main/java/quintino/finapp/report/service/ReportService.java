package quintino.finapp.report.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import quintino.finapp.expense.entry.service.ExpenseService;
import quintino.finapp.expense.entry.service.MonthlyExpenseTotal;
import quintino.finapp.expense.type.entity.ExpenseType;
import quintino.finapp.expense.type.service.ExpenseTypeService;
import quintino.finapp.income.entry.service.IncomeService;
import quintino.finapp.income.entry.service.MonthlyIncomeTotal;

import java.math.BigDecimal;
import java.text.Collator;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class ReportService {

    private static final Locale BRAZIL = Locale.of("pt", "BR");

    private final ExpenseService expenseService;
    private final ExpenseTypeService expenseTypeService;
    private final IncomeService incomeService;
    private final Clock clock;

    ReportService(ExpenseService expenseService, ExpenseTypeService expenseTypeService, IncomeService incomeService,
            Clock clock) {
        this.expenseService = expenseService;
        this.expenseTypeService = expenseTypeService;
        this.incomeService = incomeService;
        this.clock = clock;
    }

    /** Without a year, uses the current one. */
    @Transactional(readOnly = true)
    public AnnualReport findAnnualReport(Long userId, Integer year) {
        int reportYear = year == null ? currentYear() : year;
        List<MonthlyExpenseTotal> expenses = expenseService.findMonthlyTotals(userId, reportYear);
        MonthlyAmounts expenseTotals = MonthlyAmounts.of(expenses.stream().collect(
                Collectors.toMap(MonthlyExpenseTotal::month, MonthlyExpenseTotal::total, BigDecimal::add)));
        MonthlyAmounts incomeTotals = MonthlyAmounts.of(incomeService.findMonthlyTotals(userId, reportYear).stream()
                .collect(Collectors.toMap(MonthlyIncomeTotal::month, MonthlyIncomeTotal::total, BigDecimal::add)));
        return new AnnualReport(reportYear, buildRows(userId, expenses), incomeTotals, expenseTotals,
                incomeTotals.minus(expenseTotals));
    }

    /** Years with expenses or incomes, plus the current one, most recent first. */
    @Transactional(readOnly = true)
    public List<Integer> findYears(Long userId) {
        return Stream.of(expenseService.findYears(userId), incomeService.findYears(userId), List.of(currentYear()))
                .flatMap(List::stream)
                .distinct()
                .sorted(Comparator.reverseOrder())
                .toList();
    }

    private List<AnnualReportRow> buildRows(Long userId, List<MonthlyExpenseTotal> expenses) {
        Map<Long, Map<Integer, BigDecimal>> amountsByType = expenses.stream()
                .collect(Collectors.groupingBy(MonthlyExpenseTotal::expenseTypeId,
                        Collectors.toMap(MonthlyExpenseTotal::month, MonthlyExpenseTotal::total)));
        // The collator puts "Água" before "Mercado"; plain String order would put it last
        return expenseTypeService.findAllByIds(userId, amountsByType.keySet()).stream()
                .sorted(Comparator.comparing(ExpenseType::getName, Collator.getInstance(BRAZIL)))
                .map(type -> new AnnualReportRow(type.getId(), type.getName(),
                        MonthlyAmounts.of(amountsByType.get(type.getId()))))
                .toList();
    }

    private int currentYear() {
        return LocalDate.now(clock).getYear();
    }

}
