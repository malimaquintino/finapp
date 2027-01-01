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
import static org.mockito.ArgumentMatchers.eq;

@ExtendWith(MockitoExtension.class)
class IncomeServiceTest {

    private static final Long USER_ID = 3L;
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
        when(repository.findAllByFilters(USER_ID, null, null, null, PageRequest.of(1, 3)))
                .thenReturn(new PageImpl<>(List.of(first, second, third), PageRequest.of(1, 3), 9));
        when(typeService.findAllByIds(USER_ID, Set.of(4L, 5L)))
                .thenReturn(List.of(type(4L, "Salário"), type(5L, "Freelance")));

        Page<TypedIncome> result = service.findAll(USER_ID, null, null, null, 1, 3);

        assertThat(result.getContent()).containsExactly(new TypedIncome(first, "Salário"),
                new TypedIncome(second, "Freelance"), new TypedIncome(third, "Salário"));
        assertThat(result.getTotalElements()).isEqualTo(9);
        verify(typeService).findAllByIds(eq(USER_ID), any());
        verifyNoMoreInteractions(typeService);
    }

    @Test
    void shouldFilterByWholeYearWhenMonthIsMissing() {
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 12, 31);
        when(repository.findAllByFilters(USER_ID, from, to, 4L, FIRST_PAGE)).thenReturn(Page.empty());

        service.findAll(USER_ID, 2026, null, 4L, 0, 20);

        verify(repository).findAllByFilters(USER_ID, from, to, 4L, FIRST_PAGE);
    }

    @Test
    void shouldFilterUntilLastDayOfMonthInLeapYear() {
        LocalDate from = LocalDate.of(2028, 2, 1);
        LocalDate to = LocalDate.of(2028, 2, 29);
        when(repository.findAllByFilters(USER_ID, from, to, null, FIRST_PAGE)).thenReturn(Page.empty());

        service.findAll(USER_ID, 2028, 2, null, 0, 20);

        verify(repository).findAllByFilters(USER_ID, from, to, null, FIRST_PAGE);
    }

    @Test
    void shouldSumFromFirstToLastDayOfYear() {
        List<MonthlyIncomeTotal> totals = List.of(new MonthlyIncomeTotal(4L, 1, new BigDecimal("50.00")));
        when(repository.sumByTypeAndMonth(USER_ID, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)))
                .thenReturn(totals);

        assertThat(service.findMonthlyTotals(USER_ID, 2026)).isEqualTo(totals);
    }

    @Test
    void shouldFindYears() {
        when(repository.findYears(USER_ID)).thenReturn(List.of(2026, 2025));

        assertThat(service.findYears(USER_ID)).containsExactly(2026, 2025);
    }

    @Test
    void shouldUseTodayInSaoPauloWhenDateIsMissing() {
        when(typeService.existsById(USER_ID, 4L)).thenReturn(true);
        when(repository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));

        List<Income> created = service.create(USER_ID, 4L, new BigDecimal("50"), null, null, null);

        assertThat(created).singleElement().satisfies(income -> {
            assertThat(income.getIncomeTypeId()).isEqualTo(4L);
            assertThat(income.getAmount()).isEqualTo(new BigDecimal("50.00"));
            assertThat(income.getEntryDate()).isEqualTo(TODAY);
            assertThat(income.getDescription()).isNull();
            assertThat(income.getUserId()).isEqualTo(USER_ID);
            assertThat(income.getCreatedAt()).isEqualTo(NOW);
        });
    }

    @Test
    void shouldAcceptPastAndFutureDates() {
        when(typeService.existsById(USER_ID, 4L)).thenReturn(true);
        when(repository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));
        LocalDate past = LocalDate.of(2020, 5, 10);
        LocalDate future = LocalDate.of(2030, 5, 10);

        assertThat(service.create(USER_ID, 4L, BigDecimal.TEN, past, null, null).getFirst().getEntryDate())
                .isEqualTo(past);
        assertThat(service.create(USER_ID, 4L, BigDecimal.TEN, future, null, null).getFirst().getEntryDate())
                .isEqualTo(future);
    }

    @Test
    void shouldStripDescriptionAndStoreBlankAsNull() {
        when(typeService.existsById(USER_ID, 4L)).thenReturn(true);
        when(repository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(service.create(USER_ID, 4L, BigDecimal.TEN, null, "  Mensal ", null).getFirst().getDescription())
                .isEqualTo("Mensal");
        assertThat(service.create(USER_ID, 4L, BigDecimal.TEN, null, "   ", null).getFirst().getDescription()).isNull();
    }

    @Test
    void shouldNeverRoundAmount() {
        when(typeService.existsById(USER_ID, 4L)).thenReturn(true);

        assertThatThrownBy(() -> service.create(USER_ID, 4L, new BigDecimal("10.005"), null, null, null))
                .isInstanceOf(ArithmeticException.class);
        verify(repository, never()).saveAll(any());
    }

    @Test
    void shouldRejectUnknownTypeOnCreate() {
        when(typeService.existsById(USER_ID, 99L)).thenReturn(false);

        assertThatThrownBy(() -> service.create(USER_ID, 99L, BigDecimal.TEN, null, null, null))
                .isInstanceOf(BusinessRuleException.class);
        verify(repository, never()).saveAll(any());
    }

    @Test
    void shouldCreateOneIncomePerMonthInSingleSave() {
        when(typeService.existsById(USER_ID, 4L)).thenReturn(true);
        when(repository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));

        List<Income> created = service.create(USER_ID, 4L, new BigDecimal("50"), LocalDate.of(2026, 1, 10),
                " Mensal ", 12);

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
        when(typeService.existsById(USER_ID, 4L)).thenReturn(true);
        when(repository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(service.create(USER_ID, 4L, BigDecimal.TEN, null, null, 3)).extracting(Income::getEntryDate)
                .containsExactly(TODAY, LocalDate.of(2026, 2, 28), LocalDate.of(2026, 3, 31));
    }

    @Test
    void shouldUpdateEveryValueOfOnlyThatIncome() {
        Income income = income(4L);
        when(repository.findByIdAndUserId(1L, USER_ID)).thenReturn(Optional.of(income));
        when(typeService.existsById(USER_ID, 5L)).thenReturn(true);
        when(repository.save(any())).then(returnsFirstArg());

        Income result = service.update(USER_ID, 1L, 5L, new BigDecimal("55.94"), LocalDate.of(2025, 12, 31), " Real ");

        assertThat(result).isSameAs(income);
        assertThat(result.getIncomeTypeId()).isEqualTo(5L);
        assertThat(result.getAmount()).isEqualTo(new BigDecimal("55.94"));
        assertThat(result.getEntryDate()).isEqualTo(LocalDate.of(2025, 12, 31));
        assertThat(result.getDescription()).isEqualTo("Real");
        verify(repository).findByIdAndUserId(1L, USER_ID);
        verify(repository).save(income);
        verifyNoMoreInteractions(repository);
    }

    @Test
    void shouldKeepIncomeUnchangedWhenUpdateHasUnknownType() {
        Income income = income(4L);
        when(repository.findByIdAndUserId(1L, USER_ID)).thenReturn(Optional.of(income));
        when(typeService.existsById(USER_ID, 99L)).thenReturn(false);

        assertThatThrownBy(() -> service.update(USER_ID, 1L, 99L, BigDecimal.TEN, TODAY, null))
                .isInstanceOf(BusinessRuleException.class);
        assertThat(income.getIncomeTypeId()).isEqualTo(4L);
        verify(repository, never()).save(any());
    }

    @Test
    void shouldDeleteOnlyThatIncome() {
        Income income = income(4L);
        when(repository.findByIdAndUserId(1L, USER_ID)).thenReturn(Optional.of(income));

        service.delete(USER_ID, 1L);

        verify(repository).findByIdAndUserId(1L, USER_ID);
        verify(repository).delete(income);
        verifyNoMoreInteractions(repository);
    }

    @Test
    void shouldFailWhenIncomeIsNotFound() {
        when(repository.findByIdAndUserId(99L, USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(USER_ID, 99L)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.update(USER_ID, 99L, 4L, BigDecimal.TEN, TODAY, null))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.delete(USER_ID, 99L)).isInstanceOf(ResourceNotFoundException.class);
        verify(repository, never()).save(any());
        verify(repository, never()).delete(any());
    }

    private static Income income(Long typeId) {
        return new Income(USER_ID, typeId, new BigDecimal("50.00"), TODAY, null, NOW);
    }

    private static IncomeType type(Long id, String name) {
        IncomeType type = new IncomeType(USER_ID, name, null, NOW);
        ReflectionTestUtils.setField(type, "id", id);
        return type;
    }

}
