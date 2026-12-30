package quintino.finapp.income.type.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import quintino.finapp.income.type.entity.IncomeNature;
import quintino.finapp.income.type.entity.IncomeType;
import quintino.finapp.income.type.repository.IncomeTypeRepository;
import quintino.finapp.shared.error.ConflictException;
import quintino.finapp.shared.error.ResourceNotFoundException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IncomeTypeServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-10T12:00:00Z");

    @Mock
    private IncomeTypeRepository repository;

    private IncomeTypeService service;

    @BeforeEach
    void setUp() {
        service = new IncomeTypeService(repository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void shouldListInRepositoryOrder() {
        IncomeType bonus = type("Bônus", null);
        IncomeType salary = type("Salário", IncomeNature.FIXED);
        when(repository.findAllByOrderByNameAsc()).thenReturn(List.of(bonus, salary));

        assertThat(service.findAll()).containsExactly(bonus, salary);
    }

    @Test
    void shouldFindAllByIds() {
        IncomeType salary = type("Salário", null);
        when(repository.findAllById(List.of(1L))).thenReturn(List.of(salary));

        assertThat(service.findAllByIds(List.of(1L))).containsExactly(salary);
    }

    @Test
    void shouldTellWhetherIdExists() {
        when(repository.existsById(1L)).thenReturn(true);

        assertThat(service.existsById(1L)).isTrue();
        assertThat(service.existsById(99L)).isFalse();
    }

    @Test
    void shouldCreateWithNatureTrimmedNameAndCurrentInstant() {
        when(repository.save(any())).then(returnsFirstArg());

        IncomeType result = service.create("  Salário ", IncomeNature.FIXED);

        assertThat(result.getName()).isEqualTo("Salário");
        assertThat(result.getNature()).isEqualTo(IncomeNature.FIXED);
        assertThat(result.getCreatedAt()).isEqualTo(NOW);
        verify(repository).save(result);
    }

    @Test
    void shouldCreateWithoutNature() {
        when(repository.save(any())).then(returnsFirstArg());

        assertThat(service.create("Bônus", null).getNature()).isNull();
    }

    @Test
    void shouldRejectDuplicatedNameIgnoringCaseOnCreate() {
        when(repository.existsByNameIgnoreCase("SALÁRIO")).thenReturn(true);

        assertThatThrownBy(() -> service.create(" SALÁRIO ", null)).isInstanceOf(ConflictException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void shouldUpdateNameAndChangeNature() {
        when(repository.findById(1L)).thenReturn(Optional.of(type("Salário", IncomeNature.FIXED)));
        when(repository.save(any())).then(returnsFirstArg());

        IncomeType result = service.update(1L, " Freelance ", IncomeNature.VARIABLE);

        assertThat(result.getName()).isEqualTo("Freelance");
        assertThat(result.getNature()).isEqualTo(IncomeNature.VARIABLE);
    }

    @Test
    void shouldRemoveNatureWhenUpdatedWithoutIt() {
        when(repository.findById(1L)).thenReturn(Optional.of(type("Salário", IncomeNature.FIXED)));
        when(repository.save(any())).then(returnsFirstArg());

        assertThat(service.update(1L, "Salário", null).getNature()).isNull();
    }

    @Test
    void shouldIgnoreItselfWhenCheckingDuplicatedNameOnUpdate() {
        when(repository.findById(1L)).thenReturn(Optional.of(type("Salário", null)));
        when(repository.save(any())).then(returnsFirstArg());

        assertThat(service.update(1L, "salário", null).getName()).isEqualTo("salário");

        verify(repository).existsByNameIgnoreCaseAndIdNot("salário", 1L);
        verify(repository, never()).existsByNameIgnoreCase(any());
    }

    @Test
    void shouldKeepTypeUnchangedWhenUpdateHasNameOfAnotherType() {
        IncomeType type = type("Salário", IncomeNature.FIXED);
        when(repository.findById(1L)).thenReturn(Optional.of(type));
        when(repository.existsByNameIgnoreCaseAndIdNot("BÔNUS", 1L)).thenReturn(true);

        assertThatThrownBy(() -> service.update(1L, "BÔNUS", null)).isInstanceOf(ConflictException.class);
        assertThat(type.getName()).isEqualTo("Salário");
        assertThat(type.getNature()).isEqualTo(IncomeNature.FIXED);
        verify(repository, never()).save(any());
    }

    @Test
    void shouldFailToUpdateWhenNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(99L, "Salário", null))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(repository, never()).save(any());
    }

    private static IncomeType type(String name, IncomeNature nature) {
        return new IncomeType(name, nature, NOW);
    }

}
