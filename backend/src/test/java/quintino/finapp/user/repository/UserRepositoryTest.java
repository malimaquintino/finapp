package quintino.finapp.user.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import quintino.finapp.TestcontainersConfiguration;
import quintino.finapp.user.entity.User;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class UserRepositoryTest {

    @Autowired
    private UserRepository repository;

    @Test
    void shouldFindByEmail() {
        User ana = save("ana@example.com");
        save("bruno@example.com");

        assertThat(repository.findByEmail("ana@example.com")).contains(ana);
        assertThat(repository.existsByEmail("ana@example.com")).isTrue();
        assertThat(repository.existsByEmail("carla@example.com")).isFalse();
    }

    @Test
    void shouldRejectDuplicatedEmailIgnoringCaseInDatabase() {
        save("ana@example.com");

        assertThatThrownBy(() -> save("Ana@example.com"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ux_app_user_email");
    }

    private User save(String email) {
        return repository.save(new User("Ana", email, "hash", Instant.parse("2027-01-01T12:00:00Z")));
    }

}
