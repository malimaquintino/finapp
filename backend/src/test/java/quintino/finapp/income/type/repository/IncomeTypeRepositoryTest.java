package quintino.finapp.income.type.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import quintino.finapp.TestcontainersConfiguration;
import quintino.finapp.income.type.entity.IncomeNature;
import quintino.finapp.income.type.entity.IncomeType;

import java.time.Instant;
import quintino.finapp.TestUsers;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatCode;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class IncomeTypeRepositoryTest {

    @Autowired
    private IncomeTypeRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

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
        save("Salário", null);

        assertThatThrownBy(() -> save("salário", null))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ux_income_type_user_name");
    }

    @Test
    void shouldStoreNatureAsText() {
        save("Salário", IncomeNature.FIXED);
        save("Freelance", IncomeNature.VARIABLE);
        save("Bônus", null);

        assertThat(jdbcTemplate.queryForList("select nature from income_type order by id", String.class))
                .containsExactly("FIXED", "VARIABLE", null);
    }

    @Test
    void shouldRejectUnknownNatureInDatabase() {
        assertThatThrownBy(() -> jdbcTemplate.update(
                "insert into income_type (user_id, name, nature, created_at) values (?, 'Salário', 'MONTHLY', now())",
                userId))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ck_income_type_nature");
    }

    private void save(String name, IncomeNature nature) {
        repository.save(new IncomeType(userId, name, nature, Instant.parse("2026-01-10T12:00:00Z")));
    }

}
