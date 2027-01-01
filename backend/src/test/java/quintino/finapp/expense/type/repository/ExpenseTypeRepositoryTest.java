package quintino.finapp.expense.type.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import quintino.finapp.TestcontainersConfiguration;
import quintino.finapp.expense.type.entity.ExpenseType;

import java.time.Instant;
import quintino.finapp.TestUsers;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatCode;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class ExpenseTypeRepositoryTest {

    @Autowired
    private ExpenseTypeRepository repository;

    @Autowired
    private EntityManager entityManager;

    private Long userId;

    @BeforeEach
    void setUp() {
        userId = TestUsers.create(entityManager, "Ana");
    }

    @Test
    void shouldAcceptSameNameForDifferentUsers() {
        save("Mercado", null);
        userId = TestUsers.create(entityManager, "Bruno");

        assertThatCode(() -> save("Mercado", null)).doesNotThrowAnyException();
    }

    @Test
    void shouldRejectDuplicatedNameIgnoringCaseInDatabase() {
        save("Mercado", null);

        assertThatThrownBy(() -> save("mercado", null))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ux_expense_type_user_name");
    }

    @Test
    void shouldRejectUnknownClassificationInDatabase() {
        assertThatThrownBy(() -> save("Mercado", 999L))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("fk_expense_type_classification");
    }

    private void save(String name, Long classificationId) {
        repository.save(new ExpenseType(userId, name, classificationId, Instant.parse("2026-01-10T12:00:00Z")));
    }

}
