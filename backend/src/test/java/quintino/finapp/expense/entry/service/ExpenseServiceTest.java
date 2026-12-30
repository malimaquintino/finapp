package quintino.finapp.expense.entry.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;
import quintino.finapp.expense.entry.entity.Expense;
import quintino.finapp.expense.entry.repository.ExpenseRepository;
import quintino.finapp.expense.type.entity.ExpenseType;
import quintino.finapp.expense.type.service.ExpenseTypeService;
import quintino.finapp.shared.MonthlyRecurrence;
import quintino.finapp.shared.error.BusinessRuleException;
import quintino.finapp.shared.error.ResourceNotFoundException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExpenseServiceTest {

    /** Already February 1st in UTC, but still January 31st in Sao Paulo. */
    private static final Instant NOW = Instant.parse("2026-02-01T02:30:00Z");
    private static final LocalDate TODAY = LocalDate.of(2026, 1, 31);
    private static final PageRequest FIRST_PAGE = PageRequest.of(0, 20);

    @Mock
    private ExpenseRepository repository;

    @Mock
    private ExpenseTypeService typeService;

    private ExpenseService service;

    @BeforeEach
    void setUp() {
        service = new ExpenseService(repository, typeService, Clock.fixed(NOW, ZoneId.of("America/Sao_Paulo")));
    }

    @Test
    void shouldListWithTypeNamesLoadedAtOnce() {
        Expense first = expense(4L);
        Expense second = expense(5L);
        Expense third = expense(4L);
        when(repository.findAllByFilters(null, null, null, PageRequest.of(1, 3)))
                .thenReturn(new PageImpl<>(List.of(first, second, third), PageRequest.of(1, 3), 9));
        when(typeService.findAllByIds(Set.of(4L, 5L))).thenReturn(List.of(type(4L, "Água"), type(5L, "Luz")));

        Page<TypedExpense> result = service.findAll(null, null, null, 1, 3);

        assertThat(result.getContent()).containsExactly(new TypedExpense(first, "Água"),
                new TypedExpense(second, "Luz"), new TypedExpense(third, "Água"));
        assertThat(result.getTotalElements()).isEqualTo(9);
        verify(typeService).findAllByIds(any());
        verifyNoMoreInteractions(typeService);
    }

    @Test
    void shouldFilterByWholeYearWhenMonthIsMissing() {
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 12, 31);
        when(repository.findAllByFilters(from, to, 4L, FIRST_PAGE)).thenReturn(Page.empty());

        service.findAll(2026, null, 4L, 0, 20);

        verify(repository).findAllByFilters(from, to, 4L, FIRST_PAGE);
    }

    @Test
    void shouldFilterUntilLastDayOfMonthInLeapYear() {
        LocalDate from = LocalDate.of(2028, 2, 1);
        LocalDate to = LocalDate.of(2028, 2, 29);
        when(repository.findAllByFilters(from, to, null, FIRST_PAGE)).thenReturn(Page.empty());

        service.findAll(2028, 2, null, 0, 20);

        verify(repository).findAllByFilters(from, to, null, FIRST_PAGE);
    }

    @Test
    void shouldSumFromFirstToLastDayOfYear() {
        List<MonthlyExpenseTotal> totals = List.of(new MonthlyExpenseTotal(4L, 1, new BigDecimal("50.00")));
        when(repository.sumByTypeAndMonth(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31))).thenReturn(totals);

        assertThat(service.findMonthlyTotals(2026)).isEqualTo(totals);
    }

    @Test
    void shouldFindYears() {
        when(repository.findYears()).thenReturn(List.of(2026, 2025));

        assertThat(service.findYears()).containsExactly(2026, 2025);
    }

    @Test
    void shouldUseTodayInSaoPauloWhenDateIsMissing() {
        when(typeService.existsById(4L)).thenReturn(true);
        when(repository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));

        List<Expense> created = service.create(4L, new BigDecimal("50"), null, null, null);

        assertThat(created).singleElement().satisfies(expense -> {
            assertThat(expense.getExpenseTypeId()).isEqualTo(4L);
            assertThat(expense.getAmount()).isEqualTo(new BigDecimal("50.00"));
            assertThat(expense.getEntryDate()).isEqualTo(TODAY);
            assertThat(expense.getDescription()).isNull();
            assertThat(expense.getCreatedAt()).isEqualTo(NOW);
        });
    }

    @Test
    void shouldAcceptPastAndFutureDates() {
        when(typeService.existsById(4L)).thenReturn(true);
        when(repository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));
        LocalDate past = LocalDate.of(2020, 5, 10);
        LocalDate future = LocalDate.of(2030, 5, 10);

        assertThat(service.create(4L, BigDecimal.TEN, past, null, null).getFirst().getEntryDate()).isEqualTo(past);
        assertThat(service.create(4L, BigDecimal.TEN, future, null, null).getFirst().getEntryDate()).isEqualTo(future);
    }

    @Test
    void shouldStripDescriptionAndStoreBlankAsNull() {
        when(typeService.existsById(4L)).thenReturn(true);
        when(repository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(service.create(4L, BigDecimal.TEN, null, "  Conta ", null).getFirst().getDescription())
                .isEqualTo("Conta");
        assertThat(service.create(4L, BigDecimal.TEN, null, "   ", null).getFirst().getDescription()).isNull();
    }

    @Test
    void shouldNeverRoundAmount() {
        when(typeService.existsById(4L)).thenReturn(true);

        assertThatThrownBy(() -> service.create(4L, new BigDecimal("10.005"), null, null, null))
                .isInstanceOf(ArithmeticException.class);
        verify(repository, never()).saveAll(any());
    }

    @Test
    void shouldRejectUnknownTypeOnCreate() {
        when(typeService.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.create(99L, BigDecimal.TEN, null, null, null))
                .isInstanceOf(BusinessRuleException.class);
        verify(repository, never()).saveAll(any());
    }

    @Test
    void shouldCreateOneExpensePerMonthInSingleSave() {
        when(typeService.existsById(4L)).thenReturn(true);
        when(repository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));

        List<Expense> created = service.create(4L, new BigDecimal("50"), LocalDate.of(2026, 1, 10), " Conta ", 12);

        assertThat(created).hasSize(12).allSatisfy(expense -> {
            assertThat(expense.getExpenseTypeId()).isEqualTo(4L);
            assertThat(expense.getAmount()).isEqualTo(new BigDecimal("50.00"));
            assertThat(expense.getDescription()).isEqualTo("Conta");
        });
        assertThat(created).extracting(Expense::getEntryDate)
                .isEqualTo(MonthlyRecurrence.datesFrom(LocalDate.of(2026, 1, 10), 12));
        verify(repository).saveAll(any());
        verifyNoMoreInteractions(repository);
    }

    @Test
    void shouldStartRecurrenceTodayWhenDateIsMissing() {
        when(typeService.existsById(4L)).thenReturn(true);
        when(repository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(service.create(4L, BigDecimal.TEN, null, null, 3)).extracting(Expense::getEntryDate)
                .containsExactly(TODAY, LocalDate.of(2026, 2, 28), LocalDate.of(2026, 3, 31));
    }

    @Test
    void shouldUpdateEveryValueOfOnlyThatExpense() {
        Expense expense = expense(4L);
        when(repository.findById(1L)).thenReturn(Optional.of(expense));
        when(typeService.existsById(5L)).thenReturn(true);
        when(repository.save(any())).then(returnsFirstArg());

        Expense result = service.update(1L, 5L, new BigDecimal("55.94"), LocalDate.of(2025, 12, 31), " Real ");

        assertThat(result).isSameAs(expense);
        assertThat(result.getExpenseTypeId()).isEqualTo(5L);
        assertThat(result.getAmount()).isEqualTo(new BigDecimal("55.94"));
        assertThat(result.getEntryDate()).isEqualTo(LocalDate.of(2025, 12, 31));
        assertThat(result.getDescription()).isEqualTo("Real");
        verify(repository).findById(1L);
        verify(repository).save(expense);
        verifyNoMoreInteractions(repository);
    }

    @Test
    void shouldKeepExpenseUnchangedWhenUpdateHasUnknownType() {
        Expense expense = expense(4L);
        when(repository.findById(1L)).thenReturn(Optional.of(expense));
        when(typeService.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.update(1L, 99L, BigDecimal.TEN, TODAY, null))
                .isInstanceOf(BusinessRuleException.class);
        assertThat(expense.getExpenseTypeId()).isEqualTo(4L);
        verify(repository, never()).save(any());
    }

    @Test
    void shouldDeleteOnlyThatExpense() {
        Expense expense = expense(4L);
        when(repository.findById(1L)).thenReturn(Optional.of(expense));

        service.delete(1L);

        verify(repository).findById(1L);
        verify(repository).delete(expense);
        verifyNoMoreInteractions(repository);
    }

    @Test
    void shouldFailWhenExpenseIsNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(99L)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.update(99L, 4L, BigDecimal.TEN, TODAY, null))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.delete(99L)).isInstanceOf(ResourceNotFoundException.class);
        verify(repository, never()).save(any());
        verify(repository, never()).delete(any());
    }

    private static Expense expense(Long typeId) {
        return new Expense(typeId, new BigDecimal("50.00"), TODAY, null, NOW);
    }

    private static ExpenseType type(Long id, String name) {
        ExpenseType type = new ExpenseType(name, null, NOW);
        ReflectionTestUtils.setField(type, "id", id);
        return type;
    }

}
