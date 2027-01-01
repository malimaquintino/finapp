package quintino.finapp.expense.classification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.eq;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import quintino.finapp.expense.classification.entity.ExpenseClassification;
import quintino.finapp.expense.classification.repository.ExpenseClassificationRepository;
import quintino.finapp.expense.classification.service.ExpenseClassificationService;
import quintino.finapp.expense.classification.entity.ExpenseClassification;
import quintino.finapp.expense.classification.repository.ExpenseClassificationRepository;
import quintino.finapp.shared.error.ConflictException;
import quintino.finapp.shared.error.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class ExpenseClassificationServiceTest {

    private static final Long USER_ID = 3L;
    private static final Instant NOW = Instant.parse("2026-01-10T12:00:00Z");

    @Mock
    private ExpenseClassificationRepository repository;

    private ExpenseClassificationService service;

    @BeforeEach
    void setUp() {
        service = new ExpenseClassificationService(repository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void shouldListInRepositoryOrder() {
        when(repository.findAllByUserIdOrderByNameAsc(USER_ID))
                .thenReturn(List.of(classification("Fixo"), classification("Lazer")));

        assertThat(service.findAll(USER_ID)).extracting(ExpenseClassification::getName)
                .containsExactly("Fixo", "Lazer");
    }

    @Test
    void shouldFindAllByIds() {
        when(repository.findAllByUserIdAndIdIn(USER_ID, List.of(1L, 2L)))
                .thenReturn(List.of(classification("Fixo"), classification("Lazer")));

        assertThat(service.findAllByIds(USER_ID, List.of(1L, 2L)))
                .extracting(ExpenseClassification::getName)
                .containsExactly("Fixo", "Lazer");
    }

    @Test
    void shouldTellWhetherIdExists() {
        when(repository.existsByIdAndUserId(1L, USER_ID)).thenReturn(true);

        assertThat(service.existsById(USER_ID, 1L)).isTrue();
        assertThat(service.existsById(USER_ID, 99L)).isFalse();
    }

    @Test
    void shouldCreateWithTrimmedNameAndCurrentInstant() {
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        ExpenseClassification result = service.create(USER_ID, "  Fixo ");

        ArgumentCaptor<ExpenseClassification> saved = ArgumentCaptor.forClass(ExpenseClassification.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getName()).isEqualTo("Fixo");
        assertThat(saved.getValue().getCreatedAt()).isEqualTo(NOW);
        assertThat(saved.getValue().getUserId()).isEqualTo(USER_ID);
        assertThat(result.getName()).isEqualTo("Fixo");
    }

    @Test
    void shouldRejectDuplicatedNameIgnoringCaseOnCreate() {
        when(repository.existsByUserIdAndNameIgnoreCase(USER_ID, "FIXO")).thenReturn(true);

        assertThatThrownBy(() -> service.create(USER_ID, " FIXO "))
                .isInstanceOf(ConflictException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void shouldUpdateName() {
        when(repository.findByIdAndUserId(1L, USER_ID)).thenReturn(Optional.of(classification("Fixo")));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        ExpenseClassification result = service.update(USER_ID, 1L, " Essencial ");

        assertThat(result.getName()).isEqualTo("Essencial");
    }

    @Test
    void shouldIgnoreItselfWhenCheckingDuplicatedNameOnUpdate() {
        when(repository.findByIdAndUserId(1L, USER_ID)).thenReturn(Optional.of(classification("Fixo")));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(service.update(USER_ID, 1L, "fixo").getName()).isEqualTo("fixo");

        verify(repository).existsByUserIdAndNameIgnoreCaseAndIdNot(USER_ID, "fixo", 1L);
        verify(repository, never()).existsByUserIdAndNameIgnoreCase(eq(USER_ID), any());
    }

    @Test
    void shouldRejectNameOfAnotherClassificationOnUpdate() {
        ExpenseClassification classification = classification("Fixo");
        when(repository.findByIdAndUserId(1L, USER_ID)).thenReturn(Optional.of(classification));
        when(repository.existsByUserIdAndNameIgnoreCaseAndIdNot(USER_ID, "LAZER", 1L)).thenReturn(true);

        assertThatThrownBy(() -> service.update(USER_ID, 1L, "LAZER"))
                .isInstanceOf(ConflictException.class);
        assertThat(classification.getName()).isEqualTo("Fixo");
        verify(repository, never()).save(any());
    }

    @Test
    void shouldFailToUpdateWhenNotFound() {
        when(repository.findByIdAndUserId(99L, USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(USER_ID, 99L, "Fixo"))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(repository, never()).save(any());
    }

    private static ExpenseClassification classification(String name) {
        return new ExpenseClassification(USER_ID, name, NOW);
    }

}
