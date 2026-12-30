package quintino.finapp.expense.entry.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import quintino.finapp.expense.entry.entity.Expense;
import quintino.finapp.expense.entry.repository.ExpenseRepository;
import quintino.finapp.expense.type.entity.ExpenseType;
import quintino.finapp.expense.type.service.ExpenseTypeService;
import quintino.finapp.shared.MonthlyRecurrence;
import quintino.finapp.shared.error.BusinessRuleException;
import quintino.finapp.shared.error.ResourceNotFoundException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ExpenseService {

    private final ExpenseRepository repository;
    private final ExpenseTypeService typeService;
    private final Clock clock;

    ExpenseService(ExpenseRepository repository, ExpenseTypeService typeService, Clock clock) {
        this.repository = repository;
        this.typeService = typeService;
        this.clock = clock;
    }

    /** Most recent first. Every filter is optional, but the month only applies together with the year. */
    @Transactional(readOnly = true)
    public Page<TypedExpense> findAll(Integer year, Integer month, Long typeId, int page, int size) {
        LocalDate from = null;
        LocalDate to = null;
        if (year != null) {
            from = YearMonth.of(year, month == null ? 1 : month).atDay(1);
            to = YearMonth.of(year, month == null ? 12 : month).atEndOfMonth();
        }
        Page<Expense> expenses = repository.findAllByFilters(from, to, typeId, PageRequest.of(page, size));
        Map<Long, String> typeNames = findTypeNames(expenses.getContent());
        return expenses.map(expense -> new TypedExpense(expense, typeNames.get(expense.getExpenseTypeId())));
    }

    @Transactional(readOnly = true)
    public Expense findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Gasto não encontrado."));
    }

    /** Summed by the database, by type and month. */
    @Transactional(readOnly = true)
    public List<MonthlyExpenseTotal> findMonthlyTotals(int year) {
        return repository.sumByTypeAndMonth(LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
    }

    /** Years that have at least one expense, in no particular order. */
    @Transactional(readOnly = true)
    public List<Integer> findYears() {
        return repository.findYears();
    }

    /**
     * Without a date, uses today. With a recurrence count, creates one independent expense per month, counting the
     * first. Returns every expense created, in date order.
     */
    @Transactional
    public List<Expense> create(Long typeId, BigDecimal amount, LocalDate entryDate, String description,
            Integer recurrenceCount) {
        validateType(typeId);
        LocalDate start = entryDate == null ? LocalDate.now(clock) : entryDate;
        List<LocalDate> dates = recurrenceCount == null
                ? List.of(start)
                : MonthlyRecurrence.datesFrom(start, recurrenceCount);
        List<Expense> expenses = dates.stream()
                .map(date -> new Expense(typeId, withCents(amount), date, normalize(description), clock.instant()))
                .toList();
        return repository.saveAll(expenses);
    }

    @Transactional
    public Expense update(Long id, Long typeId, BigDecimal amount, LocalDate entryDate, String description) {
        Expense expense = findById(id);
        validateType(typeId);
        expense.setExpenseTypeId(typeId);
        expense.setAmount(withCents(amount));
        expense.setEntryDate(entryDate);
        expense.setDescription(normalize(description));
        return repository.save(expense);
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(findById(id));
    }

    /** Loads every name at once, to avoid one query per expense. */
    private Map<Long, String> findTypeNames(List<Expense> expenses) {
        Set<Long> ids = expenses.stream()
                .map(Expense::getExpenseTypeId)
                .collect(Collectors.toSet());
        return typeService.findAllByIds(ids).stream()
                .collect(Collectors.toMap(ExpenseType::getId, ExpenseType::getName));
    }

    private void validateType(Long typeId) {
        if (!typeService.existsById(typeId)) {
            throw new BusinessRuleException("O tipo de gasto informado não existe.");
        }
    }

    /** Always two decimal places. Never rounds: more places than that is an error. */
    private static BigDecimal withCents(BigDecimal amount) {
        return amount.setScale(2);
    }

    private static String normalize(String description) {
        return description == null || description.isBlank() ? null : description.strip();
    }

}
