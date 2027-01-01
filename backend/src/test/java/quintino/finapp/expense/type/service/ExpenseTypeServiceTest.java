package quintino.finapp.expense.type.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import quintino.finapp.expense.classification.entity.ExpenseClassification;
import quintino.finapp.expense.classification.service.ExpenseClassificationService;
import quintino.finapp.expense.type.entity.ExpenseType;
import quintino.finapp.expense.type.repository.ExpenseTypeRepository;
import quintino.finapp.shared.error.BusinessRuleException;
import quintino.finapp.shared.error.ConflictException;
import quintino.finapp.shared.error.ResourceNotFoundException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.eq;

@ExtendWith(MockitoExtension.class)
class ExpenseTypeServiceTest {

    private static final Long USER_ID = 3L;
    private static final Instant NOW = Instant.parse("2026-01-10T12:00:00Z");

    @Mock
    private ExpenseTypeRepository repository;

    @Mock
    private ExpenseClassificationService classificationService;

    private ExpenseTypeService service;

    @BeforeEach
    void setUp() {
        service = new ExpenseTypeService(repository, classificationService, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void shouldListInRepositoryOrderWithClassificationNamesLoadedAtOnce() {
        ExpenseType water = type("Água", 7L);
        ExpenseType cinema = type("Cinema", 8L);
        ExpenseType power = type("Luz", 7L);
        ExpenseType groceries = type("Mercado", null);
        when(repository.findAllByUserIdOrderByNameAsc(USER_ID)).thenReturn(List.of(water, cinema, power, groceries));
        when(classificationService.findAllByIds(USER_ID, Set.of(7L, 8L)))
                .thenReturn(List.of(classification(7L, "Fixo"), classification(8L, "Lazer")));

        assertThat(service.findAll(USER_ID)).containsExactly(
                new ClassifiedExpenseType(water, "Fixo"),
                new ClassifiedExpenseType(cinema, "Lazer"),
                new ClassifiedExpenseType(power, "Fixo"),
                new ClassifiedExpenseType(groceries, null));
        verify(classificationService).findAllByIds(eq(USER_ID), any());
        verifyNoMoreInteractions(classificationService);
    }

    @Test
    void shouldFindAllByIds() {
        ExpenseType water = type("Água", null);
        when(repository.findAllByUserIdAndIdIn(USER_ID, List.of(1L))).thenReturn(List.of(water));

        assertThat(service.findAllByIds(USER_ID, List.of(1L))).containsExactly(water);
    }

    @Test
    void shouldTellWhetherIdExists() {
        when(repository.existsByIdAndUserId(1L, USER_ID)).thenReturn(true);

        assertThat(service.existsById(USER_ID, 1L)).isTrue();
        assertThat(service.existsById(USER_ID, 99L)).isFalse();
    }

    @Test
    void shouldCreateWithClassificationTrimmedNameAndCurrentInstant() {
        when(classificationService.existsById(USER_ID, 1L)).thenReturn(true);
        when(repository.save(any())).then(returnsFirstArg());

        ExpenseType result = service.create(USER_ID, "  Água ", 1L);

        ArgumentCaptor<ExpenseType> saved = ArgumentCaptor.forClass(ExpenseType.class);
        verify(repository).save(saved.capture());
        assertThat(result).isSameAs(saved.getValue());
        assertThat(result.getName()).isEqualTo("Água");
        assertThat(result.getClassificationId()).isEqualTo(1L);
        assertThat(result.getCreatedAt()).isEqualTo(NOW);
        assertThat(result.getUserId()).isEqualTo(USER_ID);
    }

    @Test
    void shouldCreateWithoutClassification() {
        when(repository.save(any())).then(returnsFirstArg());

        assertThat(service.create(USER_ID, "Mercado", null).getClassificationId()).isNull();
        verifyNoInteractions(classificationService);
    }

    @Test
    void shouldRejectUnknownClassificationOnCreate() {
        when(classificationService.existsById(USER_ID, 99L)).thenReturn(false);

        assertThatThrownBy(() -> service.create(USER_ID, "Mercado", 99L)).isInstanceOf(BusinessRuleException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void shouldRejectDuplicatedNameIgnoringCaseOnCreate() {
        when(repository.existsByUserIdAndNameIgnoreCase(USER_ID, "MERCADO")).thenReturn(true);

        assertThatThrownBy(() -> service.create(USER_ID, " MERCADO ", null)).isInstanceOf(ConflictException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void shouldUpdateNameAndChangeClassification() {
        when(repository.findByIdAndUserId(1L, USER_ID)).thenReturn(Optional.of(type("Água", 1L)));
        when(classificationService.existsById(USER_ID, 2L)).thenReturn(true);
        when(repository.save(any())).then(returnsFirstArg());

        ExpenseType result = service.update(USER_ID, 1L, " Água e esgoto ", 2L);

        assertThat(result.getName()).isEqualTo("Água e esgoto");
        assertThat(result.getClassificationId()).isEqualTo(2L);
    }

    @Test
    void shouldRemoveClassificationWhenUpdatedWithoutIt() {
        when(repository.findByIdAndUserId(1L, USER_ID)).thenReturn(Optional.of(type("Água", 1L)));
        when(repository.save(any())).then(returnsFirstArg());

        assertThat(service.update(USER_ID, 1L, "Água", null).getClassificationId()).isNull();
    }

    @Test
    void shouldIgnoreItselfWhenCheckingDuplicatedNameOnUpdate() {
        when(repository.findByIdAndUserId(1L, USER_ID)).thenReturn(Optional.of(type("Mercado", null)));
        when(repository.save(any())).then(returnsFirstArg());

        assertThat(service.update(USER_ID, 1L, "mercado", null).getName()).isEqualTo("mercado");

        verify(repository).existsByUserIdAndNameIgnoreCaseAndIdNot(USER_ID, "mercado", 1L);
        verify(repository, never()).existsByUserIdAndNameIgnoreCase(eq(USER_ID), any());
    }

    @Test
    void shouldKeepTypeUnchangedWhenUpdateHasNameOfAnotherType() {
        ExpenseType type = type("Água", 1L);
        when(repository.findByIdAndUserId(1L, USER_ID)).thenReturn(Optional.of(type));
        when(repository.existsByUserIdAndNameIgnoreCaseAndIdNot(USER_ID, "LUZ", 1L)).thenReturn(true);

        assertThatThrownBy(() -> service.update(USER_ID, 1L, "LUZ", null)).isInstanceOf(ConflictException.class);
        assertThat(type.getName()).isEqualTo("Água");
        assertThat(type.getClassificationId()).isEqualTo(1L);
        verify(repository, never()).save(any());
    }

    @Test
    void shouldKeepTypeUnchangedWhenUpdateHasUnknownClassification() {
        ExpenseType type = type("Água", 1L);
        when(repository.findByIdAndUserId(1L, USER_ID)).thenReturn(Optional.of(type));
        when(classificationService.existsById(USER_ID, 99L)).thenReturn(false);

        assertThatThrownBy(() -> service.update(USER_ID, 1L, "Luz", 99L)).isInstanceOf(BusinessRuleException.class);
        assertThat(type.getName()).isEqualTo("Água");
        assertThat(type.getClassificationId()).isEqualTo(1L);
        verify(repository, never()).save(any());
    }

    @Test
    void shouldFailToUpdateWhenNotFound() {
        when(repository.findByIdAndUserId(99L, USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(USER_ID, 99L, "Água", null))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(repository, never()).save(any());
    }

    private static ExpenseClassification classification(Long id, String name) {
        ExpenseClassification classification = new ExpenseClassification(USER_ID, name, NOW);
        ReflectionTestUtils.setField(classification, "id", id);
        return classification;
    }

    private static ExpenseType type(String name, Long classificationId) {
        return new ExpenseType(USER_ID, name, classificationId, NOW);
    }

}
