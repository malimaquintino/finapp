package quintino.finapp.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import quintino.finapp.shared.error.ConflictException;
import quintino.finapp.shared.error.ResourceNotFoundException;
import quintino.finapp.user.entity.User;
import quintino.finapp.user.repository.UserRepository;

class UserServiceTest {

    private static final Instant NOW = Instant.parse("2027-01-01T12:00:00Z");

    private final UserRepository repository = mock();
    private final PasswordEncoder passwordEncoder = mock();
    private final UserService service =
            new UserService(repository, passwordEncoder, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void shouldRegisterWithPasswordHash() {
        when(passwordEncoder.encode("minha senha")).thenReturn("{bcrypt}hash");
        when(repository.save(any())).then(returnsFirstArg());

        User user = service.register("Ana", "ana@example.com", "minha senha");

        assertThat(user.getName()).isEqualTo("Ana");
        assertThat(user.getEmail()).isEqualTo("ana@example.com");
        assertThat(user.getPasswordHash()).isEqualTo("{bcrypt}hash");
        assertThat(user.getCreatedAt()).isEqualTo(NOW);
    }

    @Test
    void shouldStripNameAndStoreEmailStrippedAndInLowerCase() {
        when(repository.save(any())).then(returnsFirstArg());

        User user = service.register("  Ana Lima ", "  Ana@Example.COM ", "12345678");

        assertThat(user.getName()).isEqualTo("Ana Lima");
        assertThat(user.getEmail()).isEqualTo("ana@example.com");
    }

    @Test
    void shouldNotStripPassword() {
        when(repository.save(any())).then(returnsFirstArg());

        service.register("Ana", "ana@example.com", "  12345678  ");

        verify(passwordEncoder).encode("  12345678  ");
    }

    @Test
    void shouldRejectDuplicatedEmailIgnoringCaseAndSpaces() {
        when(repository.existsByEmail("ana@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.register("Ana", " ANA@example.com ", "12345678"))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Já existe um usuário com este e-mail.");
        verify(repository, never()).save(any());
    }

    @Test
    void shouldFindByEmailIgnoringCaseAndSpaces() {
        User user = new User("Ana", "ana@example.com", "hash", NOW);
        when(repository.findByEmail("ana@example.com")).thenReturn(Optional.of(user));

        assertThat(service.findByEmail(" ANA@example.com ")).contains(user);
    }

    @Test
    void shouldFindById() {
        User user = new User("Ana", "ana@example.com", "hash", NOW);
        when(repository.findById(1L)).thenReturn(Optional.of(user));

        assertThat(service.findById(1L)).isSameAs(user);
    }

    @Test
    void shouldFailWhenIdDoesNotExist() {
        when(repository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(1L)).isInstanceOf(ResourceNotFoundException.class);
    }

}
