package quintino.finapp.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.util.ReflectionTestUtils;
import quintino.finapp.shared.security.AuthenticatedUser;
import quintino.finapp.user.entity.User;

class LoginUserDetailsServiceTest {

    private final UserService userService = mock();
    private final LoginUserDetailsService service = new LoginUserDetailsService(userService);

    @Test
    void shouldLoadIdEmailAndHash() {
        User user = new User("Ana", "ana@example.com", "{bcrypt}hash", Instant.EPOCH);
        ReflectionTestUtils.setField(user, "id", 3L);
        when(userService.findByEmail("ana@example.com")).thenReturn(Optional.of(user));

        AuthenticatedUser details = (AuthenticatedUser) service.loadUserByUsername("ana@example.com");

        assertThat(details.getId()).isEqualTo(3L);
        assertThat(details.getUsername()).isEqualTo("ana@example.com");
        assertThat(details.getPassword()).isEqualTo("{bcrypt}hash");
        assertThat(details.getAuthorities()).isEmpty();
    }

    @Test
    void shouldFailWhenEmailDoesNotExist() {
        when(userService.findByEmail("ana@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.loadUserByUsername("ana@example.com"))
                .isInstanceOf(UsernameNotFoundException.class);
    }

    @Test
    void shouldNotSearchForEmailWithNullCharacter() {
        assertThatThrownBy(() -> service.loadUserByUsername("ana\0@example.com"))
                .isInstanceOf(UsernameNotFoundException.class);
        verifyNoInteractions(userService);
    }

}
