package quintino.finapp.expense.classification.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatCode;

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
import quintino.finapp.TestUsers;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class ExpenseClassificationRepositoryTest {

    @Autowired
    private ExpenseClassificationRepository repository;

    @Autowired
    private EntityManager entityManager;

    private Long userId;

    @BeforeEach
    void setUp() {
        userId = TestUsers.create(entityManager, "Ana");
    }

    @Test
    void shouldAcceptSameNameForDifferentUsers() {
        save("Mercado");
        userId = TestUsers.create(entityManager, "Bruno");

        assertThatCode(() -> save("Mercado")).doesNotThrowAnyException();
    }

    @Test
    void shouldRejectDuplicatedNameIgnoringCaseInDatabase() {
        save("Fixo");

        assertThatThrownBy(() -> save("fixo"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ux_expense_classification_user_name");
    }

    @Test
    void shouldFindDuplicatedNameIgnoringCaseAndAccentedLetters() {
        ExpenseClassification saved = save("Saúde");

        assertThat(repository.existsByUserIdAndNameIgnoreCase(userId, "SAÚDE")).isTrue();
        assertThat(repository.existsByUserIdAndNameIgnoreCaseAndIdNot(userId, "SAÚDE", saved.getId())).isFalse();
        assertThat(repository.existsByUserIdAndNameIgnoreCaseAndIdNot(userId, "SAÚDE", saved.getId() + 1)).isTrue();
    }

    @Test
    void shouldListAlphabeticallyIgnoringCase() {
        save("Lazer");
        save("fixo");
        save("Água");

        assertThat(repository.findAllByUserIdOrderByNameAsc(userId))
                .extracting(ExpenseClassification::getName)
                .containsExactly("Água", "fixo", "Lazer");
    }

    private ExpenseClassification save(String name) {
        return repository.save(new ExpenseClassification(userId, name, Instant.parse("2026-01-10T12:00:00Z")));
    }

}
