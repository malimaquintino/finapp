package quintino.finapp.income.entry.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import quintino.finapp.income.entry.entity.Income;
import quintino.finapp.income.entry.repository.IncomeRepository;
import quintino.finapp.income.type.entity.IncomeType;
import quintino.finapp.income.type.service.IncomeTypeService;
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
public class IncomeService {

    private final IncomeRepository repository;
    private final IncomeTypeService typeService;
    private final Clock clock;

    IncomeService(IncomeRepository repository, IncomeTypeService typeService, Clock clock) {
        this.repository = repository;
        this.typeService = typeService;
        this.clock = clock;
    }

    /** Most recent first. Every filter is optional, but the month only applies together with the year. */
    @Transactional(readOnly = true)
    public Page<TypedIncome> findAll(Long userId, Integer year, Integer month, Long typeId, int page, int size) {
        LocalDate from = null;
        LocalDate to = null;
        if (year != null) {
            from = YearMonth.of(year, month == null ? 1 : month).atDay(1);
            to = YearMonth.of(year, month == null ? 12 : month).atEndOfMonth();
        }
        Page<Income> incomes = repository.findAllByFilters(userId, from, to, typeId, PageRequest.of(page, size));
        Map<Long, String> typeNames = findTypeNames(userId, incomes.getContent());
        return incomes.map(income -> new TypedIncome(income, typeNames.get(income.getIncomeTypeId())));
    }

    @Transactional(readOnly = true)
    public Income findById(Long userId, Long id) {
        return repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Receita não encontrada."));
    }

    /** Summed by the database, by type and month. */
    @Transactional(readOnly = true)
    public List<MonthlyIncomeTotal> findMonthlyTotals(Long userId, int year) {
        return repository.sumByTypeAndMonth(userId, LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
    }

    /** Years that have at least one income, in no particular order. */
    @Transactional(readOnly = true)
    public List<Integer> findYears(Long userId) {
        return repository.findYears(userId);
    }

    /**
     * Without a date, uses today. With a recurrence count, creates one independent income per month, counting the
     * first. Returns every income created, in date order.
     */
    @Transactional
    public List<Income> create(Long userId, Long typeId, BigDecimal amount, LocalDate entryDate, String description,
            Integer recurrenceCount) {
        validateType(userId, typeId);
        LocalDate start = entryDate == null ? LocalDate.now(clock) : entryDate;
        List<LocalDate> dates = recurrenceCount == null
                ? List.of(start)
                : MonthlyRecurrence.datesFrom(start, recurrenceCount);
        List<Income> incomes = dates.stream()
                .map(date -> new Income(userId, typeId, withCents(amount), date, normalize(description),
                        clock.instant()))
                .toList();
        return repository.saveAll(incomes);
    }

    @Transactional
    public Income update(Long userId, Long id, Long typeId, BigDecimal amount, LocalDate entryDate,
            String description) {
        Income income = findById(userId, id);
        validateType(userId, typeId);
        income.setIncomeTypeId(typeId);
        income.setAmount(withCents(amount));
        income.setEntryDate(entryDate);
        income.setDescription(normalize(description));
        return repository.save(income);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        repository.delete(findById(userId, id));
    }

    /** Loads every name at once, to avoid one query per income. */
    private Map<Long, String> findTypeNames(Long userId, List<Income> incomes) {
        Set<Long> ids = incomes.stream()
                .map(Income::getIncomeTypeId)
                .collect(Collectors.toSet());
        return typeService.findAllByIds(userId, ids).stream()
                .collect(Collectors.toMap(IncomeType::getId, IncomeType::getName));
    }

    private void validateType(Long userId, Long typeId) {
        if (!typeService.existsById(userId, typeId)) {
            throw new BusinessRuleException("O tipo de receita informado não existe.");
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
