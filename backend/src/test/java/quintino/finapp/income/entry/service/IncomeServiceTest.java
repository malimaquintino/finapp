package quintino.finapp.income.entry.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;
import quintino.finapp.income.entry.entity.Income;
import quintino.finapp.income.entry.repository.IncomeRepository;
import quintino.finapp.income.type.entity.IncomeType;
import quintino.finapp.income.type.service.IncomeTypeService;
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
class IncomeServiceTest {

    /** Already February 1st in UTC, but still January 31st in Sao Paulo. */
    private static final Instant NOW = Instant.parse("2026-02-01T02:30:00Z");
    private static final LocalDate TODAY = LocalDate.of(2026, 1, 31);
    private static final PageRequest FIRST_PAGE = PageRequest.of(0, 20);

    @Mock
    private IncomeRepository repository;

    @Mock
    private IncomeTypeService typeService;

    private IncomeService service;

    @BeforeEach
    void setUp() {
        service = new IncomeService(repository, typeService, Clock.fixed(NOW, ZoneId.of("America/Sao_Paulo")));
    }

    @Test
    void shouldListWithTypeNamesLoadedAtOnce() {
        Income first = income(4L);
        Income second = income(5L);
        Income third = income(4L);
        when(repository.findAllByFilters(null, null, null, PageRequest.of(1, 3)))
                .thenReturn(new PageImpl<>(List.of(first, second, third), PageRequest.of(1, 3), 9));
        when(typeService.findAllByIds(Set.of(4L, 5L))).thenReturn(List.of(type(4L, "Salário"), type(5L, "Freelance")));

        Page<TypedIncome> result = service.findAll(null, null, null, 1, 3);

        assertThat(result.getContent()).containsExactly(new TypedIncome(first, "Salário"),
                new TypedIncome(second, "Freelance"), new TypedIncome(third, "Salário"));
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
        List<MonthlyIncomeTotal> totals = List.of(new MonthlyIncomeTotal(4L, 1, new BigDecimal("50.00")));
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

        List<Income> created = service.create(4L, new BigDecimal("50"), null, null, null);

        assertThat(created).singleElement().satisfies(income -> {
            assertThat(income.getIncomeTypeId()).isEqualTo(4L);
            assertThat(income.getAmount()).isEqualTo(new BigDecimal("50.00"));
            assertThat(income.getEntryDate()).isEqualTo(TODAY);
            assertThat(income.getDescription()).isNull();
            assertThat(income.getCreatedAt()).isEqualTo(NOW);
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

        assertThat(service.create(4L, BigDecimal.TEN, null, "  Mensal ", null).getFirst().getDescription())
                .isEqualTo("Mensal");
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
    void shouldCreateOneIncomePerMonthInSingleSave() {
        when(typeService.existsById(4L)).thenReturn(true);
        when(repository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));

        List<Income> created = service.create(4L, new BigDecimal("50"), LocalDate.of(2026, 1, 10), " Mensal ", 12);

        assertThat(created).hasSize(12).allSatisfy(income -> {
            assertThat(income.getIncomeTypeId()).isEqualTo(4L);
            assertThat(income.getAmount()).isEqualTo(new BigDecimal("50.00"));
            assertThat(income.getDescription()).isEqualTo("Mensal");
        });
        assertThat(created).extracting(Income::getEntryDate)
                .isEqualTo(MonthlyRecurrence.datesFrom(LocalDate.of(2026, 1, 10), 12));
        verify(repository).saveAll(any());
        verifyNoMoreInteractions(repository);
    }

    @Test
    void shouldStartRecurrenceTodayWhenDateIsMissing() {
        when(typeService.existsById(4L)).thenReturn(true);
        when(repository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(service.create(4L, BigDecimal.TEN, null, null, 3)).extracting(Income::getEntryDate)
                .containsExactly(TODAY, LocalDate.of(2026, 2, 28), LocalDate.of(2026, 3, 31));
    }

    @Test
    void shouldUpdateEveryValueOfOnlyThatIncome() {
        Income income = income(4L);
        when(repository.findById(1L)).thenReturn(Optional.of(income));
        when(typeService.existsById(5L)).thenReturn(true);
        when(repository.save(any())).then(returnsFirstArg());

        Income result = service.update(1L, 5L, new BigDecimal("55.94"), LocalDate.of(2025, 12, 31), " Real ");

        assertThat(result).isSameAs(income);
        assertThat(result.getIncomeTypeId()).isEqualTo(5L);
        assertThat(result.getAmount()).isEqualTo(new BigDecimal("55.94"));
        assertThat(result.getEntryDate()).isEqualTo(LocalDate.of(2025, 12, 31));
        assertThat(result.getDescription()).isEqualTo("Real");
        verify(repository).findById(1L);
        verify(repository).save(income);
        verifyNoMoreInteractions(repository);
    }

    @Test
    void shouldKeepIncomeUnchangedWhenUpdateHasUnknownType() {
        Income income = income(4L);
        when(repository.findById(1L)).thenReturn(Optional.of(income));
        when(typeService.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.update(1L, 99L, BigDecimal.TEN, TODAY, null))
                .isInstanceOf(BusinessRuleException.class);
        assertThat(income.getIncomeTypeId()).isEqualTo(4L);
        verify(repository, never()).save(any());
    }

    @Test
    void shouldDeleteOnlyThatIncome() {
        Income income = income(4L);
        when(repository.findById(1L)).thenReturn(Optional.of(income));

        service.delete(1L);

        verify(repository).findById(1L);
        verify(repository).delete(income);
        verifyNoMoreInteractions(repository);
    }

    @Test
    void shouldFailWhenIncomeIsNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(99L)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.update(99L, 4L, BigDecimal.TEN, TODAY, null))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.delete(99L)).isInstanceOf(ResourceNotFoundException.class);
        verify(repository, never()).save(any());
        verify(repository, never()).delete(any());
    }

    private static Income income(Long typeId) {
        return new Income(typeId, new BigDecimal("50.00"), TODAY, null, NOW);
    }

    private static IncomeType type(Long id, String name) {
        IncomeType type = new IncomeType(name, null, NOW);
        ReflectionTestUtils.setField(type, "id", id);
        return type;
    }

}
