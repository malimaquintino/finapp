package quintino.finapp.expense.classification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
        when(repository.findAllByOrderByNameAsc()).thenReturn(List.of(classification("Fixo"), classification("Lazer")));

        assertThat(service.findAll()).extracting(ExpenseClassification::getName).containsExactly("Fixo", "Lazer");
    }

    @Test
    void shouldFindAllByIds() {
        when(repository.findAllById(List.of(1L, 2L)))
                .thenReturn(List.of(classification("Fixo"), classification("Lazer")));

        assertThat(service.findAllByIds(List.of(1L, 2L)))
                .extracting(ExpenseClassification::getName)
                .containsExactly("Fixo", "Lazer");
    }

    @Test
    void shouldTellWhetherIdExists() {
        when(repository.existsById(1L)).thenReturn(true);

        assertThat(service.existsById(1L)).isTrue();
        assertThat(service.existsById(99L)).isFalse();
    }

    @Test
    void shouldCreateWithTrimmedNameAndCurrentInstant() {
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        ExpenseClassification result = service.create("  Fixo ");

        ArgumentCaptor<ExpenseClassification> saved = ArgumentCaptor.forClass(ExpenseClassification.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getName()).isEqualTo("Fixo");
        assertThat(saved.getValue().getCreatedAt()).isEqualTo(NOW);
        assertThat(result.getName()).isEqualTo("Fixo");
    }

    @Test
    void shouldRejectDuplicatedNameIgnoringCaseOnCreate() {
        when(repository.existsByNameIgnoreCase("FIXO")).thenReturn(true);

        assertThatThrownBy(() -> service.create(" FIXO "))
                .isInstanceOf(ConflictException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void shouldUpdateName() {
        when(repository.findById(1L)).thenReturn(Optional.of(classification("Fixo")));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        ExpenseClassification result = service.update(1L, " Essencial ");

        assertThat(result.getName()).isEqualTo("Essencial");
    }

    @Test
    void shouldIgnoreItselfWhenCheckingDuplicatedNameOnUpdate() {
        when(repository.findById(1L)).thenReturn(Optional.of(classification("Fixo")));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(service.update(1L, "fixo").getName()).isEqualTo("fixo");

        verify(repository).existsByNameIgnoreCaseAndIdNot("fixo", 1L);
        verify(repository, never()).existsByNameIgnoreCase(any());
    }

    @Test
    void shouldRejectNameOfAnotherClassificationOnUpdate() {
        ExpenseClassification classification = classification("Fixo");
        when(repository.findById(1L)).thenReturn(Optional.of(classification));
        when(repository.existsByNameIgnoreCaseAndIdNot("LAZER", 1L)).thenReturn(true);

        assertThatThrownBy(() -> service.update(1L, "LAZER"))
                .isInstanceOf(ConflictException.class);
        assertThat(classification.getName()).isEqualTo("Fixo");
        verify(repository, never()).save(any());
    }

    @Test
    void shouldFailToUpdateWhenNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(99L, "Fixo"))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(repository, never()).save(any());
    }

    private static ExpenseClassification classification(String name) {
        return new ExpenseClassification(name, NOW);
    }

}
