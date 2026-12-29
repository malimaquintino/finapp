package quintino.finapp.expense.classification.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import quintino.finapp.TestcontainersConfiguration;
import quintino.finapp.expense.classification.entity.ExpenseClassification;
import quintino.finapp.expense.classification.entity.ExpenseClassification;
import quintino.finapp.expense.classification.repository.ExpenseClassificationRepository;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class ExpenseClassificationRepositoryTest {

    @Autowired
    private ExpenseClassificationRepository repository;

    @Test
    void shouldRejectDuplicatedNameIgnoringCaseInDatabase() {
        save("Fixo");

        assertThatThrownBy(() -> save("fixo"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ux_expense_classification_name");
    }

    @Test
    void shouldFindDuplicatedNameIgnoringCaseAndAccentedLetters() {
        ExpenseClassification saved = save("Saúde");

        assertThat(repository.existsByNameIgnoreCase("SAÚDE")).isTrue();
        assertThat(repository.existsByNameIgnoreCaseAndIdNot("SAÚDE", saved.getId())).isFalse();
        assertThat(repository.existsByNameIgnoreCaseAndIdNot("SAÚDE", saved.getId() + 1)).isTrue();
    }

    @Test
    void shouldListAlphabeticallyIgnoringCase() {
        save("Lazer");
        save("fixo");
        save("Água");

        assertThat(repository.findAllByOrderByNameAsc())
                .extracting(ExpenseClassification::getName)
                .containsExactly("Água", "fixo", "Lazer");
    }

    private ExpenseClassification save(String name) {
        return repository.saveAndFlush(new ExpenseClassification(name, Instant.parse("2026-01-10T12:00:00Z")));
    }

}
