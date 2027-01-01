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
import static org.mockito.ArgumentMatchers.eq;

@ExtendWith(MockitoExtension.class)
class IncomeTypeServiceTest {

    private static final Long USER_ID = 3L;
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
        when(repository.findAllByUserIdOrderByNameAsc(USER_ID)).thenReturn(List.of(bonus, salary));

        assertThat(service.findAll(USER_ID)).containsExactly(bonus, salary);
    }

    @Test
    void shouldFindAllByIds() {
        IncomeType salary = type("Salário", null);
        when(repository.findAllByUserIdAndIdIn(USER_ID, List.of(1L))).thenReturn(List.of(salary));

        assertThat(service.findAllByIds(USER_ID, List.of(1L))).containsExactly(salary);
    }

    @Test
    void shouldTellWhetherIdExists() {
        when(repository.existsByIdAndUserId(1L, USER_ID)).thenReturn(true);

        assertThat(service.existsById(USER_ID, 1L)).isTrue();
        assertThat(service.existsById(USER_ID, 99L)).isFalse();
    }

    @Test
    void shouldCreateWithNatureTrimmedNameAndCurrentInstant() {
        when(repository.save(any())).then(returnsFirstArg());

        IncomeType result = service.create(USER_ID, "  Salário ", IncomeNature.FIXED);

        assertThat(result.getName()).isEqualTo("Salário");
        assertThat(result.getNature()).isEqualTo(IncomeNature.FIXED);
        assertThat(result.getCreatedAt()).isEqualTo(NOW);
        assertThat(result.getUserId()).isEqualTo(USER_ID);
        verify(repository).save(result);
    }

    @Test
    void shouldCreateWithoutNature() {
        when(repository.save(any())).then(returnsFirstArg());

        assertThat(service.create(USER_ID, "Bônus", null).getNature()).isNull();
    }

    @Test
    void shouldRejectDuplicatedNameIgnoringCaseOnCreate() {
        when(repository.existsByUserIdAndNameIgnoreCase(USER_ID, "SALÁRIO")).thenReturn(true);

        assertThatThrownBy(() -> service.create(USER_ID, " SALÁRIO ", null)).isInstanceOf(ConflictException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void shouldUpdateNameAndChangeNature() {
        when(repository.findByIdAndUserId(1L, USER_ID)).thenReturn(Optional.of(type("Salário", IncomeNature.FIXED)));
        when(repository.save(any())).then(returnsFirstArg());

        IncomeType result = service.update(USER_ID, 1L, " Freelance ", IncomeNature.VARIABLE);

        assertThat(result.getName()).isEqualTo("Freelance");
        assertThat(result.getNature()).isEqualTo(IncomeNature.VARIABLE);
    }

    @Test
    void shouldRemoveNatureWhenUpdatedWithoutIt() {
        when(repository.findByIdAndUserId(1L, USER_ID)).thenReturn(Optional.of(type("Salário", IncomeNature.FIXED)));
        when(repository.save(any())).then(returnsFirstArg());

        assertThat(service.update(USER_ID, 1L, "Salário", null).getNature()).isNull();
    }

    @Test
    void shouldIgnoreItselfWhenCheckingDuplicatedNameOnUpdate() {
        when(repository.findByIdAndUserId(1L, USER_ID)).thenReturn(Optional.of(type("Salário", null)));
        when(repository.save(any())).then(returnsFirstArg());

        assertThat(service.update(USER_ID, 1L, "salário", null).getName()).isEqualTo("salário");

        verify(repository).existsByUserIdAndNameIgnoreCaseAndIdNot(USER_ID, "salário", 1L);
        verify(repository, never()).existsByUserIdAndNameIgnoreCase(eq(USER_ID), any());
    }

    @Test
    void shouldKeepTypeUnchangedWhenUpdateHasNameOfAnotherType() {
        IncomeType type = type("Salário", IncomeNature.FIXED);
        when(repository.findByIdAndUserId(1L, USER_ID)).thenReturn(Optional.of(type));
        when(repository.existsByUserIdAndNameIgnoreCaseAndIdNot(USER_ID, "BÔNUS", 1L)).thenReturn(true);

        assertThatThrownBy(() -> service.update(USER_ID, 1L, "BÔNUS", null)).isInstanceOf(ConflictException.class);
        assertThat(type.getName()).isEqualTo("Salário");
        assertThat(type.getNature()).isEqualTo(IncomeNature.FIXED);
        verify(repository, never()).save(any());
    }

    @Test
    void shouldFailToUpdateWhenNotFound() {
        when(repository.findByIdAndUserId(99L, USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(USER_ID, 99L, "Salário", null))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(repository, never()).save(any());
    }

    private static IncomeType type(String name, IncomeNature nature) {
        return new IncomeType(USER_ID, name, nature, NOW);
    }

}
